package dev.soulsteal.badge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.soulsteal.badge.SoulConfig;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kein Kamera-Wackeln bei Schaden. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void soulsteal$noHurtCam(CameraRenderState camera, PoseStack pose, CallbackInfo ci) {
		if (SoulConfig.get().noHurtCam) ci.cancel();
	}
}
