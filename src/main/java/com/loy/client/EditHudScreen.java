package com.loy.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Режим перетаскивания HUD-модулей. Мышь читается напрямую через GLFW. */
public class EditHudScreen extends Screen {
    private final LoyAnim.Clock clock = new LoyAnim.Clock();
    private final java.util.Map<String, Float> hov = new java.util.HashMap<>();
    private LoyModule drag;
    private int offX, offY;
    private boolean prevDown = true; // клик, которым открыли экран, ещё может быть зажат
    private float openT;
    private float dt;

    public EditHudScreen() { super(Text.literal("Edit HUD")); }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* без размытия */ }

    @Override
    public boolean shouldPause() { return false; }

    // без @Override: если в этой версии метода нет, ничего не сломается
    public void close() {
        LoyConfig.save();
        if (client != null) client.setScreen(new LoyScreen());
    }

    private float hv(String key, boolean on) {
        float v = hov.getOrDefault(key, 0f);
        v = LoyAnim.approach(v, on ? 1f : 0f, 16f, dt);
        hov.put(key, v);
        return v;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        dt = clock.dt();
        Theme.prepare(c);
        openT = Math.min(1f, openT + dt * 4f);
        float e = LoyAnim.easeOut(openT);
        c.fill(0, 0, width, height, Theme.a(0xFF000000, 0.45f * e));

        long handle = client.getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean edge = down && !prevDown;
        prevDown = down;

        // кнопка сброса
        String resetLabel = "СБРОСИТЬ ПОЗИЦИИ";
        int rw = Theme.width(textRenderer, resetLabel) + 20, rh = 18;
        int rx = width / 2 - rw / 2, ry = 10;
        boolean rHover = inside(mx, my, rx, ry, rw, rh);
        float rh2 = hv("reset", rHover);
        Theme.rrect(c, rx, ry, rw, rh, Theme.a(Theme.lerp(Theme.accentDim(), Theme.accent(), rh2), e));
        Theme.text(c, textRenderer, resetLabel, rx + 10, ry + 5, Theme.a(Theme.TEXT, e), false);

        LoyModule hover = null;
        for (LoyModule m : LoyModule.ALL) {
            if (m.hudType != 0 && m.enabled && m.w > 0 && inside(mx, my, m.x, m.y, m.w, m.h)) hover = m;
        }

        if (edge) {
            if (rHover) {
                for (LoyModule m : LoyModule.ALL) m.placed = false;
                LoyConfig.save();
            } else if (hover != null) {
                drag = hover;
                offX = mx - hover.x;
                offY = my - hover.y;
            }
        }
        if (!down && drag != null) {
            drag = null;
            LoyConfig.save();
        }
        if (drag != null) {
            drag.x = Math.max(0, Math.min(mx - offX, Math.max(0, width - drag.w)));
            drag.y = Math.max(0, Math.min(my - offY, Math.max(0, height - drag.h)));
        }

        for (LoyModule m : LoyModule.ALL) {
            if (m.hudType == 0 || !m.enabled || m.w <= 0) continue;
            float h = hv("m" + m.id, m == hover || m == drag);
            int col = Theme.a(Theme.lerp(Theme.accentDim(), Theme.accentLight(), h), e);
            int x = m.x - 1, y = m.y - 1, w = m.w + 2, hh = m.h + 2;
            c.fill(x, y, x + w, y + 1, col);
            c.fill(x, y + hh - 1, x + w, y + hh, col);
            c.fill(x, y, x + 1, y + hh, col);
            c.fill(x + w - 1, y, x + w, y + hh, col);
            if (h > 0.05f) c.fill(m.x, m.y, m.x + m.w, m.y + m.h, Theme.a(Theme.accent(), 0.18f * h * e));
            int ly = m.y >= 11 ? m.y - 11 : m.y + m.h + 3;
            Theme.text(c, textRenderer, m.name, m.x, ly, Theme.a(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, h), e), true);
        }

        String hint = "Перетаскивай модули мышкой   |   ESC — назад в меню";
        Theme.text(c, textRenderer, hint, width / 2 - Theme.width(textRenderer, hint) / 2, height - 16, Theme.a(Theme.TEXT_DIM, e), true);
    }
}
