package com.loy.client;

import net.minecraft.client.gui.DrawContext;

/** Тёмно-красный фон с частицами, свечением и бегущей линией. */
public final class Backdrop {
    private Backdrop() {}

    private static float frac(double v) { return (float) (v - Math.floor(v)); }

    public static void render(DrawContext c, int width, int height) {
        long ms = System.currentTimeMillis();
        int accent = Theme.accent();

        for (int yy = 0; yy < height; yy += 2) {
            c.fill(0, yy, width, yy + 2, Theme.lerp(0xFF05040B, 0xFF150C33, yy / (float) height));
        }
        int gh = Math.min(110, height / 2);
        for (int i = 0; i < gh; i++) {
            float k = i / (float) gh;
            c.fill(0, height - gh + i, width, height - gh + i + 1, Theme.a(accent, 0.34f * k * k));
        }
        int vw = Math.min(60, width / 6);
        for (int i = 0; i < vw; i++) {
            float k = 1f - i / (float) vw;
            int col = Theme.a(0xFF000000, 0.55f * k * k);
            c.fill(i, 0, i + 1, height, col);
            c.fill(width - i - 1, 0, width - i, height, col);
        }
        for (int i = 0; i < 42; i++) {
            double seed = i * 12.9898;
            float fx = frac(Math.sin(seed) * 43758.5453);
            float fy = frac(Math.sin(seed * 1.7) * 12345.678);
            float spd = 6f + 16f * frac(Math.sin(seed * 2.3) * 999.1);
            int sz = 1 + (i % 3);
            float x = fx * width + (float) Math.sin(ms / 1600.0 + i) * 8f;
            float y = (((fy * height - (ms / 1000f) * spd) % height) + height) % height;
            float tw = 0.5f + 0.5f * (float) Math.sin(ms / 700.0 + i * 1.3);
            int px = (int) x, py = (int) y;
            c.fill(px, py, px + sz, py + sz, Theme.a(Theme.accentLight(), (0.10f + 0.35f * tw) * (y / height * 0.6f + 0.4f)));
        }

        Theme.gradHThin(c, 0, 0, width, accent, Theme.accent2());
        int seg = 100;
        int sx = (int) (((ms % 3600L) / 3600f) * (width + seg)) - seg;
        for (int i = 0; i < seg; i++) {
            int x = sx + i;
            if (x < 0 || x >= width) continue;
            Theme.fillPx(c, x, 0, Theme.gs(), 1, Theme.a(Theme.accentLight(), 1f - Math.abs(2f * i / seg - 1f)));
        }
    }
}
