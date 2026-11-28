package dev.soulsteal.badge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** HUD-Anzeigen im Spiel. */
public final class SoulHud {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	private SoulHud() {
	}

	/** Eine Anzeige: dunkle, abgerundete Kapsel mit farbigem Namen. */
	public static int pill(GuiGraphicsExtractor g, Font font, int x, int y, String label, String value, SoulConfig c) {
		int w = font.width(label) + font.width(value) + 16;
		Gfx.round(g, x, y, x + w, y + 14, 5, 0xB01A0F2C, 0xB00D0717);
		Gfx.border(g, x, y, x + w, y + 14, 5, Gfx.alpha(c.accentColor(), 0.45f));
		Gfx.round(g, x + 3, y + 4, x + 5, y + 10, 1, c.accentColor(), c.accentColor2());
		g.text(font, label, x + 8, y + 3, c.accentColor(), true);
		g.text(font, value, x + 12 + font.width(label), y + 3, 0xFFFFFFFF, true);
		return w;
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
		List<String[]> lines = new ArrayList<>();
		if (c.fps) lines.add(new String[]{"FPS", String.valueOf(mc.getFps())});
		if (c.coords) {
			BlockPos p = mc.player.blockPosition();
			lines.add(new String[]{"XYZ", p.getX() + " " + p.getY() + " " + p.getZ()});
		}
		if (c.direction) lines.add(new String[]{"Blick", direction(mc.player.getDirection().getName())});
		if (c.speed) lines.add(new String[]{"Tempo", String.format("%.1f m/s", SoulTick.speed())});
		if (c.clock) lines.add(new String[]{"Zeit", LocalTime.now().format(TIME)});
		if (c.ping) {
			int ms = -1;
			try {
				PlayerInfo info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
				if (info != null) ms = info.getLatency();
			} catch (Throwable ignored) {
			}
			lines.add(new String[]{"Ping", ms < 0 ? "–" : ms + " ms"});
		}
		if (c.memory) {
			Runtime rt = Runtime.getRuntime();
			long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
			lines.add(new String[]{"RAM", used + " / " + max + " MB"});
		}
		if (SoulTick.zooming()) lines.add(new String[]{"Zoom", "aktiv"});

		int screenW = g.guiWidth();
		int y = 5;
		for (String[] l : lines) {
			int w = font.width(l[0]) + font.width(l[1]) + 16;
			int x = c.hudSide == 1 ? screenW - w - 5 : 5;
			pill(g, font, x, y, l[0], l[1], c);
			y += 17;
		}
		if (c.armor) y = armor(g, mc, font, c, y + 2, screenW);
		if (c.keystrokes) keystrokes(g, mc, font, c, y + 4, screenW);
	}

	private static int armor(GuiGraphicsExtractor g, Minecraft mc, Font font, SoulConfig c, int y, int screenW) {
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (EquipmentSlot slot : slots) {
			ItemStack st = mc.player.getItemBySlot(slot);
			if (st == null || st.isEmpty()) continue;
			String dur = st.isDamageableItem() ? String.valueOf(st.getMaxDamage() - st.getDamageValue()) : "";
			int w = 22 + font.width(dur);
			int x = c.hudSide == 1 ? screenW - w - 5 : 5;
			Gfx.round(g, x, y, x + w, y + 18, 5, 0xB01A0F2C, 0xB00D0717);
			Gfx.border(g, x, y, x + w, y + 18, 5, Gfx.alpha(c.accentColor(), 0.35f));
			g.item(st, x + 1, y + 1);
			if (!dur.isEmpty()) {
				float pct = (st.getMaxDamage() - st.getDamageValue()) / (float) Math.max(1, st.getMaxDamage());
				int col = pct > 0.5f ? 0xFF7CF29A : pct > 0.2f ? 0xFFFFD166 : 0xFFFF4B6E;
				g.text(font, dur, x + 19, y + 5, col, true);
			}
			y += 20;
		}
		return y;
	}

	private static void keystrokes(GuiGraphicsExtractor g, Minecraft mc, Font font, SoulConfig c, int top, int screenW) {
		int s = 18, gap = 2, total = s * 3 + gap * 2;
		int left = c.hudSide == 1 ? screenW - total - 5 : 5;
		key(g, font, "W", mc.options.keyUp.isDown(), left + s + gap, top, s, s, c);
		key(g, font, "A", mc.options.keyLeft.isDown(), left, top + s + gap, s, s, c);
		key(g, font, "S", mc.options.keyDown.isDown(), left + s + gap, top + s + gap, s, s, c);
		key(g, font, "D", mc.options.keyRight.isDown(), left + 2 * (s + gap), top + s + gap, s, s, c);
		int half = (total - gap) / 2;
		key(g, font, "LMB", mc.options.keyAttack.isDown(), left, top + 2 * (s + gap), half, s, c);
		key(g, font, "RMB", mc.options.keyUse.isDown(), left + half + gap, top + 2 * (s + gap), half, s, c);
		key(g, font, "", mc.options.keyJump.isDown(), left, top + 3 * (s + gap), total, 9, c);
	}

	private static void key(GuiGraphicsExtractor g, Font font, String label, boolean down, int x, int y, int w, int h, SoulConfig c) {
		if (down) Gfx.round(g, x, y, x + w, y + h, 4, c.accentColor(), c.accentColor2());
		else Gfx.round(g, x, y, x + w, y + h, 4, 0xB01A0F2C, 0xB00D0717);
		Gfx.border(g, x, y, x + w, y + h, 4, Gfx.alpha(c.accentColor(), down ? 0.9f : 0.3f));
		int col = down ? 0xFF100818 : 0xFFFFFFFF;
		if (!label.isEmpty()) g.centeredText(font, label, x + w / 2, y + (h - 8) / 2 + 1, col);
		else g.fill(x + w / 2 - 10, y + 4, x + w / 2 + 10, y + 5, col);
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
