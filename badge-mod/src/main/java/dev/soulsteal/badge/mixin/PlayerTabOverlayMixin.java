package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulBadge;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Laterne in der Tab-Liste. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void soulsteal$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		if (SoulBadge.isSoulUser(SoulBadge.profileId(info.getProfile()))) cir.setReturnValue(SoulBadge.decorate(cir.getReturnValue()));
	}
}
