package com.loy.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Свой список серверов: карточки с MOTD, онлайном и пингом вместо ванильного списка. */
public class LoyServersScreen extends Screen {
    private static final class Btn {
        int x, y, w, h;
        Runnable action;
    }

    private static final int EH = 40, EGAP = 4;

    private final Screen parent;
    private final LoyAnim.Clock clock = new LoyAnim.Clock();
    private final Map<String, Float> hov = new HashMap<>();
    private final Map<String, ServerPing.Status> status = new HashMap<>();
    private final List<Btn> btns = new ArrayList<>();

    private ServerList list;
    private TextFieldWidget nameField, addrField;
    private float t, dt, scrollCur, toastT, ga = 1f;
    private int scrollTarget, contentH, sel = -1;
    private boolean dialog;
    private String toast = "";
    private int px, py, W, H, lx, ly, lw, lh;

    public LoyServersScreen(Screen parent) {
        super(Text.literal("Серверы"));
        this.parent = parent;
    }

    // ------------------------------------------------------------ init

    @Override
    protected void init() {
        W = Math.min(440, width - 30);
        H = Math.min(256, height - 24);
        px = (width - W) / 2;
        py = (height - H) / 2;
        lx = px + 16;
        ly = py + 46;
        lw = W - 32;
        lh = H - 46 - 48;
        if (list == null) {
            list = new ServerList(client);
            list.loadFile();
            refresh();
        }
        int dx = width / 2 - 130, dy = height / 2 - 65;
        nameField = new TextFieldWidget(textRenderer, dx + 22, dy + 43, 216, 12, Text.literal("Название"));
        nameField.setDrawsBackground(false);
        nameField.setMaxLength(40);
        nameField.setPlaceholder(Text.literal("Название сервера"));
        addrField = new TextFieldWidget(textRenderer, dx + 22, dy + 69, 216, 12, Text.literal("Адрес"));
        addrField.setDrawsBackground(false);
        addrField.setMaxLength(100);
        addrField.setPlaceholder(Text.literal("Адрес: ip или домен"));
        addDrawableChild(nameField);
        addDrawableChild(addrField);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* фон рисуем сами */ }

    @Override
    public boolean shouldPause() { return false; }

    // без @Override: если метода нет в этой версии, ничего не ломается
    public void close() {
        if (dialog) {
            dialog = false;
            return;
        }
        if (client != null) client.setScreen(parent);
    }

    private void refresh() {
        status.clear();
        for (int i = 0; i < list.size(); i++) {
            String addr = list.get(i).address;
            status.put(addr, ServerPing.start(addr));
        }
    }

    private void toast(String s) {
        toast = s;
        toastT = 2.4f;
    }

    // ------------------------------------------------------------ helpers

    private int col(int c) { return Theme.a(c, ga); }

    private void fill(DrawContext c, int x1, int y1, int x2, int y2, int color) { c.fill(x1, y1, x2, y2, col(color)); }

    private void rr(DrawContext c, int x, int y, int w, int h, int color) { Theme.rrect(c, x, y, w, h, col(color)); }

    private void txt(DrawContext c, String s, int x, int y, int color, boolean shadow) {
        Theme.text(c, textRenderer, s, x, y, col(color), shadow);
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

    private String fit(String s, int maxW) {
        if (Theme.width(textRenderer, s) <= maxW) return s;
        while (s.length() > 1 && Theme.width(textRenderer, s + "..") > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    private void clampScroll() {
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, contentH - lh)));
    }

    private int btnWidth(String label) { return Theme.spacedWidth(textRenderer, label, 0) + 20; }

    private void button(DrawContext c, int x, int y, int w, int h, String label, boolean accent, boolean active,
                        int mx, int my, Runnable action) {
        float hh = hv("b" + label + x, active && inside(mx, my, x, y, w, h));
        int base = accent ? Theme.accentDim() : Theme.CARD;
        int over = accent ? Theme.accent() : Theme.CARD_HOVER;
        rr(c, x, y, w, h, Theme.lerp(base, over, hh));
        int lwid = Math.round(w * hh);
        fill(c, x + (w - lwid) / 2, y + h - 1, x + (w + lwid) / 2, y + h, Theme.accentLight());
        int tw = Theme.spacedWidth(textRenderer, label, 0);
        txtS(c, label, x + w / 2 - tw / 2, y + h / 2 - 4, Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, accent ? 1f : hh), 0);
        if (active) {
            Btn b = new Btn();
            b.x = x; b.y = y; b.w = w; b.h = h; b.action = action;
            btns.add(b);
        }
    }

    // ------------------------------------------------------------ render

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        dt = clock.dt();
        Theme.prepare(c);
        t += dt;
        toastT = Math.max(0f, toastT - dt);
        btns.clear();

        Backdrop.render(c, width, height);
        ga = LoyConfig.menuAnim() ? LoyAnim.easeOut(t / 0.45f) : 1f;
        int oy = Math.round((1f - ga) * 14f);
        int y0 = py + oy;

        rr(c, px - 1, y0 - 1, W + 2, H + 2, Theme.a(Theme.accentDim(), 0.6f));
        rr(c, px, y0, W, H, Theme.a(Theme.PANEL, 0.94f));
        fill(c, px + 1, y0 + 1, px + W - 1, y0 + 2, Theme.a(Theme.accent(), 0.5f));

        txtS(c, "СЕТЕВАЯ ИГРА", px + 16, y0 + 13, Theme.TEXT, 2);
        txt(c, "Серверов: " + (list == null ? 0 : list.size()) + "   двойной клик — подключиться",
                px + 16, y0 + 27, Theme.TEXT_DIM, false);

        int bw = btnWidth("НАЗАД");
        button(c, px + W - 16 - bw, y0 + 11, bw, 18, "НАЗАД", false, !dialog, mx, my, this::close);

        renderList(c, mx, my, oy);

        // нижние кнопки
        int by = y0 + H - 36;
        int x = px + 16;
        int w1 = btnWidth("ПОДКЛЮЧИТЬСЯ");
        button(c, x, by, w1, 20, "ПОДКЛЮЧИТЬСЯ", true, !dialog, mx, my, this::join);
        x += w1 + 6;
        int w2 = btnWidth("ДОБАВИТЬ");
        button(c, x, by, w2, 20, "ДОБАВИТЬ", false, !dialog, mx, my, () -> {
            dialog = true;
            nameField.setText("");
            addrField.setText("");
        });
        x += w2 + 6;
        int w3 = btnWidth("УДАЛИТЬ");
        button(c, x, by, w3, 20, "УДАЛИТЬ", false, !dialog, mx, my, this::removeSelected);
        x += w3 + 6;
        int w4 = btnWidth("ОБНОВИТЬ");
        button(c, x, by, w4, 20, "ОБНОВИТЬ", false, !dialog, mx, my, () -> {
            refresh();
            toast("Статус серверов обновляется");
        });

        if (toastT > 0f) {
            float save = ga;
            ga = save * LoyAnim.clamp01(toastT * 2f);
            int tw = Theme.width(textRenderer, toast) + 20;
            int tx = px + W / 2 - tw / 2, ty = y0 + H - 60;
            rr(c, tx, ty, tw, 18, Theme.accentDim());
            txt(c, toast, tx + 10, ty + 5, Theme.TEXT, true);
            ga = save;
        }

        if (dialog) renderDialog(c, mx, my);
        nameField.visible = dialog;
        addrField.visible = dialog;

        super.render(c, mx, my, delta);
    }

    private void renderList(DrawContext c, int mx, int my, int oy) {
        int n = list == null ? 0 : list.size();
        contentH = n * (EH + EGAP);
        clampScroll();
        scrollCur = LoyAnim.approach(scrollCur, scrollTarget, 14f, dt);
        int top = ly + oy;

        c.enableScissor(lx, top, lx + lw, top + lh);
        if (n == 0) {
            String s = "Серверов пока нет. Нажми «ДОБАВИТЬ».";
            txt(c, s, lx + lw / 2 - Theme.width(textRenderer, s) / 2, top + lh / 2 - 4, Theme.TEXT_DIM, false);
        }
        for (int i = 0; i < n; i++) {
            float ap = LoyConfig.menuAnim() ? LoyAnim.easeOut((t - 0.1f - i * 0.05f) / 0.3f) : 1f;
            int ey = top + i * (EH + EGAP) - Math.round(scrollCur) + Math.round((1f - ap) * 8f);
            if (ey > top + lh || ey + EH < top) continue;
            float save = ga;
            ga = save * ap;
            drawEntry(c, i, ey, mx, my, top);
            ga = save;
        }
        c.disableScissor();

        if (contentH > lh) {
            int tx = lx + lw - 2;
            fill(c, tx, top, tx + 2, top + lh, Theme.LINE);
            int th = Math.max(16, lh * lh / contentH);
            int ty = top + Math.round((lh - th) * (scrollCur / Math.max(1f, contentH - lh)));
            fill(c, tx, ty, tx + 2, ty + th, Theme.accent());
        }
    }

    private void drawEntry(DrawContext c, int i, int ey, int mx, int my, int top) {
        ServerInfo si = list.get(i);
        ServerPing.Status st = status.get(si.address);
        int ew = lw - 8;
        boolean hover = !dialog && my >= top && my < top + lh && inside(mx, my, lx, ey, ew, EH);
        float hh = hv("s" + i, hover);
        float sl = hv("sel" + i, i == sel);

        rr(c, lx, ey, ew, EH, Theme.lerp(Theme.CARD, Theme.CARD_HOVER, Math.max(hh, sl * 0.8f)));
        rr(c, lx, ey + 4, 3, EH - 8, Theme.a(Theme.accent(), 0.25f + 0.75f * sl));
        int lineW = Math.round(ew * hh);
        fill(c, lx + (ew - lineW) / 2, ey, lx + (ew + lineW) / 2, ey + 1, Theme.accentLight());

        boolean online = st != null && st.state == 1;
        rr(c, lx + 10, ey + 6, 28, 28, online ? Theme.accent() : Theme.OFF);
        String nm = si.name == null || si.name.isEmpty() ? "?" : si.name;
        String letter = nm.substring(0, 1).toUpperCase();
        txt(c, letter, lx + 24 - Theme.width(textRenderer, letter) / 2, ey + 16, Theme.TEXT, true);

        int rightEdge = lx + ew - 10;
        int barsX = rightEdge - 15;
        int textRight = barsX - 8;
        int infoW = 70;

        txt(c, fit(nm, ew - 46 - infoW - 20), lx + 46, ey + 7, Theme.TEXT, true);
        String sub = (online && !st.motd.isEmpty()) ? st.motd : si.address;
        txt(c, fit(sub, ew - 46 - infoW - 20), lx + 46, ey + 22, Theme.TEXT_DIM, false);

        if (st == null || st.state == 0) {
            String dots = ".".repeat(1 + (int) (t * 3f) % 3);
            String s = "ПИНГ" + dots;
            txt(c, s, rightEdge - Theme.width(textRenderer, s), ey + 15, Theme.TEXT_DIM, false);
        } else if (st.state == 2) {
            String s = "ОФФЛАЙН";
            txt(c, s, rightEdge - Theme.width(textRenderer, s), ey + 15, Theme.accentDim(), true);
        } else {
            String pl = st.online + "/" + st.max;
            txt(c, pl, textRight - Theme.width(textRenderer, pl), ey + 8, Theme.TEXT, true);
            String ms = st.ping < 0 ? "-" : st.ping + " мс";
            txt(c, ms, textRight - Theme.width(textRenderer, ms), ey + 22, Theme.TEXT_DIM, false);
            int lit = st.ping < 0 ? 0 : st.ping < 80 ? 4 : st.ping < 150 ? 3 : st.ping < 250 ? 2 : 1;
            for (int b = 0; b < 4; b++) {
                int bh = 3 + b * 2;
                int bx = barsX + b * 4;
                fill(c, bx, ey + 24 - bh, bx + 3, ey + 24, b < lit ? Theme.accentLight() : Theme.OFF);
            }
        }
    }

    private void renderDialog(DrawContext c, int mx, int my) {
        fill(c, 0, 0, width, height, Theme.a(0xFF000000, 0.6f));
        int dx = width / 2 - 130, dy = height / 2 - 65;
        rr(c, dx - 1, dy - 1, 262, 132, Theme.a(Theme.accentDim(), 0.7f));
        rr(c, dx, dy, 260, 130, Theme.PANEL);
        txtS(c, "НОВЫЙ СЕРВЕР", dx + 16, dy + 14, Theme.TEXT, 2);
        rr(c, dx + 16, dy + 38, 228, 18, Theme.CARD);
        rr(c, dx + 16, dy + 64, 228, 18, Theme.CARD);
        button(c, dx + 16, dy + 98, 110, 20, "СОХРАНИТЬ", true, true, mx, my, this::saveServer);
        button(c, dx + 134, dy + 98, 110, 20, "ОТМЕНА", false, true, mx, my, () -> dialog = false);
    }

    // ------------------------------------------------------------ действия

    private void saveServer() {
        String name = nameField.getText().trim();
        String addr = addrField.getText().trim();
        if (addr.isEmpty()) {
            toast("Введи адрес сервера");
            return;
        }
        if (name.isEmpty()) name = addr;
        ServerInfo si = new ServerInfo(name, addr, ServerInfo.ServerType.OTHER);
        list.add(si, false);
        list.saveFile();
        status.put(si.address, ServerPing.start(si.address));
        sel = list.size() - 1;
        scrollTarget = Integer.MAX_VALUE / 2;
        dialog = false;
        toast("Сервер добавлен");
    }

    private void removeSelected() {
        if (sel < 0 || sel >= list.size()) {
            toast("Выбери сервер, чтобы удалить");
            return;
        }
        ServerInfo si = list.get(sel);
        list.remove(si);
        list.saveFile();
        status.remove(si.address);
        sel = -1;
        toast("Сервер удалён");
    }

    /** Подключение через ConnectScreen. Метод ищется по типам параметров, поэтому не зависит от версии. */
    private void join() {
        if (sel < 0 || sel >= list.size()) {
            toast("Выбери сервер в списке");
            return;
        }
        ServerInfo si = list.get(sel);
        try {
            Method best = null;
            for (Method m : ConnectScreen.class.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!Modifier.isStatic(m.getModifiers()) || p.length < 4) continue;
                if (p[0] != Screen.class || p[1] != MinecraftClient.class) continue;
                if (p[2] != ServerAddress.class || p[3] != ServerInfo.class) continue;
                if (best == null || p.length > best.getParameterTypes().length) best = m;
            }
            if (best == null) {
                toast("Не удалось подключиться");
                return;
            }
            Class<?>[] p = best.getParameterTypes();
            Object[] args = new Object[p.length];
            args[0] = this;
            args[1] = client;
            args[2] = ServerAddress.parse(si.address);
            args[3] = si;
            for (int i = 4; i < p.length; i++) args[i] = p[i] == boolean.class ? Boolean.FALSE : null;
            best.setAccessible(true);
            best.invoke(null, args);
        } catch (Throwable e) {
            toast("Не удалось подключиться");
        }
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            for (int i = btns.size() - 1; i >= 0; i--) {
                Btn b = btns.get(i);
                if (inside(mx, my, b.x, b.y, b.w, b.h)) {
                    b.action.run();
                    return true;
                }
            }
            if (!dialog && list != null && inside(mx, my, lx, ly, lw - 8, lh)) {
                int rel = (int) my - ly + Math.round(scrollCur);
                int i = rel / (EH + EGAP);
                if (rel >= 0 && i < list.size() && rel % (EH + EGAP) < EH) {
                    sel = i;
                    if (doubled) join();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (!dialog) {
            scrollTarget -= (int) (v * 30);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }
}
