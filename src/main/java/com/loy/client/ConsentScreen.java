package com.loy.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

/** Вопрос при первом запуске: можно ли показывать игрока в онлайн-статистике клиента. */
public class ConsentScreen extends Screen {
    private static final String[] LINES = {
        "Включить онлайн-статистику и значок 3loy Visuals?",
        "",
        "Если разрешишь, примерно раз в 20 секунд отправляются:",
        "ник, адрес сервера, на котором ты играешь,",
        "версия мода и случайный ID установки.",
        "",
        "Другие игроки с 3loy Visuals на этом же сервере увидят",
        "значок возле твоего ника, а ты возле их ников.",
        "",
        "Пароли и другие данные не отправляются.",
        "Это можно выключить в Настройках в любой момент."
    };

    private final Screen parent;
    private final LoyAnim.Clock clock = new LoyAnim.Clock();
    private final Map<String, Float> hov = new HashMap<>();
    private float t, dt;
    private int px, py, W, H;
    private int allowX, denyX, btnY, allowW, denyW;
    private static final int BTN_H = 20;

    public ConsentScreen(Screen parent) {
        super(Text.literal("Статистика"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        W = Math.min(380, width - 30);
        H = Math.min(206, height - 20);
        px = (width - W) / 2;
        py = (height - H) / 2;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* фон рисуем сами */ }

    @Override
    public boolean shouldPause() { return false; }

    // без @Override: ESC не закрывает окно, нужно ответить
    public boolean shouldCloseOnEsc() { return false; }

    private float hv(String key, boolean on) {
        float v = hov.getOrDefault(key, 0f);
        v = LoyAnim.approach(v, on ? 1f : 0f, 16f, dt);
        hov.put(key, v);
        return v;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void button(DrawContext c, int x, int y, int w, String label, boolean accent, int mx, int my, float ga) {
        float hh = hv("b" + label, inside(mx, my, x, y, w, BTN_H));
        int base = accent ? Theme.accentDim() : Theme.CARD;
        int over = accent ? Theme.accent() : Theme.CARD_HOVER;
        Theme.rrect(c, x, y, w, BTN_H, Theme.a(Theme.lerp(base, over, hh), ga));
        int lw = Math.round(w * hh);
        c.fill(x + (w - lw) / 2, y + BTN_H - 1, x + (w + lw) / 2, y + BTN_H, Theme.a(Theme.accentLight(), ga));
        int tw = Theme.spacedWidth(textRenderer, label, 0);
        Theme.spaced(c, textRenderer, label, x + w / 2 - tw / 2, y + BTN_H / 2 - 4,
                Theme.a(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, accent ? 1f : hh), ga), 0, true);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        dt = clock.dt();
        Theme.prepare(c);
        t += dt;
        Backdrop.render(c, width, height);
        float ga = LoyConfig.menuAnim() ? LoyAnim.easeOut(t / 0.4f) : 1f;
        int y0 = py + Math.round((1f - ga) * 12f);

        Theme.rrect(c, px - 1, y0 - 1, W + 2, H + 2, Theme.a(Theme.accentDim(), 0.7f * ga));
        Theme.rrect(c, px, y0, W, H, Theme.a(Theme.PANEL, 0.96f * ga));
        c.fill(px + 1, y0 + 1, px + W - 1, y0 + 2, Theme.a(Theme.accent(), 0.5f * ga));

        String title = "СТАТИСТИКА VISUALS";
        Theme.spaced(c, textRenderer, title, px + W / 2 - Theme.spacedWidth(textRenderer, title, 2) / 2, y0 + 14,
                Theme.a(Theme.TEXT, ga), 2, true);

        int ly = y0 + 36;
        for (int i = 0; i < LINES.length; i++) {
            String s = LINES[i];
            if (!s.isEmpty()) {
                int col = i == 0 ? Theme.TEXT : Theme.TEXT_DIM;
                Theme.text(c, textRenderer, s, px + W / 2 - Theme.width(textRenderer, s) / 2, ly, Theme.a(col, ga), i == 0);
            }
            ly += 11;
        }

        allowW = Theme.spacedWidth(textRenderer, "РАЗРЕШИТЬ", 0) + 28;
        denyW = Theme.spacedWidth(textRenderer, "НЕ РАЗРЕШАТЬ", 0) + 28;
        int total = allowW + 10 + denyW;
        allowX = px + W / 2 - total / 2;
        denyX = allowX + allowW + 10;
        btnY = y0 + H - BTN_H - 14;
        button(c, allowX, btnY, allowW, "РАЗРЕШИТЬ", true, mx, my, ga);
        button(c, denyX, btnY, denyW, "НЕ РАЗРЕШАТЬ", false, mx, my, ga);
    }

    private void choose(boolean allow) {
        LoyConfig.consentVersion = LoyConfig.CONSENT_VERSION;
        LoyConfig.STATS.value = allow ? 1f : 0f;
        LoyConfig.STATS.anim = allow ? 1f : 0f;
        LoyConfig.save();
        client.setScreen(parent);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            if (inside(mx, my, allowX, btnY, allowW, BTN_H)) { choose(true); return true; }
            if (inside(mx, my, denyX, btnY, denyW, BTN_H)) { choose(false); return true; }
        }
        return super.mouseClicked(click, doubled);
    }
}
