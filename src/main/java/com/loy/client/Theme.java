package com.loy.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Тёмно-красная палитра и рисовалки 3loyClient. */
public final class Theme {
    private Theme() {}

    public static final int[] ACCENTS = {0xFFC4141F, 0xFFE0243C, 0xFF9B0E16, 0xFFFF3B3B};
    public static final String[] ACCENT_NAMES = {"Багровый", "Рубиновый", "Кровавый", "Алый"};

    public static final int TEXT       = 0xFFF4ECEC;
    public static final int TEXT_DIM   = 0xFFA08C8E;
    public static final int BG         = 0xFF0B0506;
    public static final int PANEL      = 0xFF140909;
    public static final int SIDEBAR    = 0xFF0D0607;
    public static final int CARD       = 0xFF1D0E10;
    public static final int CARD_HOVER = 0xFF2B1316;
    public static final int OFF        = 0xFF3A2A2C;
    public static final int LINE       = 0xFF2E1519;

    public static int accent() { return ACCENTS[Math.floorMod(LoyConfig.accent, ACCENTS.length)]; }
    public static int accentDim() { return lerp(accent(), 0xFF000000, 0.45f); }
    public static int accentLight() { return lerp(accent(), 0xFFFFFFFF, 0.42f); }

    /** Умножает прозрачность цвета на m. */
    public static int a(int c, float m) {
        int al = (int) (((c >>> 24) & 255) * LoyAnim.clamp01(m));
        return (al << 24) | (c & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = LoyAnim.clamp01(t);
        int a = mix((c1 >>> 24) & 255, (c2 >>> 24) & 255, t);
        int r = mix((c1 >>> 16) & 255, (c2 >>> 16) & 255, t);
        int g = mix((c1 >>> 8) & 255, (c2 >>> 8) & 255, t);
        int b = mix(c1 & 255, c2 & 255, t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int mix(int x, int y, float t) { return (int) (x + (y - x) * t); }

    /** Прямоугольник со срезанными углами. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        c.fill(x + 1, y, x + w - 1, y + h, color);
        c.fill(x, y + 1, x + 1, y + h - 1, color);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Горизонтальный градиент. */
    public static void gradH(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i++) {
            c.fill(x + i, y, x + i + 1, y + h, lerp(c1, c2, i / (float) Math.max(1, w - 1)));
        }
    }

    /** Весь текст клиента — жирный. */
    public static Text bold(String s) { return Text.literal(s).formatted(Formatting.BOLD); }

    public static int width(TextRenderer tr, String s) { return tr.getWidth(bold(s)); }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        if ((color >>> 24) < 8) return;
        c.drawText(tr, bold(s), x, y, color, shadow);
    }

    public static int spacedWidth(TextRenderer tr, String s, int spacing) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) w += width(tr, String.valueOf(s.charAt(i))) + spacing;
        return Math.max(0, w - spacing);
    }

    /** Текст с разрядкой между буквами — для заголовков. */
    public static void spaced(DrawContext c, TextRenderer tr, String s, int x, int y, int color, int spacing, boolean shadow) {
        if ((color >>> 24) < 8) return;
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            c.drawText(tr, bold(ch), cx, y, color, shadow);
            cx += width(tr, ch) + spacing;
        }
    }

    /** Рисует 8x8 иконку-битмап. */
    public static void icon(DrawContext c, String[] bm, int x, int y, int scale, int color) {
        if ((color >>> 24) < 4) return;
        for (int r = 0; r < bm.length; r++)
            for (int col = 0; col < bm[r].length(); col++)
                if (bm[r].charAt(col) == '#')
                    c.fill(x + col * scale, y + r * scale, x + col * scale + scale, y + r * scale + scale, color);
    }
}
