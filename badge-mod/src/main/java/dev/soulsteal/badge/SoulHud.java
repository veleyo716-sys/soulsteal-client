package dev.soulsteal.badge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Kleine HUD-Anzeigen (FPS, Koordinaten, Richtung, Uhrzeit, Ping, Tasten). */
public final class SoulHud {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	private SoulHud() {
	}

	public static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.gui.screen() instanceof SoulScreen) return;
		try {
			if (mc.getDebugOverlay().showDebugScreen()) return;
		} catch (Throwable ignored) {
		}
		SoulConfig c = SoulConfig.get();
		Font font = mc.font;
		List<String> lines = new ArrayList<>();
		if (c.fps) lines.add("FPS  " + mc.getFps());
		if (c.coords) {
			BlockPos p = mc.player.blockPosition();
			lines.add("XYZ  " + p.getX() + " " + p.getY() + " " + p.getZ());
		}
		if (c.direction) lines.add("Blick  " + direction(mc.player.getDirection().getName()));
		if (c.clock) lines.add("Zeit  " + LocalTime.now().format(TIME));
		if (c.ping) {
			int ms = -1;
			try {
				PlayerInfo info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
				if (info != null) ms = info.getLatency();
			} catch (Throwable ignored) {
			}
			lines.add("Ping  " + (ms < 0 ? "–" : ms + " ms"));
		}

		int accent = c.accentColor();
		int screenW = g.guiWidth();
		int y = 4;
		for (String line : lines) {
			int w = font.width(line) + 10;
			int x = c.hudSide == 1 ? screenW - w - 4 : 4;
			g.fill(x, y, x + w, y + 13, 0x90100818);
			g.fill(c.hudSide == 1 ? x + w - 2 : x, y, c.hudSide == 1 ? x + w : x + 2, y + 13, accent);
			int split = line.indexOf("  ");
			String label = split > 0 ? line.substring(0, split) : line;
			String value = split > 0 ? line.substring(split) : "";
			g.text(font, label, x + 5, y + 3, accent, true);
			g.text(font, value, x + 5 + font.width(label), y + 3, 0xFFFFFFFF, true);
			y += 15;
		}
		if (c.keystrokes) keystrokes(g, mc, font, c, y + 2, screenW);
	}

	private static void keystrokes(GuiGraphicsExtractor g, Minecraft mc, Font font, SoulConfig c, int top, int screenW) {
		int s = 18, gap = 2;
		int total = s * 3 + gap * 2;
		int left = c.hudSide == 1 ? screenW - total - 4 : 4;
		key(g, font, "W", mc.options.keyUp.isDown(), left + s + gap, top, s, s, c);
		key(g, font, "A", mc.options.keyLeft.isDown(), left, top + s + gap, s, s, c);
		key(g, font, "S", mc.options.keyDown.isDown(), left + s + gap, top + s + gap, s, s, c);
		key(g, font, "D", mc.options.keyRight.isDown(), left + 2 * (s + gap), top + s + gap, s, s, c);
		int half = (total - gap) / 2;
		key(g, font, "LMB", mc.options.keyAttack.isDown(), left, top + 2 * (s + gap), half, s, c);
		key(g, font, "RMB", mc.options.keyUse.isDown(), left + half + gap, top + 2 * (s + gap), half, s, c);
		key(g, font, "", mc.options.keyJump.isDown(), left, top + 3 * (s + gap), total, 8, c);
	}

	private static void key(GuiGraphicsExtractor g, Font font, String label, boolean down, int x, int y, int w, int h, SoulConfig c) {
		g.fill(x, y, x + w, y + h, down ? (c.accentColor() & 0x00FFFFFF) | 0xC0000000 : 0x90100818);
		if (!label.isEmpty()) g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, down ? 0xFF100818 : 0xFFFFFFFF);
		else g.fill(x + w / 2 - 10, y + 3, x + w / 2 + 10, y + 4, down ? 0xFF100818 : 0xFFFFFFFF);
	}

	private static String direction(String d) {
		return switch (d) {
			case "north" -> "Norden";
			case "south" -> "Süden";
			case "east" -> "Osten";
			case "west" -> "Westen";
			default -> d;
		};
	}
}
