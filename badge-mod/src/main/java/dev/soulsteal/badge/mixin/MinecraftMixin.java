package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulTick;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void soulsteal$tick(CallbackInfo ci) {
		try {
			SoulTick.tick((Minecraft) (Object) this);
		} catch (Throwable ignored) {
		}
	}
}
