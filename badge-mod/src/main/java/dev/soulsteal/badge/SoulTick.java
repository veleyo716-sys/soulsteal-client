package dev.soulsteal.badge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** Läuft jeden Spiel-Tick: Auto-Sprint, Tempo-Messung, Zoom. */
public final class SoulTick {
	private static final int KEY_C = 67;
	private static double lastX, lastZ;
	private static boolean hasLast;
	private static float speed;
	private static float zoomAmount;
	private static long lastZoomUpdate = System.currentTimeMillis();

	private SoulTick() {
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			hasLast = false;
			return;
		}
		SoulConfig c = SoulConfig.get();
		double x = mc.player.getX(), z = mc.player.getZ();
		if (hasLast) {
			double d = Math.sqrt((x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ)) * 20.0;
			speed = speed * 0.6f + (float) d * 0.4f;
		}
		lastX = x;
		lastZ = z;
		hasLast = true;
		if (c.autoSprint && mc.gui.screen() == null && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
			mc.options.keySprint.setDown(true);
		}
	}

	public static float speed() {
		return speed;
	}

	public static boolean zooming() {
		Minecraft mc = Minecraft.getInstance();
		if (!SoulConfig.get().zoom || mc == null || mc.player == null || mc.gui.screen() != null) return false;
		try {
			return InputConstants.isKeyDown(mc.getWindow(), KEY_C);
		} catch (Throwable t) {
			return false;
		}
	}

	/** Weicher Zoom: 1 = normal, 0.25 = 4-fach. */
	public static float zoomFactor() {
		long now = System.currentTimeMillis();
		float dt = Math.min(0.1f, (now - lastZoomUpdate) / 1000f);
		lastZoomUpdate = now;
		zoomAmount += ((zooming() ? 1f : 0f) - zoomAmount) * Math.min(1f, dt * 12f);
		return 1f - 0.75f * zoomAmount;
	}
}
