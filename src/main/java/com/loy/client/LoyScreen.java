package com.loy.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class LoyScreen extends Screen {
    private enum Tab {
        MODS("Mods"), SETTINGS("Settings"), COSMETICS("Cosmetics"), EMOTES("Emotes"), CONFIGS("Configs");
        final String label;
        Tab(String l) { label = l; }
    }

    private static final int W = 380, H = 220, SIDE = 86;
    private static final int COLS = 3, CARD_W = 90, CARD_H = 56, GAP = 6;

    private Tab tab = Tab.MODS;
    private TextFieldWidget search;
    private int scroll = 0;
    private int px, py;

    public LoyScreen() { super(Text.literal("3loyClient")); }

    @Override
    protected void init() {
        px = (width - W) / 2;
        py = (height - H) / 2;
        search = new TextFieldWidget(textRenderer, px + W - 118, py + 8, 108, 14, Text.literal("Search"));
        search.setPlaceholder(Text.literal("Search..."));
        addDrawableChild(search);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* свой фон ниже */ }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, Theme.DIM);
        // панель
        c.fill(px - 1, py - 1, px + W + 1, py + H + 1, Theme.BORDER);
        c.fill(px, py, px + W, py + H, Theme.PANEL);
        c.fill(px, py, px + SIDE, py + H, Theme.SIDEBAR);

        // логотип
        c.drawText(textRenderer, "3LOY", px + 10, py + 10, Theme.ACCENT, true);
        c.drawText(textRenderer, "CLIENT", px + 10 + textRenderer.getWidth("3LOY "), py + 10, Theme.TEXT, false);
        c.fill(px + 10, py + 22, px + SIDE - 10, py + 23, Theme.ACCENT_DIM);

        // вкладки
        int ty = py + 32;
        for (Tab t : Tab.values()) {
            boolean active = t == tab;
            boolean hover = inside(mx, my, px + 6, ty, SIDE - 12, 16);
            if (active) c.fill(px + 6, ty, px + SIDE - 6, ty + 16, Theme.ACCENT_DIM);
            else if (hover) c.fill(px + 6, ty, px + SIDE - 6, ty + 16, Theme.CARD_HOVER);
            if (active) c.fill(px + 6, ty, px + 8, ty + 16, Theme.ACCENT);
            c.drawText(textRenderer, t.label, px + 14, ty + 4, active ? Theme.TEXT : Theme.TEXT_DIM, false);
            ty += 19;
        }

        // профиль внизу
        String nick = client != null && client.getSession() != null ? client.getSession().getUsername() : "Player";
        c.fill(px + 6, py + H - 26, px + SIDE - 6, py + H - 6, Theme.CARD);
        c.fill(px + 10, py + H - 22, px + 22, py + H - 10, Theme.ACCENT_DIM);
        c.drawText(textRenderer, nick, px + 26, py + H - 20, Theme.TEXT, false);

        // заголовок
        c.drawText(textRenderer, tab.label, px + SIDE + 10, py + 11, Theme.TEXT, true);
        search.visible = tab == Tab.MODS;

        switch (tab) {
            case MODS -> renderMods(c, mx, my);
            case SETTINGS -> renderSettings(c, mx, my);
            case CONFIGS -> renderConfigs(c, mx, my);
            default -> c.drawText(textRenderer, "Coming soon", px + SIDE + 10, py + 40, Theme.TEXT_DIM, false);
        }

        super.render(c, mx, my, delta); // виджеты (поле поиска)
    }

    // ---------- MODS ----------
    private List<LoyModule> visibleMods() {
        String q = search == null ? "" : search.getText().trim().toLowerCase();
        List<LoyModule> out = new ArrayList<>();
        for (LoyModule m : LoyModule.ALL) if (q.isEmpty() || m.name.toLowerCase().contains(q)) out.add(m);
        return out;
    }

    private int gridX() { return px + SIDE + 10; }
    private int gridY() { return py + 32; }
    private int gridH() { return H - 40; }

    private void renderMods(DrawContext c, int mx, int my) {
        List<LoyModule> mods = visibleMods();
        int x0 = gridX(), y0 = gridY();
        c.enableScissor(x0, y0, x0 + COLS * (CARD_W + GAP), y0 + gridH());
        for (int i = 0; i < mods.size(); i++) {
            LoyModule m = mods.get(i);
            int cx = x0 + (i % COLS) * (CARD_W + GAP);
            int cy = y0 + (i / COLS) * (CARD_H + GAP) - scroll;
            boolean hover = inside(mx, my, cx, cy, CARD_W, CARD_H) && my >= y0 && my < y0 + gridH();
            c.fill(cx, cy, cx + CARD_W, cy + CARD_H, hover ? Theme.CARD_HOVER : Theme.CARD);

            // иконка 16x16 (в видео была заметно крупнее)
            drawIcon(c, m.icon, cx + CARD_W / 2 - 8, cy + 8, 2, m.enabled ? Theme.TEXT : Theme.TEXT_DIM);
            String n = m.name;
            c.drawText(textRenderer, n, cx + CARD_W / 2 - textRenderer.getWidth(n) / 2, cy + 28, m.enabled ? Theme.TEXT : Theme.TEXT_DIM, false);

            // нижняя полоса
            int bc = !m.implemented ? Theme.OFF : (m.enabled ? Theme.ACCENT : Theme.ACCENT_DIM);
            String bt = !m.implemented ? "SOON" : (m.enabled ? "ENABLED" : "DISABLED");
            c.fill(cx, cy + CARD_H - 13, cx + CARD_W, cy + CARD_H, bc);
            c.drawText(textRenderer, bt, cx + CARD_W / 2 - textRenderer.getWidth(bt) / 2, cy + CARD_H - 11, Theme.TEXT, false);
        }
        c.disableScissor();
    }

    private int maxScroll() {
        int rows = (visibleMods().size() + COLS - 1) / COLS;
        return Math.max(0, rows * (CARD_H + GAP) - gridH());
    }

    // ---------- SETTINGS ----------
    private void renderSettings(DrawContext c, int mx, int my) {
        int x = px + SIDE + 10, y = py + 36;
        toggleRow(c, x, y, "Show HUD", LoyConfig.showHud);
        toggleRow(c, x, y + 20, "Text shadow", LoyConfig.textShadow);
    }

    private void toggleRow(DrawContext c, int x, int y, String label, boolean on) {
        int w = W - SIDE - 20;
        c.fill(x, y, x + w, y + 16, Theme.CARD);
        c.drawText(textRenderer, label, x + 6, y + 4, Theme.TEXT, false);
        int sx = x + w - 28;
        c.fill(sx, y + 3, sx + 22, y + 13, on ? Theme.ACCENT : Theme.OFF);
        c.fill(on ? sx + 13 : sx + 1, y + 4, on ? sx + 21 : sx + 9, y + 12, Theme.TEXT);
    }

    // ---------- CONFIGS ----------
    private void renderConfigs(DrawContext c, int mx, int my) {
        int x = px + SIDE + 10, y = py + 36;
        button(c, x, y, 90, 16, "SAVE CONFIG", inside(mx, my, x, y, 90, 16));
        button(c, x + 96, y, 90, 16, "LOAD CONFIG", inside(mx, my, x + 96, y, 90, 16));
        c.drawText(textRenderer, "config/3loyclient.properties", x, y + 26, Theme.TEXT_DIM, false);
    }

    private void button(DrawContext c, int x, int y, int w, int h, String t, boolean hover) {
        c.fill(x, y, x + w, y + h, hover ? Theme.ACCENT : Theme.ACCENT_DIM);
        c.drawText(textRenderer, t, x + w / 2 - textRenderer.getWidth(t) / 2, y + 4, Theme.TEXT, false);
    }

    // ---------- INPUT ----------
    // В 1.21.9+ сигнатура: mouseClicked(Click, boolean). Если у тебя другая — см. README.
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            // вкладки
            int ty = py + 32;
            for (Tab t : Tab.values()) {
                if (inside(mx, my, px + 6, ty, SIDE - 12, 16)) { tab = t; scroll = 0; return true; }
                ty += 19;
            }
            if (tab == Tab.MODS && inside(mx, my, gridX(), gridY(), COLS * (CARD_W + GAP), gridH())) {
                List<LoyModule> mods = visibleMods();
                for (int i = 0; i < mods.size(); i++) {
                    int cx = gridX() + (i % COLS) * (CARD_W + GAP);
                    int cy = gridY() + (i / COLS) * (CARD_H + GAP) - scroll;
                    if (inside(mx, my, cx, cy, CARD_W, CARD_H)) {
                        LoyModule m = mods.get(i);
                        if (m.implemented) { m.enabled = !m.enabled; LoyConfig.save(); }
                        return true;
                    }
                }
            }
            if (tab == Tab.SETTINGS) {
                int x = px + SIDE + 10, y = py + 36, w = W - SIDE - 20;
                if (inside(mx, my, x, y, w, 16)) { LoyConfig.showHud = !LoyConfig.showHud; LoyConfig.save(); return true; }
                if (inside(mx, my, x, y + 20, w, 16)) { LoyConfig.textShadow = !LoyConfig.textShadow; LoyConfig.save(); return true; }
            }
            if (tab == Tab.CONFIGS) {
                int x = px + SIDE + 10, y = py + 36;
                if (inside(mx, my, x, y, 90, 16)) { LoyConfig.save(); return true; }
                if (inside(mx, my, x + 96, y, 90, 16)) { LoyConfig.load(); return true; }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (tab == Tab.MODS) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (v * 18)));
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public boolean shouldPause() { return false; }

    // ---------- helpers ----------
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void drawIcon(DrawContext c, String[] bm, int x, int y, int s, int color) {
        for (int r = 0; r < bm.length; r++)
            for (int col = 0; col < bm[r].length(); col++)
                if (bm[r].charAt(col) == '#')
                    c.fill(x + col * s, y + r * s, x + col * s + s, y + r * s + s, color);
    }
}
