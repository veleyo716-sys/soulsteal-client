package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulConfig;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fullbright: alles so hell wie mit Nachtsicht. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void soulsteal$fullbright(LightmapRenderState state, float partialTick, CallbackInfo ci) {
		if (!SoulConfig.get().fullbright) return;
		state.nightVisionEffectIntensity = 1.0f;
		state.nightVisionColor = LightmapRenderStateExtractor.WHITE;
		state.brightness = Math.max(state.brightness, 1.0f);
		state.darknessEffectScale = 0.0f;
	}
}
