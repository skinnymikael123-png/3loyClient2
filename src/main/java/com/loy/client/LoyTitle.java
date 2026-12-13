package com.loy.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Подменяет ванильное главное меню на своё и добавляет кнопку клиента в меню паузы. */
public final class LoyTitle {
    private LoyTitle() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                client.setScreen(new LoyTitleScreen());
                return;
            }
            if (screen instanceof GameMenuScreen) {
                ButtonWidget open = ButtonWidget.builder(Text.literal("Меню 3loyClient"), b -> client.setScreen(new LoyScreen()))
                        .dimensions(w - 112, 6, 106, 20)
                        .build();
                Screens.getButtons(screen).add(open);
            }
        });
    }
}
