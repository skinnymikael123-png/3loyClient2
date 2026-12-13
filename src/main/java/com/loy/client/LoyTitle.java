package com.loy.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Оформление главного меню и меню паузы: логотип, красное свечение, статистика и кнопка клиента. */
public final class LoyTitle {
    private LoyTitle() {}

    private static final DateTimeFormatter F24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter F24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter F12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter F12S = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH);

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            boolean title = screen instanceof TitleScreen;
            boolean pause = screen instanceof GameMenuScreen;
            if (!title && !pause) return;

            ButtonWidget open = ButtonWidget.builder(Text.literal("Меню 3loyClient"), b -> client.setScreen(new LoyScreen()))
                    .dimensions(w - 112, 6, 106, 20)
                    .build();
            Screens.getButtons(screen).add(open);

            if (title) {
                ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(ctx, s.width, s.height));
            }
        });
    }

    private static void render(DrawContext c, int w, int h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        int accent = Theme.accent();

        // красное свечение снизу
        int gh = Math.min(80, h / 3);
        for (int i = 0; i < gh; i++) {
            float t = i / (float) gh;
            c.fill(0, h - gh + i, w, h - gh + i + 1, Theme.a(accent, 0.30f * t * t));
        }

        // верхняя линия с бегущим бликом
        Theme.gradH(c, 0, 0, w, 1, accent, Theme.a(accent, 0f));
        int seg = 90;
        int sx = (int) (((System.currentTimeMillis() % 3600L) / 3600f) * (w + seg)) - seg;
        for (int i = 0; i < seg; i++) {
            int x = sx + i;
            if (x < 0 || x >= w) continue;
            float a = 1f - Math.abs(2f * i / seg - 1f);
            c.fill(x, 0, x + 1, 1, Theme.a(Theme.accentLight(), a));
        }

        // логотип
        Theme.rrect(c, 6, 6, 92, 38, Theme.a(Theme.BG, 0.72f));
        Theme.rrect(c, 6, 10, 2, 30, accent);
        Theme.spaced(c, tr, "3LOY", 14, 12, Theme.accentLight(), 2, true);
        Theme.spaced(c, tr, "CLIENT", 14, 24, Theme.TEXT, 3, true);
        c.fill(14, 35, 90, 36, Theme.a(accent, 0.6f));

        // статистика (только то, что работает без мира)
        int y = 50;
        if (LoyModule.get("fps").enabled) y = box(c, tr, y, "FPS", String.valueOf(mc.getCurrentFps()));
        if (LoyModule.get("memory").enabled) {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) / 1048576L;
            y = box(c, tr, y, "RAM", used + "/" + (r.maxMemory() / 1048576L) + " MB");
        }
        LoyModule clock = LoyModule.get("clock");
        if (clock.enabled) {
            boolean h24 = clock.s("h24").on(), sec = clock.s("seconds").on();
            DateTimeFormatter f = h24 ? (sec ? F24S : F24) : (sec ? F12S : F12);
            box(c, tr, y, "TIME", LocalTime.now().format(f));
        }

        // подпись внизу по центру
        String tag = "Визуальный клиент для Minecraft 1.21.11";
        int tw = tr.getWidth(tag);
        Theme.text(c, tr, tag, w / 2 - tw / 2, h - 26, Theme.a(Theme.TEXT, 0.75f), true);
    }

    private static int box(DrawContext c, TextRenderer tr, int y, String label, String value) {
        int w = tr.getWidth(label) + tr.getWidth(value) + 13;
        Theme.rrect(c, 6, y, w, 13, Theme.a(Theme.BG, 0.72f));
        Theme.rrect(c, 6, y + 2, 2, 9, Theme.accent());
        Theme.text(c, tr, label, 12, y + 3, Theme.accentLight(), true);
        Theme.text(c, tr, value, 15 + tr.getWidth(label), y + 3, Theme.TEXT, true);
        return y + 15;
    }
}
