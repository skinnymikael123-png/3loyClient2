package com.loy.client.mixin;

import com.loy.client.Badges;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Значок рядом с ником в списке игроков (Tab). */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void loy$badge(CallbackInfoReturnable<Text> cir) {
        cir.setReturnValue(Badges.decorate(cir.getReturnValue()));
    }
}
