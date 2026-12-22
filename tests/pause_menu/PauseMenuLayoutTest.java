package com.ff8recomp;

import java.util.Arrays;

final class PauseMenuLayoutTest {
    private static final int W = 320, H = 192;
    private static final int BLACK = 0xff15151a, FILL = 0xff9698a0, BORDER = 0xffcdd0db;
    private static final int[] P = new int[W * H];
    private static void rect(int l, int t, int r, int b, int color) {
        for (int y = t; y < b; y++) Arrays.fill(P, y * W + l, y * W + r, color);
    }
    private static void panel(int l, int t, int r, int b) {
        rect(l, t, r, b, BORDER);
        rect(l+1, t+1, r-1, b-1, FILL);
    }
    private static void screen(int x, int y, int step, int rows) {
        Arrays.fill(P, BLACK);
        panel(x, y - 19, x + 173, y - 2);
        for (int i = 0; i < rows; i++) panel(x, y + 2 + i * step, x + 173, y - 1 + (i + 1) * step);
        panel(x, y + 2 + rows * step, x + 173, y + (rows + 2) * step);
        panel(x + 177, y - 19, x + 237, y + (rows + 2) * step - 6);
    }
    /** Artificial dark-default style derived from luminance ranges only, not game imagery. */
    private static void darken() {
        for (int i = 0; i < P.length; i++) {
            if (P[i] == BLACK) P[i] = 0xff000000;
            else if (P[i] == FILL) {
                int v = 63 + Math.min(34, Math.max(0, (i % W - 40) / 2));
                P[i] = 0xff000000 | v << 16 | v << 8 | v;
            } else if (P[i] == BORDER) P[i] = 0xff777777;
        }
    }
    private static int[][] boxes() { return PauseMenuLayout.find(P, W, H); }
    private static void expect(boolean want, String name) {
        if ((boxes() != null) != want) throw new AssertionError(name + " got " + Arrays.deepToString(boxes()));
    }
    public static void main(String... args) {
        screen(36, 45, 20, 3);
        expect(true, "party overview");
        int[][] boxes = boxes();
        for (int i = 0; i < boxes.length; i++) {
            int[] b = boxes[i];
            if (b[2] >= 36 || Math.abs((b[1] + b[3]) / 2 - (55 + i * 20)) > 3)
                throw new AssertionError("face must fit the empty gutter next to its own row " + Arrays.deepToString(boxes));
        }
        expect(true, "repeat stable");
        screen(16, 45, 20, 3);
        panel(193, 26, 274, 139); // keep the right-hand command column in its normal band
        expect(true, "narrow safe gutter");
        for (int[] b : boxes()) if (b[0] < 2 || b[2] >= 16)
            throw new AssertionError("face must stay in narrow gutter");
        screen(40, 50, 21, 3);
        expect(true, "slightly shifted larger menu");
        rect(5, 40, 39, 130, 0xffeeeeee);
        expect(false, "occupied gutter");
        screen(36, 45, 20, 4);
        expect(false, "four evenly spaced rows");
        screen(36, 45, 20, 2);
        expect(false, "two rows");
        screen(36, 45, 20, 3);
        rect(215, 20, 320, 150, BLACK);
        expect(false, "no right command column");
        screen(36, 34, 21, 3);
        darken();
        expect(true, "dark gray default gradient");
        for (int[] b : boxes()) if (b[0] < 2 || b[2] >= 36)
            throw new AssertionError("dark-menu face must not cover text");
        rect(215, 10, 320, 155, 0xff000000);
        expect(false, "dark menu missing command column");
        screen(36, 34, 21, 4);
        darken();
        expect(false, "dark menu has extra row");
        screen(36, 34, 21, 3);
        darken();
        rect(5, 34, 35, 105, 0xffeeeeee);
        expect(false, "dark menu occupied gutter");
        Arrays.fill(P, BLACK);
        expect(false, "blank screen");
        System.out.println("Pause-menu portrait geometry tests passed");
    }
}
