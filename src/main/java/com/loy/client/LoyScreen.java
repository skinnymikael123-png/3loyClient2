package com.loy.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LoyScreen extends Screen {
    private enum Tab {
        MODS("Модули"), SETTINGS("Настройки"), CONFIGS("Конфиги");
        final String label;
        Tab(String l) { label = l; }
    }

    private static final class Cell {
        LoyModule m;
        String header;
        int x, y, w, h;
    }

    private static final int SIDE = 98, ROW = 24, GAP = 6, CARD_H = 64, TAB_H = 18, TAB_STEP = 22, SLOT_H = 40;

    private final LoyAnim.Clock clock = new LoyAnim.Clock();
    private final Map<String, Float> hov = new HashMap<>();

    private Tab tab = Tab.MODS;
    private LoyModule page;
    private TextFieldWidget search;
    private String lastSearch = "";
    private String toast = "";
    private Setting dragSlider;

    private float openT, pageT, scrollCur, selY = -1f, toastT;
    private int scrollTarget, contentH;
    private int W, H, baseY, px, py, cx0, cy0, cw, ch, sbW;
    private float ga = 1f, la = 1f, dt;

    public LoyScreen() { super(Text.literal("3loy Visuals")); }

    // ------------------------------------------------------------ init

    @Override
    protected void init() {
        W = Math.min(470, width - 16);
        H = Math.min(276, height - 16);
        px = (width - W) / 2;
        baseY = (height - H) / 2;
        py = baseY;
        sbW = Math.max(60, Math.min(132, W - SIDE - 90));
        search = new TextFieldWidget(textRenderer, px + W - 14 - sbW + 8, py + 14, sbW - 16, 12, Text.literal("Search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Поиск..."));
        addDrawableChild(search);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* фон рисуем сами */ }

    @Override
    public boolean shouldPause() { return false; }

    // ------------------------------------------------------------ helpers

    private int col(int color) { return Theme.a(color, ga * la); }

    private void fill(DrawContext c, int x1, int y1, int x2, int y2, int color) { c.fill(x1, y1, x2, y2, col(color)); }

    private void rr(DrawContext c, int x, int y, int w, int h, int color) { Theme.rrect(c, x, y, w, h, col(color)); }

    private void txt(DrawContext c, String s, int x, int y, int color) {
        Theme.text(c, textRenderer, s, x, y, col(color), false);
    }

    /** Текст с мягкой тенью — для главных надписей. */
    private void txtD(DrawContext c, String s, int x, int y, int color) {
        Theme.text(c, textRenderer, s, x, y, col(color), true);
    }

    private void txtS(DrawContext c, String s, int x, int y, int color, int spacing) {
        Theme.spaced(c, textRenderer, s, x, y, col(color), spacing, true);
    }

    private float hv(String key, boolean on) {
        float v = hov.getOrDefault(key, 0f);
        v = LoyAnim.approach(v, on ? 1f : 0f, 16f, dt);
        hov.put(key, v);
        return v;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private float stagger(int idx) {
        if (!LoyConfig.menuAnim()) return 1f;
        return LoyAnim.easeOut((pageT - idx * 0.035f) / 0.3f);
    }

    private void clampScroll() {
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, contentH - ch)));
    }

    private void switchTab(Tab t) {
        tab = t;
        page = null;
        scrollTarget = 0;
        scrollCur = 0;
        pageT = 0;
        dragSlider = null;
    }

    private void openPage(LoyModule m) {
        page = m;
        scrollTarget = 0;
        scrollCur = 0;
        pageT = 0;
    }

    private int trackX() { return cx0 + cw - 150; }
    private static final int TRACK_W = 100;

    private int rowY(int i) { return cy0 + i * ROW - Math.round(scrollCur); }

    // ------------------------------------------------------------ render

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        dt = clock.dt();
        Theme.prepare(c);
        openT = LoyConfig.menuAnim() ? Math.min(1f, openT + dt * 4.5f) : 1f;
        ga = LoyAnim.easeOut(openT);
        la = 1f;
        pageT += dt;
        toastT = Math.max(0f, toastT - dt);
        py = baseY + Math.round((1f - ga) * 16f);
        cx0 = px + SIDE + 14;
        cy0 = py + 46;
        cw = W - SIDE - 28;
        ch = H - 46 - 12;

        // перетаскивание ползунка
        if (dragSlider != null) {
            long handle = client.getWindow().getHandle();
            boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (down) {
                dragSlider.setFromFraction((mx - trackX()) / (float) TRACK_W);
            } else {
                dragSlider = null;
                LoyConfig.save();
                if (page != null && page.id.equals("motionblur")) MotionBlur.onSettingsChanged();
            }
        }

        // затемнение и панель
        c.fill(0, 0, width, height, Theme.a(0xFF000000, 0.55f * ga));
        rr(c, px - 1, py - 1, W + 2, H + 2, Theme.a(Theme.accentDim(), 0.6f));
        rr(c, px, py, W, H, Theme.PANEL);
        fill(c, px + 1, py + 1, px + SIDE, py + H - 1, Theme.SIDEBAR);
        fill(c, px + SIDE, py + 1, px + SIDE + 1, py + H - 1, Theme.LINE);

        // верхняя линия с бегущим бликом
        int gx = px + SIDE + 1, gw = W - SIDE - 2;
        Theme.gradHThin(c, gx, py, gw, col(Theme.accent()), col(Theme.accent2()));
        int seg = 70;
        int sx = gx + (int) (((System.currentTimeMillis() % 3200L) / 3200f) * (gw + seg)) - seg;
        for (int i = 0; i < seg; i++) {
            int x = sx + i;
            if (x < gx || x >= gx + gw) continue;
            float a = 1f - Math.abs(2f * i / seg - 1f);
            Theme.fillPx(c, x, py, Theme.gs(), 1, Theme.a(Theme.accentLight(), a * ga));
        }

        renderSidebar(c, mx, my);
        renderHeader(c, mx, my);

        String mm = MotionBlur.pollMessage();
        if (mm != null) {
            toast = mm;
            toastT = 5f;
        }

        if (page != null) {
            renderRows(c, page.settings, false, mx, my);
        } else {
            switch (tab) {
                case MODS -> renderMods(c, mx, my);
                case SETTINGS -> renderRows(c, LoyConfig.globalUi(), true, mx, my);
                case CONFIGS -> renderConfigs(c, mx, my);
            }
        }

        if (toastT > 0f) {
            la = LoyAnim.clamp01(toastT * 2f);
            int tw = Theme.width(textRenderer, toast) + 20;
            int tx = cx0 + cw / 2 - tw / 2, ty = py + H - 32;
            rr(c, tx, ty, tw, 18, Theme.accentDim());
            txtD(c, toast, tx + 10, ty + 5, Theme.TEXT);
            la = 1f;
        }

        search.visible = tab == Tab.MODS && page == null && ga > 0.7f;
        search.setY(py + 14);
        super.render(c, mx, my, delta);
    }

    // ---- боковая панель ----

    private void renderSidebar(DrawContext c, int mx, int my) {
        int ly = py + 9;
        Logo.emblem(c, px + 10, ly, 28, ga * la);
        Logo.draw(c, "3LOY", px + 44, ly, 2, Theme.accentLight(), Theme.accent2(), ga * la);
        txtS(c, "VISUALS", px + 44, ly + 18, Theme.TEXT, 1);
        fill(c, px + 10, ly + 33, px + SIDE - 10, ly + 34, Theme.LINE);

        int tabTop = py + 48;
        Tab[] tabs = Tab.values();
        float targetY = tabTop + tab.ordinal() * TAB_STEP;
        if (selY < 0f) selY = targetY;
        selY = LoyAnim.approach(selY, targetY, 16f, dt);
        int sy = Math.round(selY);
        rr(c, px + 8, sy, SIDE - 16, TAB_H, Theme.a(Theme.accent(), 0.30f));
        fill(c, px + 8, sy + 3, px + 10, sy + TAB_H - 3, Theme.accent());

        for (int i = 0; i < tabs.length; i++) {
            int ty = tabTop + i * TAB_STEP;
            float hh = hv("tab" + i, inside(mx, my, px + 8, ty, SIDE - 16, TAB_H));
            boolean sel = tabs[i] == tab;
            if (!sel && hh > 0.01f) rr(c, px + 8, ty, SIDE - 16, TAB_H, Theme.a(Theme.CARD_HOVER, hh));
            txtD(c, tabs[i].label, px + 18 + Math.round(hh * 2f), ty + 5, Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, sel ? 1f : hh));
        }

        int ey = tabTop + tabs.length * TAB_STEP + 8;
        float eh = hv("edit", inside(mx, my, px + 8, ey, SIDE - 16, 20));
        rr(c, px + 8, ey, SIDE - 16, 20, Theme.lerp(Theme.CARD, Theme.accentDim(), eh));
        txtS(c, "ПРАВКА HUD", px + 8 + (SIDE - 16) / 2 - Theme.spacedWidth(textRenderer, "ПРАВКА HUD", 0) / 2, ey + 6,
                Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, eh), 0);

        String nick = client != null && client.getSession() != null ? client.getSession().getUsername() : "Player";
        rr(c, px + 8, py + H - 30, SIDE - 16, 22, Theme.CARD);
        rr(c, px + 12, py + H - 26, 14, 14, Theme.accentDim());
        String letter = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase();
        txt(c, letter, px + 19 - Theme.width(textRenderer, letter) / 2, py + H - 23, Theme.TEXT);
        String shown = nick;
        while (shown.length() > 1 && Theme.width(textRenderer, shown) > SIDE - 46) shown = shown.substring(0, shown.length() - 1);
        txt(c, shown, px + 31, py + H - 22, Theme.TEXT);
    }

    // ---- заголовок ----

    private String subtitle() {
        return switch (tab) {
            case MODS -> "ЛКМ вкл/выкл, ПКМ настройки";
            case SETTINGS -> "Общий вид и поведение мода";
            case CONFIGS -> "Быстрое переключение настроек";
        };
    }

    private void renderHeader(DrawContext c, int mx, int my) {
        if (page != null) {
            float b = hv("back", inside(mx, my, cx0 - 2, py + 9, 130, 22));
            txtD(c, "<", cx0 - Math.round(b * 2f), py + 12, Theme.lerp(Theme.TEXT_DIM, Theme.accentLight(), b));
            txtS(c, page.name.toUpperCase(), cx0 + 12, py + 12, Theme.TEXT, 2);
            txt(c, page.desc, cx0 + 12, py + 25, Theme.TEXT_DIM);
            float en = hv("e" + page.id, page.enabled);
            int tx = px + W - 14 - 26, ty = py + 13;
            rr(c, tx, ty, 26, 12, Theme.lerp(Theme.OFF, Theme.accent(), en));
            rr(c, tx + 2 + Math.round(en * 14f), ty + 2, 8, 8, Theme.TEXT);
            return;
        }
        txtS(c, tab.label.toUpperCase(), cx0, py + 12, Theme.TEXT, 2);
        txt(c, subtitle(), cx0, py + 25, Theme.TEXT_DIM);
        if (tab == Tab.MODS) {
            int bx = px + W - 14 - sbW, by = py + 9;
            boolean foc = search != null && search.isFocused();
            float f = hv("search", foc || inside(mx, my, bx, by, sbW, 20));
            rr(c, bx - 1, by - 1, sbW + 2, 22, Theme.lerp(Theme.LINE, Theme.accent(), f));
            rr(c, bx, by, sbW, 20, Theme.CARD);
        }
    }

    // ---- модули ----

    private List<Cell> layout(String q) {
        int cols = Math.max(2, Math.min(4, (cw + GAP) / (92 + GAP)));
        int cardW = (cw - GAP * (cols - 1)) / cols;
        List<Cell> out = new ArrayList<>();
        int y = 0;
        for (LoyModule.Cat cat : LoyModule.Cat.values()) {
            List<LoyModule> ms = new ArrayList<>();
            for (LoyModule m : LoyModule.ALL) {
                if (m.cat == cat && (q.isEmpty() || m.name.toLowerCase().contains(q))) ms.add(m);
            }
            if (ms.isEmpty()) continue;
            Cell hd = new Cell();
            hd.header = cat.label; hd.x = 0; hd.y = y; hd.w = cw; hd.h = 14;
            out.add(hd);
            y += 18;
            for (int i = 0; i < ms.size(); i++) {
                Cell cell = new Cell();
                cell.m = ms.get(i);
                cell.x = (i % cols) * (cardW + GAP);
                cell.y = y + (i / cols) * (CARD_H + GAP);
                cell.w = cardW; cell.h = CARD_H;
                out.add(cell);
            }
            y += ((ms.size() + cols - 1) / cols) * (CARD_H + GAP) + 4;
        }
        contentH = y;
        return out;
    }

    private void renderMods(DrawContext c, int mx, int my) {
        String q = search.getText().trim().toLowerCase();
        if (!q.equals(lastSearch)) {
            lastSearch = q;
            scrollTarget = 0;
            pageT = 0.3f;
        }
        List<Cell> cells = layout(q);
        clampScroll();
        scrollCur = LoyAnim.approach(scrollCur, scrollTarget, 14f, dt);

        c.enableScissor(cx0 - 4, cy0, cx0 + cw + 4, cy0 + ch);
        int idx = 0;
        for (Cell cell : cells) {
            int x = cx0 + cell.x;
            float ap = stagger(idx);
            int y = cy0 + cell.y - Math.round(scrollCur) + Math.round((1f - ap) * 8f);
            idx++;
            if (y > cy0 + ch || y + cell.h < cy0) continue;
            la = ap;
            if (cell.header != null) {
                txtS(c, cell.header, x, y + 3, Theme.TEXT_DIM, 2);
                int tw = Theme.spacedWidth(textRenderer, cell.header, 2);
                fill(c, x + tw + 8, y + 7, x + cell.w, y + 8, Theme.LINE);
            } else {
                drawCard(c, cell, x, y, mx, my);
            }
            la = 1f;
        }
        c.disableScissor();

        if (contentH > ch) {
            int trackX = px + W - 8;
            fill(c, trackX, cy0, trackX + 2, cy0 + ch, Theme.LINE);
            int thumbH = Math.max(16, ch * ch / contentH);
            int thumbY = cy0 + Math.round((ch - thumbH) * (scrollCur / Math.max(1f, contentH - ch)));
            fill(c, trackX, thumbY, trackX + 2, thumbY + thumbH, Theme.accent());
        }
    }

    private void drawCard(DrawContext c, Cell cell, int x, int y, int mx, int my) {
        LoyModule m = cell.m;
        int w = cell.w, h = cell.h;
        boolean inClip = my >= cy0 && my < cy0 + ch;
        boolean hovered = inClip && inside(mx, my, x, y, w, h);
        float hh = hv("c" + m.id, hovered);
        float en = hv("e" + m.id, m.enabled);

        rr(c, x, y, w, h, Theme.lerp(Theme.CARD, Theme.CARD_HOVER, hh));
        int lw = Math.round(w * hh);
        fill(c, x + (w - lw) / 2, y, x + (w + lw) / 2, y + 1, Theme.accent());

        Theme.icon(c, m.icon, x + w / 2 - 8, y + 10 - Math.round(hh * 2f), 2, col(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, en)));
        int nw = Theme.width(textRenderer, m.name);
        txtD(c, m.name, x + w / 2 - nw / 2, y + 32, Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, en));

        int bh = 14;
        fill(c, x + 1, y + h - bh, x + w - 1, y + h, Theme.lerp(Theme.OFF, Theme.accent(), en));
        String bt = m.enabled ? "ВКЛЮЧЕНО" : "ВЫКЛЮЧЕНО";
        int bw = Theme.spacedWidth(textRenderer, bt, 1);
        txtS(c, bt, x + w / 2 - bw / 2, y + h - bh + 3, Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, en), 1);

        if (m.hasPage()) {
            boolean gh = hovered && inside(mx, my, x + w - 18, y, 18, 16);
            int dc = Theme.a(Theme.lerp(Theme.TEXT_DIM, Theme.accentLight(), gh ? 1f : 0f), 0.4f + 0.6f * Math.max(hh, gh ? 1f : 0f));
            for (int i = 0; i < 3; i++) fill(c, x + w - 14 + i * 4, y + 6, x + w - 12 + i * 4, y + 8, dc);
        }
    }

    // ---- строки настроек ----

    private void renderRows(DrawContext c, List<Setting> list, boolean accentRow, int mx, int my) {
        int n = list.size() + (accentRow ? 1 : 0);
        contentH = n * ROW;
        clampScroll();
        scrollCur = LoyAnim.approach(scrollCur, scrollTarget, 14f, dt);

        if (list.isEmpty() && !accentRow) {
            txt(c, "У этого модуля пока нет настроек.", cx0, cy0 + 4, Theme.TEXT_DIM);
            return;
        }

        String owner = page != null ? page.id : tab.name();
        c.enableScissor(cx0 - 4, cy0, cx0 + cw + 4, cy0 + ch);
        for (int i = 0; i < n; i++) {
            float ap = stagger(i);
            int y = rowY(i) + Math.round((1f - ap) * 8f);
            if (y > cy0 + ch || y + ROW < cy0) continue;
            la = ap;
            boolean hovered = my >= cy0 && my < cy0 + ch && inside(mx, my, cx0, y, cw, ROW - 4);
            float hh = hv("r" + owner + i, hovered);
            rr(c, cx0, y, cw, ROW - 4, Theme.lerp(Theme.CARD, Theme.CARD_HOVER, hh));

            if (i < list.size()) {
                Setting s = list.get(i);
                txtD(c, s.name, cx0 + 10, y + 6, Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, 0.5f + 0.5f * hh));
                if (s.kind == Setting.Kind.TOGGLE) {
                    s.anim = LoyAnim.approach(s.anim, s.on() ? 1f : 0f, 16f, dt);
                    int tx = cx0 + cw - 38, ty = y + 4;
                    rr(c, tx, ty, 26, 12, Theme.lerp(Theme.OFF, Theme.accent(), s.anim));
                    rr(c, tx + 2 + Math.round(s.anim * 14f), ty + 2, 8, 8, Theme.TEXT);
                } else {
                    int trx = trackX(), ty = y + (ROW - 4) / 2;
                    fill(c, trx, ty - 1, trx + TRACK_W, ty + 1, Theme.OFF);
                    int fw = Math.round(TRACK_W * s.fraction());
                    fill(c, trx, ty - 1, trx + fw, ty + 1, Theme.accent());
                    rr(c, trx + fw - 3, ty - 5, 6, 10, s == dragSlider ? Theme.accentLight() : Theme.TEXT);
                    String v = s.display();
                    txt(c, v, cx0 + cw - 8 - Theme.width(textRenderer, v), y + 6, Theme.TEXT_DIM);
                }
            } else {
                txtD(c, "Цвет акцента", cx0 + 10, y + 6, Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, 0.5f + 0.5f * hh));
                for (int k = 0; k < Theme.ACCENTS.length; k++) {
                    int sx = swatchX(k);
                    boolean sel = k == LoyConfig.accent;
                    float sh = hv("sw" + k, sel);
                    if (sh > 0.02f) rr(c, sx - 2, y + 2, 20, 14, Theme.a(Theme.TEXT, sh));
                    rr(c, sx, y + 4, 8, 10, Theme.ACCENTS[k]);
                    rr(c, sx + 8, y + 4, 8, 10, Theme.ACCENTS2[k]);
                }
            }
            la = 1f;
        }
        c.disableScissor();
    }

    private int swatchX(int k) {
        int count = Theme.ACCENTS.length;
        return cx0 + cw - 10 - (count * 22 - 4) + k * 22 + 2;
    }

    // ---- конфиги ----

    private void renderConfigs(DrawContext c, int mx, int my) {
        contentH = 0;
        for (int i = 0; i < 3; i++) {
            float ap = stagger(i);
            int y = cy0 + i * SLOT_H + Math.round((1f - ap) * 8f);
            la = ap;
            boolean exists = LoyConfig.slotExists(i + 1);
            rr(c, cx0, y, cw, SLOT_H - 6, Theme.CARD);
            txtD(c, "Слот " + (i + 1), cx0 + 10, y + 7, Theme.TEXT);
            txt(c, exists ? "Сохранён" : "Пусто", cx0 + 10, y + 19, exists ? Theme.accentLight() : Theme.TEXT_DIM);
            button(c, cx0 + cw - 156, y + 9, 72, 16, "СОХРАНИТЬ", "sv" + i, true, mx, my);
            button(c, cx0 + cw - 78, y + 9, 72, 16, "ЗАГРУЗИТЬ", "ld" + i, exists, mx, my);
            la = 1f;
        }
        txt(c, "Автосохранение: config/3loyclient.properties", cx0, cy0 + 3 * SLOT_H + 4, Theme.TEXT_DIM);
    }

    private void button(DrawContext c, int x, int y, int w, int h, String label, String key, boolean enabled, int mx, int my) {
        float hh = hv(key, enabled && inside(mx, my, x, y, w, h));
        int base = enabled ? Theme.accentDim() : Theme.OFF;
        rr(c, x, y, w, h, Theme.lerp(base, Theme.accent(), enabled ? hh : 0f));
        int tw = Theme.spacedWidth(textRenderer, label, 0);
        txtS(c, label, x + w / 2 - tw / 2, y + 4, enabled ? Theme.TEXT : Theme.TEXT_DIM, 0);
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int btn = click.button();
        int tabTop = py + 48;
        Tab[] tabs = Tab.values();

        if (btn == 0) {
            for (int i = 0; i < tabs.length; i++) {
                if (inside(mx, my, px + 8, tabTop + i * TAB_STEP, SIDE - 16, TAB_H)) {
                    switchTab(tabs[i]);
                    return true;
                }
            }
            if (inside(mx, my, px + 8, tabTop + tabs.length * TAB_STEP + 8, SIDE - 16, 20)) {
                if (client.player == null) {
                    toast = "Правка HUD доступна только в мире";
                    toastT = 2.2f;
                } else {
                    client.setScreen(new EditHudScreen());
                }
                return true;
            }
        }

        boolean inContent = my >= cy0 && my < cy0 + ch && mx >= cx0 - 4 && mx < cx0 + cw + 4;

        if (page != null) {
            if (btn == 0 && inside(mx, my, cx0 - 2, py + 9, 130, 22)) {
                page = null;
                scrollTarget = 0;
                scrollCur = 0;
                pageT = 0;
                return true;
            }
            if (btn == 0 && inside(mx, my, px + W - 14 - 26 - 4, py + 9, 34, 22)) {
                page.toggle();
                return true;
            }
            if (btn == 0 && inContent && clickRows(page.settings, false, mx, my)) return true;
            return super.mouseClicked(click, doubled);
        }

        if (tab == Tab.MODS && inContent) {
            String q = search.getText().trim().toLowerCase();
            for (Cell cell : layout(q)) {
                if (cell.m == null) continue;
                int x = cx0 + cell.x, y = cy0 + cell.y - Math.round(scrollCur);
                if (!inside(mx, my, x, y, cell.w, cell.h)) continue;
                LoyModule m = cell.m;
                boolean gear = m.hasPage() && inside(mx, my, x + cell.w - 18, y, 18, 16);
                if (btn == 1 && m.hasPage()) {
                    openPage(m);
                } else if (btn == 0) {
                    if (gear) {
                        openPage(m);
                    } else {
                        m.toggle();
                    }
                }
                return true;
            }
        }

        if (tab == Tab.SETTINGS && btn == 0 && inContent && clickRows(LoyConfig.globalUi(), true, mx, my)) return true;

        if (tab == Tab.CONFIGS && btn == 0 && inContent) {
            for (int i = 0; i < 3; i++) {
                int y = cy0 + i * SLOT_H;
                if (inside(mx, my, cx0 + cw - 156, y + 9, 72, 16)) {
                    toast = LoyConfig.saveSlot(i + 1) ? "Сохранено в слот " + (i + 1) : "Не удалось сохранить";
                    toastT = 2.2f;
                    return true;
                }
                if (inside(mx, my, cx0 + cw - 78, y + 9, 72, 16)) {
                    if (LoyConfig.slotExists(i + 1)) {
                        toast = LoyConfig.loadSlot(i + 1) ? "Загружен слот " + (i + 1) : "Не удалось загрузить";
                    } else {
                        toast = "Слот " + (i + 1) + " пуст";
                    }
                    toastT = 2.2f;
                    return true;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    private boolean clickRows(List<Setting> list, boolean accentRow, double mx, double my) {
        int n = list.size() + (accentRow ? 1 : 0);
        for (int i = 0; i < n; i++) {
            int y = rowY(i);
            if (!inside(mx, my, cx0, y, cw, ROW - 4)) continue;
            if (i < list.size()) {
                Setting s = list.get(i);
                if (s.kind == Setting.Kind.TOGGLE) {
                    s.flip();
                    LoyConfig.save();
                } else if (mx >= trackX() - 8 && mx <= trackX() + TRACK_W + 8) {
                    dragSlider = s;
                    s.setFromFraction((float) (mx - trackX()) / TRACK_W);
                }
            } else {
                for (int k = 0; k < Theme.ACCENTS.length; k++) {
                    if (inside(mx, my, swatchX(k) - 2, y + 2, 20, 14)) {
                        LoyConfig.accent = k;
                        LoyConfig.save();
                    }
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (tab != Tab.CONFIGS || page != null) {
            scrollTarget -= (int) (v * 30);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }
}
