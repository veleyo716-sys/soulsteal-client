package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulBadge;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Laterne im Namen über dem Kopf. */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void soulsteal$badge(CallbackInfoReturnable<Component> cir) {
		Object self = this;
		if (!(self instanceof AbstractClientPlayer player)) return;
		if (SoulBadge.isSoulUser(player.getUUID())) cir.setReturnValue(SoulBadge.decorate(cir.getReturnValue()));
	}
}
