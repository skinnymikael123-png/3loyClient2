package com.loy.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Собственный главный экран 3loyClient: тёмный фон с частицами, большой логотип и плоские кнопки. */
public class LoyTitleScreen extends Screen {
    private static final class Btn {
        String id, label;
        int x, y, w, h;
        boolean accent;
        Runnable action;
    }

    private static final DateTimeFormatter F24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter F24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter F12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter F12S = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH);

    private final LoyAnim.Clock clock = new LoyAnim.Clock();
    private final Map<String, Float> hov = new HashMap<>();
    private final List<Btn> btns = new ArrayList<>();
    private float t, dt;
    private int logoY;
    private boolean compact;

    public LoyTitleScreen() { super(Text.literal("3loyClient")); }

    @Override
    protected void init() {
        btns.clear();
        compact = height < 250;
        int bw = Math.min(compact ? 180 : 210, width - 40);
        int bh = compact ? 22 : 26;
        int gap = 6;
        int logoBlock = compact ? 34 : 44;
        int stack = 4 * bh + 3 * gap;
        int total = logoBlock + (compact ? 12 : 18) + stack;
        logoY = Math.max(8, (height - total) / 2);
        int x = width / 2 - bw / 2;
        int y = logoY + logoBlock + (compact ? 12 : 18);

        add("sp", "ОДИНОЧНАЯ ИГРА", x, y, bw, bh, false,
                () -> client.setScreen(new SelectWorldScreen(this)));
        y += bh + gap;
        add("mp", "СЕТЕВАЯ ИГРА", x, y, bw, bh, false,
                () -> client.setScreen(new MultiplayerScreen(this)));
        y += bh + gap;
        add("loy", "МЕНЮ КЛИЕНТА", x, y, bw, bh, true,
                () -> client.setScreen(new LoyScreen()));
        y += bh + gap;
        int half = (bw - gap) / 2;
        add("opt", "НАСТРОЙКИ", x, y, half, bh, false,
                () -> client.setScreen(new OptionsScreen(this, client.options)));
        add("quit", "ВЫХОД", x + half + gap, y, half, bh, false,
                () -> client.scheduleStop());
    }

    private void add(String id, String label, int x, int y, int w, int h, boolean accent, Runnable action) {
        Btn b = new Btn();
        b.id = id; b.label = label; b.x = x; b.y = y; b.w = w; b.h = h; b.accent = accent; b.action = action;
        btns.add(b);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* фон рисуем сами */ }

    @Override
    public boolean shouldPause() { return false; }

    // без @Override: на главном экране ESC ничего не закрывает
    public boolean shouldCloseOnEsc() { return false; }

    private float hv(String key, boolean on) {
        float v = hov.getOrDefault(key, 0f);
        v = LoyAnim.approach(v, on ? 1f : 0f, 16f, dt);
        hov.put(key, v);
        return v;
    }

    private static float frac(double v) { return (float) (v - Math.floor(v)); }

    // ------------------------------------------------------------ render

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        dt = clock.dt();
        t += dt;
        long ms = System.currentTimeMillis();
        int accent = Theme.accent();

        // фон: тёмный вертикальный градиент
        for (int yy = 0; yy < height; yy += 2) {
            c.fill(0, yy, width, yy + 2, Theme.lerp(0xFF070304, 0xFF1D0709, yy / (float) height));
        }
        // красное свечение снизу
        int gh = Math.min(110, height / 2);
        for (int i = 0; i < gh; i++) {
            float k = i / (float) gh;
            c.fill(0, height - gh + i, width, height - gh + i + 1, Theme.a(accent, 0.34f * k * k));
        }
        // виньетка по бокам
        int vw = Math.min(60, width / 6);
        for (int i = 0; i < vw; i++) {
            float k = 1f - i / (float) vw;
            int col = Theme.a(0xFF000000, 0.55f * k * k);
            c.fill(i, 0, i + 1, height, col);
            c.fill(width - i - 1, 0, width - i, height, col);
        }
        // плавающие частицы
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

        // верхняя линия с бегущим бликом
        Theme.gradH(c, 0, 0, width, 1, accent, Theme.a(accent, 0f));
        int seg = 100;
        int sx = (int) (((ms % 3600L) / 3600f) * (width + seg)) - seg;
        for (int i = 0; i < seg; i++) {
            int x = sx + i;
            if (x < 0 || x >= width) continue;
            c.fill(x, 0, x + 1, 1, Theme.a(Theme.accentLight(), 1f - Math.abs(2f * i / seg - 1f)));
        }

        float intro = LoyConfig.menuAnim() ? LoyAnim.easeOut(t / 0.6f) : 1f;
        drawLogo(c, intro);
        for (int i = 0; i < btns.size(); i++) drawButton(c, btns.get(i), i, mx, my);
        drawStats(c);
        drawFooter(c);
    }

    private void drawLogo(DrawContext c, float a) {
        int scale = compact ? 3 : 4;
        int emb = compact ? 34 : 44;
        String name = "3LOY";
        int textW = Logo.width(name, scale);
        int groupW = emb + 12 + textW;
        int x = width / 2 - groupW / 2;
        int y = logoY - Math.round((1f - a) * 12f);
        Logo.emblem(c, x, y, emb, a);
        int tx = x + emb + 12;
        Logo.draw(c, name, tx, y, scale, Theme.accentLight(), Theme.accent(), a);
        int below = y + 7 * scale + 5;
        Theme.spaced(c, textRenderer, "CLIENT", tx, below, Theme.a(Theme.TEXT, a), compact ? 5 : 8, true);
    }

    private void drawButton(DrawContext c, Btn b, int idx, int mx, int my) {
        float ap = LoyConfig.menuAnim() ? LoyAnim.easeOut((t - 0.15f - idx * 0.07f) / 0.35f) : 1f;
        if (ap <= 0f) return;
        int y = b.y + Math.round((1f - ap) * 10f);
        boolean hover = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
        float hh = hv("b" + b.id, hover);

        int base = b.accent ? Theme.accentDim() : Theme.a(0xFF160A0B, 0.82f);
        int over = b.accent ? Theme.accent() : Theme.a(0xFF2D1417, 0.92f);
        Theme.rrect(c, b.x, y, b.w, b.h, Theme.a(Theme.lerp(base, over, hh), ap));
        // акцентная полоска слева и линия снизу, растущая при наведении
        Theme.rrect(c, b.x, y + 3, 3, b.h - 6, Theme.a(b.accent ? Theme.accentLight() : Theme.accent(), ap));
        int lw = Math.round(b.w * hh);
        c.fill(b.x + (b.w - lw) / 2, y + b.h - 1, b.x + (b.w + lw) / 2, y + b.h, Theme.a(Theme.accentLight(), ap));

        int tw = Theme.spacedWidth(textRenderer, b.label, 2);
        int tx = b.x + b.w / 2 - tw / 2 + Math.round(hh * 1f);
        int col = Theme.lerp(b.accent ? Theme.TEXT : Theme.TEXT_DIM, Theme.TEXT, hh);
        Theme.spaced(c, textRenderer, b.label, tx, y + b.h / 2 - 4, Theme.a(col, ap), 2, true);
    }

    private void drawStats(DrawContext c) {
        int y = 8;
        if (LoyModule.get("fps").enabled) y = statBox(c, y, "FPS", String.valueOf(client.getCurrentFps()));
        if (LoyModule.get("memory").enabled) {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) / 1048576L;
            y = statBox(c, y, "RAM", used + "/" + (r.maxMemory() / 1048576L) + " MB");
        }
        LoyModule clockM = LoyModule.get("clock");
        if (clockM.enabled) {
            boolean h24 = clockM.s("h24").on(), sec = clockM.s("seconds").on();
            DateTimeFormatter f = h24 ? (sec ? F24S : F24) : (sec ? F12S : F12);
            statBox(c, y, "TIME", LocalTime.now().format(f));
        }
    }

    private int statBox(DrawContext c, int y, String label, String value) {
        int w = Theme.width(textRenderer, label) + Theme.width(textRenderer, value) + 13;
        Theme.rrect(c, 8, y, w, 13, Theme.a(Theme.BG, 0.75f));
        Theme.rrect(c, 8, y + 2, 2, 9, Theme.accent());
        Theme.text(c, textRenderer, label, 14, y + 3, Theme.accentLight(), true);
        Theme.text(c, textRenderer, value, 17 + Theme.width(textRenderer, label), y + 3, Theme.TEXT, true);
        return y + 15;
    }

    private void drawFooter(DrawContext c) {
        // профиль слева снизу
        String nick = client.getSession() != null ? client.getSession().getUsername() : "Player";
        int w = Math.max(Theme.width(textRenderer, nick), Theme.width(textRenderer, "Fabric 1.21.11")) + 34;
        int y = height - 34;
        Theme.rrect(c, 8, y, w, 26, Theme.a(Theme.BG, 0.78f));
        Theme.rrect(c, 12, y + 4, 18, 18, Theme.accentDim());
        String letter = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase();
        Theme.text(c, textRenderer, letter, 21 - Theme.width(textRenderer, letter) / 2, y + 9, Theme.TEXT, true);
        Theme.text(c, textRenderer, nick, 36, y + 4, Theme.TEXT, true);
        Theme.text(c, textRenderer, "Fabric 1.21.11", 36, y + 15, Theme.TEXT_DIM, false);

        String v = "3loyClient v4";
        Theme.text(c, textRenderer, v, width - 8 - Theme.width(textRenderer, v), height - 16, Theme.a(Theme.TEXT, 0.7f), true);
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            for (Btn b : btns) {
                if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
