package com.loy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class LoyClient implements ClientModInitializer {
    public static final String ID = "loyclient";

    // В 1.21.9+ категория клавиш — объект KeyBinding.Category
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of(ID, "main"));

    private static KeyBinding openMenu;

    @Override
    public void onInitializeClient() {
        LoyConfig.load();

        // Меню открывается правым Shift (можно поменять в настройках управления)
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.loyclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                client.setScreen(new LoyScreen());
            }
            LoyHud.tick(client);
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of(ID, "hud"),
                (context, tickCounter) -> LoyHud.render(context));
    }
}
