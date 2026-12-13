package com.loy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class LoyClient implements ClientModInitializer {
    public static final String ID = "loyclient";

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of(ID, "main"));

    private static KeyBinding openMenu;
    private static KeyBinding zoomKey;

    public static boolean zoomHeld() { return zoomKey != null && zoomKey.isPressed(); }

    @Override
    public void onInitializeClient() {
        LoyConfig.load();
        LoyTitle.register();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.loyclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.loyclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY));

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

        // Свой прицел вместо ванильного (когда модуль включён)
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (context, tickCounter) -> {
            if (LoyModule.get("crosshair").enabled) {
                LoyHud.crosshair(context);
            } else {
                original.render(context, tickCounter);
            }
        });

        // Reach: запоминаем дистанцию последнего удара
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) LoyHud.onAttack();
            return ActionResult.PASS;
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            LoyHud.restoreFov(client);
            LoyConfig.save();
        });
    }
}
