package com.ff8recomp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Arrays;
import java.util.function.BooleanSupplier;

/** Top-screen, non-interactive portrait layer. Only samples the game's own surface while
 * the existing game snapshot says a menu is open. No frame is saved or sent anywhere. */
final class PauseMenuPortraitView extends View {
    private static final int W = 320, H = 192;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final SurfaceView game;
    private final BooleanSupplier enabled;
    private final PauseMenuPortraits draw = new PauseMenuPortraits();
    private final RectF box = new RectF();
    private final int[] pixels = new int[W * H];
    private Bitmap sample;
    private volatile Bitmap[] faces;
    private int[][] slots;
    private int[] party;
    private boolean pending, loading;
    private int generation;
    private String lastStatus = "";
    private boolean reportedMenuAttempt;

    private void status(String value) {
        if (!value.equals(lastStatus)) {
            lastStatus = value;
            android.util.Log.d("FF8TopPortraits", value);
            // Preserve the most recent actual menu check after returning to the launcher.
            // This is a status sentence only, not a frame, save, character name, or file path.
            boolean attempt = value.startsWith("party overview") || value.startsWith("portraits drawn")
                    || value.startsWith("surface capture") || value.equals("unsupported party layout");
            if (attempt) reportedMenuAttempt = true;
            if (!reportedMenuAttempt || attempt) {
                try {
                    java.nio.file.Files.write(new File(getContext().getFilesDir(), "portrait-status.txt").toPath(),
                            value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                } catch (java.io.IOException ignored) { }
            }
        }
    }

    PauseMenuPortraitView(Context ctx, SurfaceView game, BooleanSupplier enabled) {
        super(ctx);
        this.game = game;
        this.enabled = enabled;
        setFocusable(false);
        setClickable(false);
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private int[] menuParty() {
        int w = game.getWidth(), h = game.getHeight();
        if (!enabled.getAsBoolean() || !isShown()) { status("overlay not visible"); return null; }
        if (h <= 0 || w < h * 1.50f || w > h * 2.40f || !game.getHolder().getSurface().isValid()) {
            status("unsupported or unavailable game surface " + w + "x" + h); return null;
        }
        try {
            JSONObject state = new JSONObject(CompanionView.snapshot());
            if (state.optInt("ready") != 1 || !"menu".equals(state.optString("mode"))) { status("waiting for menu"); return null; }
            JSONArray list = state.optJSONArray("party");
            // Three visible party cards are required for this layout. Other layouts stay native.
            if (list == null || list.length() != 3) { status("unsupported party layout"); return null; }
            int[] ids = new int[3];
            for (int i = 0; i < ids.length; i++) ids[i] = list.getJSONObject(i).optInt("id", -1);
            return ids;
        } catch (org.json.JSONException e) {
            status("invalid game snapshot");
            return null;
        }
    }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            int[] ids = menuParty();
            if (ids == null) clear();
            else if (!pending) {
                if (faces == null && !loading) {
                    loading = true;
                    final Context app = getContext().getApplicationContext();
                    new Thread(() -> {
                        faces = Portraits.load(new File(Storage.root(app), "game"));
                        postInvalidate();
                    }, "pause-faces").start();
                }
                if (sample == null) sample = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                final int tag = generation, reportW = game.getWidth(), reportH = game.getHeight();
                pending = true;
                try {
                    PixelCopy.request(game, sample, result -> {
                        pending = false;
                        if (tag != generation || !isAttachedToWindow()) return;
                        if (result != PixelCopy.SUCCESS) { status("surface capture failed: " + result); clear(); return; }
                        if (reportW != game.getWidth()
                                || reportH != game.getHeight() || !Arrays.equals(ids, menuParty())) {
                            clear();
                            return;
                        }
                        sample.getPixels(pixels, 0, W, 0, 0, W, H);
                        int[][] next = PauseMenuLayout.find(pixels, W, H);
                        if (next != null) {
                            if (slots == null) status("party overview detected");
                            slots = next;
                            party = ids;
                            invalidate();
                        } else { status("party overview not recognized"); clear(); }
                    }, ui);
                } catch (IllegalArgumentException e) {
                    status("surface capture unavailable");
                    pending = false;
                    clear();
                }
            }
            ui.postDelayed(this, ids == null ? 300 : 140);
        }
    };

    private void clear() {
        if (slots != null) {
            slots = null;
            party = null;
            invalidate();
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ui.post(poll);
    }
    @Override protected void onDetachedFromWindow() {
        ++generation;
        ui.removeCallbacks(poll);
        clear();
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas) {
        if (slots == null || party == null) return;
        float sx = (float) game.getWidth() / W, sy = (float) game.getHeight() / H;
        float dx = game.getLeft() - getLeft(), dy = game.getTop() - getTop();
        int drawn = 0;
        Bitmap[] loaded = faces;
        for (int i = 0; i < slots.length; i++) {
            int[] s = slots[i];
            box.set(dx + sx * s[0], dy + sy * s[1], dx + sx * s[2], dy + sy * s[3]);
            draw.draw(canvas, loaded, party[i], box);
            if (loaded != null && party[i] >= 0 && party[i] < loaded.length && loaded[party[i]] != null) drawn++;
        }
        status("portraits drawn: " + drawn + "/" + slots.length);
    }
}
