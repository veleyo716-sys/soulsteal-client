package dev.soulsteal.badge.mixin;

import dev.soulsteal.badge.SoulScreen;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rechts-Shift öffnet das SoulSteal-Menü. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	private static final int GLFW_PRESS = 1, KEY_RIGHT_SHIFT = 344;

	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void soulsteal$openMenu(long window, int action, KeyEvent event, CallbackInfo ci) {
		if (action != GLFW_PRESS || event.key() != KEY_RIGHT_SHIFT) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) return;
		mc.gui.setScreen(new SoulScreen());
		ci.cancel();
	}
}
