package com.ff8recomp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** Draws the installed game's party faces in boxes reserved by the upper pause menu.
 *  The engine supplies the boxes in screen coordinates; an unrecognized menu supplies none.
 *  This renderer does not install an input listener or change the bottom companion. */
final class PauseMenuPortraits {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF dst = new RectF();

    /** Draw one face, fitted to its slot, without stretching or filling the area around it. */
    void draw(Canvas canvas, Bitmap[] faces, int id, RectF box) {
        if (faces == null || id < 0 || id >= faces.length || faces[id] == null
                || box == null || !(box.width() > 0 && box.height() > 0)) return;
        Bitmap face = faces[id];
        float scale = Math.min(box.width() / face.getWidth(), box.height() / face.getHeight());
        float halfW = face.getWidth() * scale / 2f, halfH = face.getHeight() * scale / 2f;
        dst.set(box.centerX() - halfW, box.centerY() - halfH,
                box.centerX() + halfW, box.centerY() + halfH);
        canvas.drawBitmap(face, null, dst, paint);
    }
}
