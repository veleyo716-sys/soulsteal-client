package dev.soulsteal.badge;

import dev.soulsteal.badge.ui.Draw;
import dev.soulsteal.badge.ui.McCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** HUD-Anzeigen im Spiel (weiche Kapseln wie im Launcher). */
public final class SoulHud {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final float TS = 6.2f, H = 14;

	private SoulHud() {
	}

	public static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.gui.screen() instanceof SoulScreen) return;
		try {
			if (mc.getDebugOverlay().showDebugScreen()) return;
		} catch (Throwable ignored) {
		}
		SoulConfig k = SoulConfig.get();
		List<String[]> lines = new ArrayList<>();
		if (k.fps) lines.add(new String[]{"FPS", String.valueOf(mc.getFps())});
		if (k.coords) {
			BlockPos p = mc.player.blockPosition();
			lines.add(new String[]{"XYZ", p.getX() + "  " + p.getY() + "  " + p.getZ()});
		}
		if (k.direction) lines.add(new String[]{"Blick", direction(mc.player.getDirection().getName())});
		if (k.speed) lines.add(new String[]{"Tempo", String.format("%.1f m/s", SoulTick.speed())});
		if (k.clock) lines.add(new String[]{"Zeit", LocalTime.now().format(TIME)});
		if (k.ping) {
			int ms = -1;
			try {
				PlayerInfo info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
				if (info != null) ms = info.getLatency();
			} catch (Throwable ignored) {
			}
			lines.add(new String[]{"Ping", ms < 0 ? "–" : ms + " ms"});
		}
		if (k.memory) {
			Runtime rt = Runtime.getRuntime();
			lines.add(new String[]{"RAM", ((rt.totalMemory() - rt.freeMemory()) >> 20) + " / " + (rt.maxMemory() >> 20) + " MB"});
		}
		if (SoulTick.zooming()) lines.add(new String[]{"Zoom", "aktiv"});

		float screenW = g.guiWidth();
		List<Object[]> items = new ArrayList<>();
		McCanvas c = new McCanvas(g).begin();
		float y = 5;
		try {
			for (String[] l : lines) {
				float w = c.width(l[0], TS, 1) + c.width(l[1], TS, 0) + 22;
				float x = k.hudSide == 1 ? screenW - w - 5 : 5;
				pill(c, x, y, w, l[0], l[1], k);
				y += H + 4;
			}
			if (k.armor) {
				y += 2;
				for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
					ItemStack st = mc.player.getItemBySlot(slot);
					if (st == null || st.isEmpty()) continue;
					String dur = st.isDamageableItem() ? String.valueOf(st.getMaxDamage() - st.getDamageValue()) : "";
					float w = 24 + c.width(dur, TS, 1);
					float x = k.hudSide == 1 ? screenW - w - 5 : 5;
					Draw.rect(c, x, y, x + w, y + 18, 9, 0xC01A0F2C, 0xC00D0717);
					Draw.border(c, x, y, x + w, y + 18, 9, Draw.alpha(k.accentColor(), 0.35f));
					if (!dur.isEmpty()) {
						float pct = (st.getMaxDamage() - st.getDamageValue()) / (float) Math.max(1, st.getMaxDamage());
						int col = pct > 0.5f ? 0xFF7CF29A : pct > 0.2f ? 0xFFFFD166 : 0xFFFF4B6E;
						c.text(dur, x + 20, y + 5.6f, TS, 1, col);
					}
					items.add(new Object[]{st, (int) x + 1, (int) y + 1});
					y += 20;
				}
			}
			if (k.keystrokes) keystrokes(c, mc, k, y + 4, screenW);
		} finally {
			c.end();
		}
		for (Object[] it : items) g.item((ItemStack) it[0], (Integer) it[1], (Integer) it[2]);
	}

	private static void pill(McCanvas c, float x, float y, float w, String label, String value, SoulConfig k) {
		Draw.rect(c, x, y, x + w, y + H, H / 2, 0xC01A0F2C, 0xC00D0717);
		Draw.border(c, x, y, x + w, y + H, H / 2, Draw.alpha(k.accentColor(), 0.40f));
		Draw.rect(c, x + 4, y + 4, x + 6, y + H - 4, 1, k.grad1(), k.grad2());
		c.text(label, x + 10, y + 3.8f, TS, 1, k.accentColor());
		c.text(value, x + 14 + c.width(label, TS, 1), y + 3.8f, TS, 0, 0xFFFFFFFF);
	}

	private static void keystrokes(McCanvas c, Minecraft mc, SoulConfig k, float top, float screenW) {
		float s = 20, gap = 3, total = s * 3 + gap * 2;
		float left = k.hudSide == 1 ? screenW - total - 5 : 5;
		key(c, "W", mc.options.keyUp.isDown(), left + s + gap, top, s, s, k);
		key(c, "A", mc.options.keyLeft.isDown(), left, top + s + gap, s, s, k);
		key(c, "S", mc.options.keyDown.isDown(), left + s + gap, top + s + gap, s, s, k);
		key(c, "D", mc.options.keyRight.isDown(), left + 2 * (s + gap), top + s + gap, s, s, k);
		float half = (total - gap) / 2;
		key(c, "LMB", mc.options.keyAttack.isDown(), left, top + 2 * (s + gap), half, s, k);
		key(c, "RMB", mc.options.keyUse.isDown(), left + half + gap, top + 2 * (s + gap), half, s, k);
		key(c, "", mc.options.keyJump.isDown(), left, top + 3 * (s + gap), total, 10, k);
	}

	private static void key(McCanvas c, String label, boolean down, float x, float y, float w, float h, SoulConfig k) {
		if (down) {
			Draw.glow(c, x, y, x + w, y + h, 6, k.grad2(), 0.7f, 4);
			Draw.hrect(c, x, y, x + w, y + h, 6, k.grad1(), k.grad2());
		} else {
			Draw.rect(c, x, y, x + w, y + h, 6, 0xC01A0F2C, 0xC00D0717);
			Draw.border(c, x, y, x + w, y + h, 6, Draw.alpha(k.accentColor(), 0.30f));
		}
		if (!label.isEmpty()) {
			float tw = c.width(label, 6.5f, 1);
			c.text(label, x + (w - tw) / 2, y + (h - 6.5f) / 2 - 0.4f, 6.5f, 1, 0xFFFFFFFF);
		} else Draw.rect(c, x + w / 2 - 10, y + h / 2 - 0.5f, x + w / 2 + 10, y + h / 2 + 0.5f, 0, 0xFFFFFFFF);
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
