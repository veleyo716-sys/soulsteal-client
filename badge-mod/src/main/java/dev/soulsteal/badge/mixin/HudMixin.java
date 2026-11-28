package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SoulSteal-HUD (FPS, Koordinaten, …). */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
	private void soulsteal$hud(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		try {
			SoulHud.render(graphics);
		} catch (Throwable ignored) {
		}
	}
}
