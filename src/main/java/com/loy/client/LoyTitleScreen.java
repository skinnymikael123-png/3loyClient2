package com.loy.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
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

/** Собственный главный экран 3loy Visuals: тёмный фон с частицами, большой логотип и плоские кнопки. */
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
    private boolean consentShown;

    public LoyTitleScreen() { super(Text.literal("3loy Visuals")); }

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
                () -> client.setScreen(new LoyServersScreen(this)));
        y += bh + gap;
        add("loy", "МЕНЮ VISUALS", x, y, bw, bh, true,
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
        Theme.prepare(c);
        if (Telemetry.available() && !LoyConfig.telemetryAsked() && !consentShown) {
            consentShown = true;
            client.setScreen(new ConsentScreen(this));
            return;
        }
        t += dt;
        Backdrop.render(c, width, height);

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
        Logo.draw(c, name, tx, y, scale, Theme.accentLight(), Theme.accent2(), a);
        int below = y + 7 * scale + 5;
        Theme.spaced(c, textRenderer, "VISUALS", tx, below, Theme.a(Theme.TEXT, a), compact ? 5 : 8, true);
    }

    private void drawButton(DrawContext c, Btn b, int idx, int mx, int my) {
        float ap = LoyConfig.menuAnim() ? LoyAnim.easeOut((t - 0.15f - idx * 0.07f) / 0.35f) : 1f;
        if (ap <= 0f) return;
        int y = b.y + Math.round((1f - ap) * 10f);
        boolean hover = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
        float hh = hv("b" + b.id, hover);

        int base = b.accent ? Theme.accentDim() : Theme.a(0xFF0F0B1C, 0.86f);
        int over = b.accent ? Theme.accent() : Theme.a(0xFF211A45, 0.95f);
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
        LoyModule hub = LoyModule.get("hub");
        if (!hub.enabled) return;
        List<String[]> segs = new ArrayList<>();
        if (hub.s("name").on()) segs.add(new String[]{"3loy Visuals", ""});
        if (hub.s("fps").on()) segs.add(new String[]{String.valueOf(client.getCurrentFps() + (int) hub.s("fpsAdd").value), "FPS"});
        LoyHud.drawPill(c, textRenderer, 8, 8, segs, hub.s("logo").on(), 1f);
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

        String v = "3loy Visuals v" + LoyClient.VERSION;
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
