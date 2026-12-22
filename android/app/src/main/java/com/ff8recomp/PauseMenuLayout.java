package com.ff8recomp;

/** Recognizes the party overview's three separate status rows above its tall reserve panel.
 *  Unknown screens have no slots. The slots are entirely in a verified blank left gutter,
 *  never over the game's names, HP, help, or command list. Input is an in-memory game frame. */
final class PauseMenuLayout {
    private PauseMenuLayout() {}

    private static int light(int p) {
        return (((p >>> 16) & 255) * 77 + ((p >>> 8) & 255) * 150 + (p & 255) * 29) >> 8;
    }

    /** Each accepted row is {left, top, right, bottom} in capture pixels. */
    static int[][] find(int[] pixels, int w, int h) {
        if (w < 100 || h < 90 || pixels.length != w * h) return null;
        int[] luma = new int[pixels.length];
        for (int i = 0; i < luma.length; i++) luma[i] = light(pixels[i]);
        int[] edge = new int[h];
        int right = w * 4 / 5;
        for (int y = h / 7; y < h * 4 / 5; y++) {
            int at = y * w;
            for (int x = w / 32; x < w / 4; x++) {
                // Panel colors are configurable; use contrast with the dark outer gutter,
                // not a hard-coded light-gray fill. Real default menus can be below 105 luma.
                int outside = luma[at + x - 3];
                if (outside > 85 || luma[at + x + 5] - outside < 30) continue;
                if (luma[at + x + 14] - outside < 35 || luma[at + x + w / 4] - outside < 40) continue;
                edge[y] = x;
                break;
            }
        }
        int[][] best = null;
        int bestScore = 0;
        final int tol = Math.max(2, h / 55);
        for (int top = h / 6; top < h * 2 / 5; top++) {
            for (int step = h / 15; step <= h / 7; step++) {
                if (top + 5 * step >= h * 4 / 5) continue;
                int left = edge[top + step / 2];
                if (left < 11) continue;
                int a = edge[top + step + step / 2], b = edge[top + 2 * step + step / 2];
                int reserveA = edge[top + 3 * step + step / 2], reserveB = edge[top + 4 * step + step / 2];
                if (Math.abs(left - a) > 4 || Math.abs(left - b) > 4
                        || Math.abs(left - reserveA) > 5 || Math.abs(left - reserveB) > 5) continue;
                // Besides the row layout, the native right-hand command column must be present.
                // Require the right command panel to be brighter than the blank outer margin.
                // Its fill may also use the dark default gradient.
                int outside0 = luma[(top + step) * w + 1];
                int outside1 = luma[(top + 3 * step) * w + 1];
                if (luma[(top + step) * w + right] - outside0 < 35
                        || luma[(top + 3 * step) * w + right] - outside1 < 35) continue;
                int s0 = gap(luma, w, left, top, tol);
                int s1 = gap(luma, w, left, top + step, tol);
                int s2 = gap(luma, w, left, top + 2 * step, tol);
                int s3 = gap(luma, w, left, top + 3 * step, tol);
                // In the taller reserve panel there is no fifth separator at the same interval.
                int extendedTol = Math.max(tol, step / 3);
                if (s0 < 7000 || s1 < 7000 || s2 < 7000 || s3 < 7000
                        || gap(luma, w, left, top + 4 * step, extendedTol) >= 6000) continue;
                // Do not mistake the bottom three of four rows for the first three.
                // The help panel above must not have another evenly spaced separator.
                if (top - step - extendedTol >= 4
                        && gap(luma, w, left, top - step, extendedTol) >= 6000) continue;
                int score = s0 + s1 + s2 + s3;
                if (score <= bestScore) continue;
                int faceH = Math.max(10, step - 5);
                int faceW = Math.max(7, (faceH * w * 3 + h * 8 / 2) / (h * 8));  // near 2:3 at 16:9
                int x1 = Math.min(left, Math.min(a, b)) - 3;
                // Some menu layouts have only a narrow left margin. Scale the face down
                // instead of refusing a verified empty location or covering the status text.
                int available = x1 - 2;
                if (available < 6) continue;
                if (faceW > available) {
                    faceH = Math.max(6, faceH * available / faceW);
                    faceW = available;
                }
                int x0 = x1 - faceW;
                if (x0 < 2) continue;
                int[][] bounds = new int[3][4];
                boolean safe = true;
                for (int i = 0; i < bounds.length; i++) {
                    int mid = top + i * step + step / 2;
                    int y0 = mid - faceH / 2, y1 = y0 + faceH;
                    if (!blank(luma, w, x0 - 1, x1 + 1, y0 - 1, y1 + 1)) { safe = false; break; }
                    bounds[i] = new int[]{ x0, y0, x1, y1 };
                }
                if (safe) { best = bounds; bestScore = score; }
            }
        }
        return best;
    }

    private static int gap(int[] p, int w, int left, int y, int tolerance) {
        int score = 0;
        int span = w / 3;
        for (int i = 0; i < 12; i++) {
            int x = left + w / 16 + i * span / 12;
            int yc = y;
            int lowest = 256;
            for (int t = -tolerance; t <= tolerance; t++) {
                int v = p[(y + t) * w + x];
                if (v < lowest || (v == lowest && Math.abs(t) < Math.abs(yc - y))) {
                    lowest = v; yc = y + t;
                }
            }
            int above = p[(yc - 4) * w + x], below = p[(yc + 4) * w + x];
            if (lowest < 140 && Math.min(above, below) - lowest > 22)
                score += 1000 + tolerance - Math.abs(yc - y);
        }
        return score;
    }

    private static boolean blank(int[] p, int w, int l, int r, int top, int bottom) {
        int min = 255, max = 0;
        for (int y = top; y <= bottom; y++) for (int x = l; x <= r; x++) {
            int v = p[y * w + x];
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        return max <= 85 && max - min < 32;
    }
}
