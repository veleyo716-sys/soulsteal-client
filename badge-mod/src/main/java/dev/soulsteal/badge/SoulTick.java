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

	private static int warmedScale = -1;

	/** Schrift für Menü und HUD schon vorbereiten, damit das Öffnen nicht ruckelt. */
	private static void prewarm(Minecraft mc) {
		int s = mc.getWindow().getGuiScale();
		if (s == warmedScale) return;
		warmedScale = s;
		float[] reg = {4.6f, 5.2f, 5.4f, 5.5f, 5.6f, 6f, 6.2f, 6.4f, 6.5f, 7f};
		float[] bold = {4.6f, 5f, 5.2f, 6f, 6.2f, 6.4f, 6.5f, 7f, 7.5f, 8f, 10f};
		float[] title = {9f, 13f, 14f, 15f, 30f};
		for (float f : reg) dev.soulsteal.badge.ui.GlyphAtlas.get(Math.round(f * s), 0);
		for (float f : bold) dev.soulsteal.badge.ui.GlyphAtlas.get(Math.round(f * s), 1);
		for (float f : title) dev.soulsteal.badge.ui.GlyphAtlas.get(Math.round(f * s), 2);
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			hasLast = false;
			return;
		}
		try {
			prewarm(mc);
		} catch (Throwable ignored) {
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
