package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kein Wetter (nur bei dir, nur Optik). */
@Mixin(Level.class)
public abstract class LevelMixin {
	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
	private void soulsteal$rain(float partialTick, CallbackInfoReturnable<Float> cir) {
		if (SoulConfig.get().noWeather && (Object) this instanceof ClientLevel) cir.setReturnValue(0f);
	}

	@Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
	private void soulsteal$thunder(float partialTick, CallbackInfoReturnable<Float> cir) {
		if (SoulConfig.get().noWeather && (Object) this instanceof ClientLevel) cir.setReturnValue(0f);
	}
}
