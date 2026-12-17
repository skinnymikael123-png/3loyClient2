package com.loy.client;

import net.minecraft.client.gui.DrawContext;

import java.util.HashMap;
import java.util.Map;

/** Крупный логотип 3LOY VISUALS: пиксельные буквы 5x7 и эмблема с тройкой. */
public final class Logo {
    private Logo() {}

    private static final Map<Character, String[]> G = new HashMap<>();
    static {
        G.put('3', new String[]{"####.", "....#", "....#", ".###.", "....#", "....#", "####."});
        G.put('L', new String[]{"#....", "#....", "#....", "#....", "#....", "#....", "#####"});
        G.put('O', new String[]{".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."});
        G.put('Y', new String[]{"#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."});
        G.put('C', new String[]{".####", "#....", "#....", "#....", "#....", "#....", ".####"});
        G.put('E', new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#####"});
        G.put('I', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"});
        G.put('N', new String[]{"#...#", "##..#", "##..#", "#.#.#", "#..##", "#..##", "#...#"});
        G.put('T', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."});
    }

    public static int width(String s, int scale) {
        return Math.max(0, s.length() * 6 * scale - scale);
    }

    /** Рисует слово пиксельным шрифтом с вертикальным градиентом и тенью. */
    public static void draw(DrawContext c, String s, int x, int y, int scale, int top, int bottom, float alpha) {
        int shadow = Theme.a(0xFF000000, 0.55f * alpha);
        int off = Math.max(1, scale / 2);
        for (int pass = 0; pass < 2; pass++) {
            int cx = x;
            for (int i = 0; i < s.length(); i++) {
                String[] g = G.get(s.charAt(i));
                if (g != null) {
                    for (int r = 0; r < 7; r++) {
                        int col = pass == 0 ? shadow : Theme.a(Theme.lerp(top, bottom, r / 6f), alpha);
                        for (int k = 0; k < 5; k++) {
                            if (g[r].charAt(k) != '#') continue;
                            int px = cx + k * scale + (pass == 0 ? off : 0);
                            int py = y + r * scale + (pass == 0 ? off : 0);
                            c.fill(px, py, px + scale, py + scale, col);
                        }
                    }
                }
                cx += 6 * scale;
            }
        }
    }

    private static void line(DrawContext c, int x1, int y1, int x2, int y2, int th, int color) {
        int n = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= n; i++) {
            int px = n == 0 ? x1 : x1 + (x2 - x1) * i / n;
            int py = n == 0 ? y1 : y1 + (y2 - y1) * i / n;
            int ox = px - th / 2, oy = py - th / 2;
            c.fill(ox, oy, ox + th, oy + th, color);
        }
    }

    private static final float[][] PULSE = {
        {0.10f, 0.55f}, {0.30f, 0.55f}, {0.40f, 0.27f}, {0.54f, 0.82f}, {0.64f, 0.44f}, {0.70f, 0.55f}, {0.90f, 0.55f}};

    /** Эмблема: квадрат с фиолетово-синим градиентом и белой линией пульса. */
    public static void emblem(DrawContext c, int x, int y, int size, float alpha) {
        emblem(c, x, y, size, alpha, true);
    }

    public static void emblem(DrawContext c, int x, int y, int size, float alpha, boolean glow) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 650.0);
        if (glow) Theme.rrect(c, x - 3, y - 3, size + 6, size + 6, Theme.a(Theme.accent(), (0.14f + 0.20f * pulse) * alpha));
        if (emblemPx(c, x, y, size, alpha)) return;
        for (int r = 0; r < size; r++) {
            int col = Theme.a(Theme.lerp(Theme.accent(), Theme.accent2(), r / (float) Math.max(1, size - 1)), alpha);
            int ins = (r == 0 || r == size - 1) ? 1 : 0;
            c.fill(x + ins, y + r, x + size - ins, y + r + 1, col);
        }
        c.fill(x + 2, y + 2, x + size - 2, y + size / 3, Theme.a(0xFFFFFFFF, 0.10f * alpha));

        int th = Math.max(1, size / 14);
        int shade = Theme.a(0xFF000000, 0.35f * alpha), white = Theme.a(0xFFFFFFFF, alpha);
        for (int pass = 0; pass < 2; pass++) {
            int off = pass == 0 ? Math.max(1, th / 2) : 0;
            for (int i = 0; i + 1 < PULSE.length; i++) {
                int x1 = x + Math.round(PULSE[i][0] * size) + off, y1 = y + Math.round(PULSE[i][1] * size) + off;
                int x2 = x + Math.round(PULSE[i + 1][0] * size) + off, y2 = y + Math.round(PULSE[i + 1][1] * size) + off;
                line(c, x1, y1, x2, y2, th, pass == 0 ? shade : white);
            }
        }
    }

    // ------------------------------------------------------------ эмблема в пикселях экрана

    private static int cacheS = -1;
    private static int[][] pulseRuns = new int[0][];   // {x, y, длина, прозрачность 0..255}

    private static float segDist(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float t = ((px - ax) * dx + (py - ay) * dy) / Math.max(1e-6f, dx * dx + dy * dy);
        t = Math.max(0f, Math.min(1f, t));
        float cx = ax + dx * t - px, cy = ay + dy * t - py;
        return (float) Math.sqrt(cx * cx + cy * cy);
    }

    /** Считает пиксели линии пульса со сглаживанием; строки сплошных пикселей склеиваются в одну заливку. */
    private static void buildPulse(int S) {
        float sw = Math.max(1.6f, S * 0.085f);
        float[][] p = new float[PULSE.length][2];
        for (int i = 0; i < p.length; i++) {
            p[i][0] = PULSE[i][0] * S;
            p[i][1] = PULSE[i][1] * S;
        }
        java.util.ArrayList<int[]> out = new java.util.ArrayList<>();
        int y0 = Math.max(0, (int) (S * 0.18f)), y1 = Math.min(S, (int) Math.ceil(S * 0.92f));
        int x0 = Math.max(0, (int) (S * 0.04f)), x1 = Math.min(S, (int) Math.ceil(S * 0.96f));
        for (int iy = y0; iy < y1; iy++) {
            int run = -1;
            for (int ix = x0; ix < x1; ix++) {
                float d = Float.MAX_VALUE;
                for (int k = 0; k + 1 < p.length; k++) {
                    d = Math.min(d, segDist(ix + 0.5f, iy + 0.5f, p[k][0], p[k][1], p[k + 1][0], p[k + 1][1]));
                }
                float cov = Math.max(0f, Math.min(1f, sw / 2f + 0.5f - d));
                if (cov >= 0.97f) {
                    if (run < 0) run = ix;
                } else {
                    if (run >= 0) { out.add(new int[]{run, iy, ix - run, 255}); run = -1; }
                    if (cov > 0.03f) out.add(new int[]{ix, iy, 1, Math.round(cov * 255f)});
                }
            }
            if (run >= 0) out.add(new int[]{run, iy, x1 - run, 255});
        }
        pulseRuns = out.toArray(new int[0][]);
        cacheS = S;
    }

    /**
     * Эмблема, нарисованная в пикселях экрана: скруглённый квадрат с градиентом и линия пульса со сглаживанием.
     * Чёткая даже в очень маленьком размере.
     */
    private static boolean emblemPx(DrawContext c, int x, int y, int size, float alpha) {
        if (!Theme.nativeOk() || !Theme.pushPx(c)) return false;
        try {
            int g = Theme.gs();
            int S = size * g, X0 = x * g, Y0 = y * g;
            float R = S * 0.22f;
            int rows = Math.min((int) Math.ceil(R), S / 2);
            for (int i = 0; i < S; i++) {
                int col = Theme.lerp(Theme.accent(), Theme.accent2(), i / (float) Math.max(1, S - 1));
                if (i < S / 2) col = Theme.lerp(col, 0xFFFFFFFF, 0.14f * (1f - i / (S / 2f)));
                col = Theme.a(col, alpha);
                float inset = 0f;
                if (i < rows) {
                    float dy = R - (i + 0.5f);
                    inset = R - (float) Math.sqrt(Math.max(0f, R * R - dy * dy));
                } else if (i >= S - rows) {
                    float dy = R - ((S - 1 - i) + 0.5f);
                    inset = R - (float) Math.sqrt(Math.max(0f, R * R - dy * dy));
                }
                Theme.span(c, X0, Y0 + i, S, inset, col);
            }
            if (cacheS != S) buildPulse(S);
            for (int[] r : pulseRuns) {
                c.fill(X0 + r[0], Y0 + r[1], X0 + r[0] + r[2], Y0 + r[1] + 1, Theme.a(0xFFFFFFFF, alpha * r[3] / 255f));
            }
        } finally {
            Theme.popPx(c);
        }
        return true;
    }
}
