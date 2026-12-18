package com.loy.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.lang.reflect.Method;

/** Фиолетово-сине-чёрная палитра и рисовалки 3loyClient. */
public final class Theme {
    private Theme() {}

    // пары цветов: основной -> дополнительный (для градиентов)
    public static final int[] ACCENTS  = {0xFF8B5CF6, 0xFF6366F1, 0xFFA855F7, 0xFF3B82F6};
    public static final int[] ACCENTS2 = {0xFF3B82F6, 0xFF22D3EE, 0xFFEC4899, 0xFF8B5CF6};
    public static final String[] ACCENT_NAMES = {"Фиолет", "Индиго", "Пурпур", "Океан"};

    public static final int TEXT       = 0xFFEEEAFF;
    public static final int TEXT_DIM   = 0xFF8F87B5;
    public static final int BG         = 0xFF08060F;
    public static final int PANEL      = 0xFF0F0B1C;
    public static final int SIDEBAR    = 0xFF0A0812;
    public static final int CARD       = 0xFF171230;
    public static final int CARD_HOVER = 0xFF211A45;
    public static final int OFF        = 0xFF2A2547;
    public static final int LINE       = 0xFF241D45;

    private static int idx() { return Math.floorMod(LoyConfig.accent, ACCENTS.length); }
    public static int accent() { return ACCENTS[idx()]; }
    public static int accent2() { return ACCENTS2[idx()]; }
    public static int accentDim() { return lerp(accent(), 0xFF000000, 0.5f); }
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

    /**
     * Скруглённый прямоугольник. Рисуется в пикселях экрана (а не в крупных пикселях интерфейса),
     * поэтому края получаются гладкими и чёткими при любом GUI scale.
     */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        if (mOk) {
            int g = guiScale();
            if (rrectPx(c, x * g, y * g, w * g, h * g, 2f * g, color)) return;
        }
        rrectGui(c, x, y, w, h, color);
    }

    /** Запасной вариант в пикселях интерфейса (если масштабирование недоступно). */
    private static void rrectGui(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        if (w < 5 || h < 5) {
            c.fill(x + 1, y, x + w - 1, y + h, color);
            c.fill(x, y + 1, x + 1, y + h - 1, color);
            c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
            return;
        }
        int aa = a(color, 0.55f);
        c.fill(x + 2, y, x + w - 2, y + h, color);
        c.fill(x, y + 2, x + 2, y + h - 2, color);
        c.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        // углы: внутренний пиксель целиком и два крайних с половинной прозрачностью
        c.fill(x + 1, y + 1, x + 2, y + 2, color);
        c.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        c.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        c.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 1, y, x + 2, y + 1, aa);
        c.fill(x, y + 1, x + 1, y + 2, aa);
        c.fill(x + w - 2, y, x + w - 1, y + 1, aa);
        c.fill(x + w - 1, y + 1, x + w, y + 2, aa);
        c.fill(x + 1, y + h - 1, x + 2, y + h, aa);
        c.fill(x, y + h - 2, x + 1, y + h - 1, aa);
        c.fill(x + w - 2, y + h - 1, x + w - 1, y + h, aa);
        c.fill(x + w - 1, y + h - 2, x + w, y + h - 1, aa);
    }

    /** Горизонтальный градиент. */
    public static void gradH(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i++) {
            c.fill(x + i, y, x + i + 1, y + h, lerp(c1, c2, i / (float) Math.max(1, w - 1)));
        }
    }

    /** Тонкий (в один пиксель экрана) горизонтальный градиент: для декоративных линий. */
    public static void gradHThin(DrawContext c, int x, int y, int w, int c1, int c2) {
        if (mOk && pushPx(c)) {
            try {
                int g = guiScale();
                int W = w * g;
                int step = 6;
                for (int i = 0; i < W; i += step) {
                    int e = Math.min(W, i + step);
                    float t = ((i + e) / 2f) / Math.max(1, W - 1);
                    c.fill(x * g + i, y * g, x * g + e, y * g + 1, lerp(c1, c2, t));
                }
            } finally {
                popPx(c);
            }
            return;
        }
        gradH(c, x, y, w, 1, c1, c2);
    }

    /** Вертикальный градиент. */
    public static void gradV(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < h; i++) {
            c.fill(x, y + i, x + w, y + i + 1, lerp(c1, c2, i / (float) Math.max(1, h - 1)));
        }
    }

    // ------------------------------------------------------------ жирный текст

    /** Весь текст клиента — жирный. */
    public static Text bold(String s) { return Text.literal(s).formatted(Formatting.BOLD); }

    private static float widthF(TextRenderer tr, String s) { return tr.getWidth(bold(s)) * hudScale(); }

    /** Ширина текста в том размере, в котором он рисуется. */
    public static int width(TextRenderer tr, String s) { return Math.round(widthF(tr, s)); }

    /** Мелкий жирный текст. Y — верх строки обычного размера: мелкий текст центрируется на том же месте. */
    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        if ((color >>> 24) < 8) return;
        textS(c, tr, s, x, y + 9f * (1f - hudScale()) / 2f, color, shadow);
    }

    public static int spacedWidth(TextRenderer tr, String s, int spacing) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += widthF(tr, String.valueOf(s.charAt(i))) + spacing;
        return Math.max(0, Math.round(w - spacing));
    }

    /** Текст с разрядкой между буквами — для заголовков. */
    public static void spaced(DrawContext c, TextRenderer tr, String s, int x, int y, int color, int spacing, boolean shadow) {
        if ((color >>> 24) < 8) return;
        float cx = x;
        float yy = y + 9f * (1f - hudScale()) / 2f;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            textS(c, tr, ch, cx, yy, color, shadow);
            cx += widthF(tr, ch) + spacing;
        }
    }

    /** Плашка со скруглёнными концами («таблетка»). */
    public static void pill(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        if (mOk) {
            int g = guiScale();
            if (rrectPx(c, x * g, y * g, w * g, h * g, h * g / 2f, color)) return;
        }
        pillGui(c, x, y, w, h, color);
    }

    /** Таблетка с тонкой (в один пиксель экрана) рамкой. */
    public static void pillBordered(DrawContext c, int x, int y, int w, int h, int border, int fill) {
        if (w <= 2 || h <= 2) return;
        if (mOk) {
            int g = guiScale();
            int X = x * g, Y = y * g, W = w * g, H = h * g;
            if (rrectPx(c, X, Y, W, H, H / 2f, border)) {
                rrectPx(c, X + 1, Y + 1, W - 2, H - 2, H / 2f - 1f, fill);
                return;
            }
        }
        pillGui(c, x, y, w, h, border);
        pillGui(c, x + 1, y + 1, w - 2, h - 2, fill);
    }

    private static void pillGui(DrawContext c, int x, int y, int w, int h, int color) {
        float r = h / 2f;
        for (int i = 0; i < h; i++) {
            float dy = i + 0.5f - r;
            float inset = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
            int p0 = (int) Math.floor(inset);
            float cov = 1f - (inset - p0);
            if (x + p0 + 1 < x + w - p0 - 1) c.fill(x + p0 + 1, y + i, x + w - p0 - 1, y + i + 1, color);
            int edge = a(color, cov);
            c.fill(x + p0, y + i, x + p0 + 1, y + i + 1, edge);
            c.fill(x + w - p0 - 1, y + i, x + w - p0, y + i + 1, edge);
        }
    }

    // ------------------------------------------------------------ рисование в пикселях экрана

    /** Размер одного пикселя интерфейса в пикселях экрана. */
    public static int gs() { return guiScale(); }

    public static boolean nativeOk() { return mOk; }

    /** Включает систему координат в пикселях экрана. Обязательно закрыть через popPx. */
    public static boolean pushPx(DrawContext c) {
        if (!mOk) return false;
        float k = 1f / guiScale();
        Object st = c.getMatrices();
        boolean pushed = false;
        try {
            mPush.invoke(st);
            pushed = true;
            mScale.invoke(st, k, k);
            return true;
        } catch (Throwable t) {
            if (pushed) {
                try { mPop.invoke(st); } catch (Throwable ignored) { }
            }
            return false;
        }
    }

    public static void popPx(DrawContext c) {
        try { mPop.invoke(c.getMatrices()); } catch (Throwable ignored) { }
    }

    /** Строка пикселей со сглаженными краями: inset — на сколько пикселей край сдвинут внутрь. */
    public static void span(DrawContext c, int X, int Y, int W, float inset, int color) {
        int p0 = (int) Math.floor(inset);
        float cov = 1f - (inset - p0);
        if (X + p0 + 1 < X + W - p0 - 1) c.fill(X + p0 + 1, Y, X + W - p0 - 1, Y + 1, color);
        int edge = a(color, cov);
        c.fill(X + p0, Y, X + p0 + 1, Y + 1, edge);
        c.fill(X + W - p0 - 1, Y, X + W - p0, Y + 1, edge);
    }

    /** Скруглённый прямоугольник в пикселях экрана (X, Y, W, H и радиус r в пикселях экрана). */
    public static boolean rrectPx(DrawContext c, int X, int Y, int W, int H, float r, int color) {
        if (!pushPx(c)) return false;
        try {
            r = Math.max(0f, Math.min(r, Math.min(W, H) / 2f));
            int rows = Math.min((int) Math.ceil(r), H / 2);
            for (int i = 0; i < rows; i++) {
                float dy = r - (i + 0.5f);
                float inset = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
                span(c, X, Y + i, W, inset, color);
                span(c, X, Y + H - 1 - i, W, inset, color);
            }
            if (H - 2 * rows > 0) c.fill(X, Y + rows, X + W, Y + H - rows, color);
        } finally {
            popPx(c);
        }
        return true;
    }

    /** Заливка с размерами в пикселях экрана (например, тонкие линии шириной в один пиксель). */
    public static void fillPx(DrawContext c, int xGui, int yGui, int wPx, int hPx, int color) {
        if ((color >>> 24) == 0) return;
        if (mOk) {
            int g = guiScale();
            if (pushPx(c)) {
                try {
                    c.fill(xGui * g, yGui * g, xGui * g + wPx, yGui * g + hPx, color);
                } finally {
                    popPx(c);
                }
                return;
            }
        }
        c.fill(xGui, yGui, xGui + Math.max(1, wPx / 3), yGui + Math.max(1, hPx / 3), color);
    }

    // ------------------------------------------------------------ мелкий жирный текст для HUD

    private static boolean mInit, mOk;
    private static Method mPush, mPop, mTranslate, mScale;

    /** Готовит масштабирование текста. Методы матрицы ищутся рефлексией, чтобы не зависеть от версии. */
    public static void prepare(DrawContext c) {
        if (mInit) return;
        mInit = true;
        try {
            Object st = c.getMatrices();
            Class<?> k = st.getClass();
            mPush = k.getMethod("pushMatrix");
            mPop = k.getMethod("popMatrix");
            mTranslate = k.getMethod("translate", float.class, float.class);
            mScale = k.getMethod("scale", float.class, float.class);
            mOk = true;
        } catch (Throwable t) {
            mOk = false;
        }
    }

    private static int guiScale() {
        try {
            Window w = MinecraftClient.getInstance().getWindow();
            return Math.max(1, Math.round(w.getFramebufferWidth() / (float) Math.max(1, w.getScaledWidth())));
        } catch (Throwable t) {
            return 2;
        }
    }

    /**
     * Масштаб мелкого текста. Подбирается так, чтобы один пиксель шрифта занимал целое число пикселей экрана:
     * тогда текст получается чётким, без рваных краёв. Если матрицу получить не удалось — обычный размер.
     */
    public static float hudScale() {
        if (!mOk) return 1f;
        int g = guiScale();
        int k = Math.max(1, Math.round(0.7f * g));
        return Math.min(1f, k / (float) g);
    }

    public static int widthS(TextRenderer tr, String s) { return width(tr, s); }

    public static void textS(DrawContext c, TextRenderer tr, String s, float x, float y, int color, boolean shadow) {
        if ((color >>> 24) < 8) return;
        prepare(c);
        float sc = hudScale();
        if (!mOk || sc == 1f) {
            c.drawText(tr, bold(s), Math.round(x), Math.round(y), color, shadow);
            return;
        }
        // привязка к пикселям экрана: иначе буквы «плывут» и выглядят размытыми
        int g = guiScale();
        x = Math.round(x * g) / (float) g;
        y = Math.round(y * g) / (float) g;
        Object st = c.getMatrices();
        boolean pushed = false;
        try {
            mPush.invoke(st);
            pushed = true;
            mTranslate.invoke(st, x, y);
            mScale.invoke(st, sc, sc);
            c.drawText(tr, bold(s), 0, 0, color, shadow);
        } catch (Throwable t) {
            // пропускаем кадр
        } finally {
            if (pushed) {
                try { mPop.invoke(st); } catch (Throwable ignored) { }
            }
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
