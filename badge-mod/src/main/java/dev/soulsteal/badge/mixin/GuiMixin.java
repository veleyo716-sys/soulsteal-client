package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulConfig;
import dev.soulsteal.badge.VeleyoScreen;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Das J-Menü vom Veleyos Customizer durch die Blüte ersetzen. */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void soulsteal$veleyoFlower(Screen screen, CallbackInfo ci) {
		if (screen == null || VeleyoScreen.bypass || !SoulConfig.get().veleyoFlower) return;
		if (!VeleyoScreen.MAIN_MENU.equals(screen.getClass().getName())) return;
		ci.cancel();
		((Gui) (Object) this).setScreen(new VeleyoScreen());
	}
}
