package com.loy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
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

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of(ID, "main"));

    private static KeyBinding openMenu;
    private static KeyBinding zoomKey;
    private static KeyBinding freeLookKey;

    public static boolean zoomHeld() { return zoomKey != null && zoomKey.isPressed(); }

    public static boolean freeLookHeld() { return freeLookKey != null && freeLookKey.isPressed(); }

    @Override
    public void onInitializeClient() {
        LoyConfig.load();
        LoyTitle.register();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.loyclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.loyclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY));

        freeLookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.loyclient.freelook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                client.setScreen(new LoyScreen());
            }
            LoyHud.tick(client);
        });

        // Обычный HUD
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of(ID, "hud"),
                (context, tickCounter) -> LoyHud.render(context));

        // Свой прицел вместо ванильного. Ванильная текстура прицела скрыта ресурсом мода.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (context, tickCounter) -> {
            LoyHud.crosshair(context);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            LoyHud.restoreFov(client);
            LoyConfig.save();
        });
    }
}
