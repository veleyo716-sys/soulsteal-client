package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulTick;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom mit C. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void soulsteal$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
		float f = SoulTick.zoomFactor();
		if (f < 0.999f) cir.setReturnValue(cir.getReturnValue() * f);
	}
}
