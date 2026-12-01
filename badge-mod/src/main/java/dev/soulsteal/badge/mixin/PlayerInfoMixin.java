package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulCapes;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SoulSteal-Cape statt (oder zusätzlich zum) Minecraft-Cape – für alle SoulSteal-Spieler sichtbar. */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void soulsteal$cape(CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerSkin s = cir.getReturnValue();
		if (s == null) return;
		ClientAsset.Texture cape = SoulCapes.get(((PlayerInfo) (Object) this).getProfile().id());
		if (cape == null) return;
		cir.setReturnValue(new PlayerSkin(s.body(), cape, cape, s.model(), s.secure()));
	}
}
