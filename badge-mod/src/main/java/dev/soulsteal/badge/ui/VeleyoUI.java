package dev.soulsteal.badge.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Blumen-Menü für den Veleyos Customizer (ersetzt das J-Menü, öffnet die echten Customizer-Seiten). */
public final class VeleyoUI {
	public interface Host {
		/** Customizer-Seite öffnen (Klassenname ohne Paket, z. B. "KillEffectsScreen"). */
		void openScreen(String simpleName);
		/** Das alte J-Menü öffnen. */
		void classic();
		String playerName();
		void close();
	}

	static final int WHITE = 0xFFF5F0FF, MUTED = 0xFF9D8FB8;
	static final int VIOLET = 0xFFB026FF, CYAN = 0xFF40E0FF, PINK = 0xFFFF1F6B;
	static final int REG = 0, BOLD = 1;

	private static final String[][] PETALS = {
			{"sword", "Kill Effects", "KillEffectsScreen"},
			{"cosmetics", "Cosmetics", "CosmeticsScreen"},
			{"emote", "Emotes", "EmotesScreen"},
			{"hud", "Neon HUD", "HudScreen"},
			{"music", "Spotify", "SpotifyScreen"},
			{"sparkle", "Visuals", "VisualsScreen"},
			{"palette", "Themes", "ThemeScreen"},
			{"sound", "Epic Sounds", "EpicSoundsScreen"}};

	private static final String[][] MORE = {
			{"Neon-Cosmetics", "NeonCosmeticsScreen"}, {"Glow", "GlowScreen"}, {"Hit-Effekte", "HitFxScreen"},
			{"Wet World", "WetWorldScreen"}, {"Extras", "ExtrasScreen"}, {"Target HUD", "TargetHudScreen"},
			{"Keystrokes", "KeystrokesScreen"}, {"Effekt HUD", "PotionHudScreen"}, {"Item-Zähler", "ItemCounterScreen"},
			{"Kompass", "CompassScreen"}, {"Auto-Sprint", "SprintScreen"}, {"Wegpunkte", "WaypointScreen"}};

	private record Hit(float x1, float y1, float x2, float y2, Runnable action) {
		boolean contains(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
	}

	private final Host host;
	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, Float> anim = new HashMap<>();
	private final long openedAt = System.currentTimeMillis();
	private long last = System.currentTimeMillis();
	private float dt, time;
	private Canvas c;
	private float fcx, fcy, fro, fri, frr, fgap;

	public VeleyoUI(Host host) {
		this.host = host;
	}

	private float ease(String key, boolean target, float speed) {
		float v = anim.getOrDefault(key, target ? 1f : 0f);
		v += ((target ? 1f : 0f) - v) * Math.min(1f, dt * speed);
		anim.put(key, v);
		return v;
	}

	private static boolean in(float mx, float my, float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private float tw(String s, float size, int style) {
		return c.width(s, size, style);
	}

	private void ctext(String s, float cx, float y, float size, int style, int color) {
		c.text(s, cx - tw(s, size, style) / 2f, y, size, style, color);
	}

	public void draw(Canvas canvas, float w, float h, float mx, float my) {
		this.c = canvas;
		long now = System.currentTimeMillis();
		dt = Math.min(0.1f, (now - last) / 1000f);
		last = now;
		time = (now - openedAt) / 1000f;
		hits.clear();
		float S = c.scale();
		Draw.rect(c, 0, 0, w, h, 0, 0x40000000, 0x88000000);

		// Partikel
		for (int i = 0; i < 46; i++) {
			float fx = (float) ((Math.sin(i * 12.9898) * 43758.5453) % 1 + 1) % 1;
			float speed = 0.035f + 0.05f * ((i * 7) % 10) / 10f;
			float fy = (time * speed + (i * 0.137f)) % 1.1f - 0.05f;
			float px = fx * w + (float) Math.sin(time * 0.8 + i) * 10, py = fy * h;
			int col = i % 3 == 0 ? CYAN : i % 3 == 1 ? VIOLET : 0xFFE9D8FF;
			float a = 0.25f + 0.35f * (float) (0.5 + 0.5 * Math.sin(time * 1.5 + i));
			float pw = 1.6f + (i % 4) * 0.5f;
			Draw.rect(c, px, py, px + pw, py + pw * 2.2f, pw / 2, Draw.alpha(col, a));
		}

		// Kopfzeile
		String top = "Veleyos Customizer";
		float tw0 = tw(top, 6.5f, BOLD) + 30, tx0 = w / 2f - tw0 / 2f, ty0 = 10;
		Draw.glow(c, tx0, ty0, tx0 + tw0, ty0 + 16, 8, CYAN, 0.45f, 6);
		Draw.rect(c, tx0, ty0, tx0 + tw0, ty0 + 16, 8, 0xCC1E1840, 0xCC0E0C26);
		Draw.border(c, tx0, ty0, tx0 + tw0, ty0 + 16, 8, 0x55FFFFFF);
		c.icon("cosmetics", tx0 + 7, ty0 + 3.5f, 9, CYAN);
		c.text(top, tx0 + 20, ty0 + 4.6f, 6.5f, BOLD, WHITE);

		// Blüte mit 8 Blättern
		float o = Math.min(1f, time / 0.32f);
		float pillsH = 40;
		float cx = w / 2f, cy = 30 + (h - 30 - pillsH) / 2f;
		float ro = Math.min(112, Math.min(w * 0.36f, (h - 30 - pillsH) / 2f - 10)) * (0.92f + 0.08f * o);
		float ri = ro * 0.33f, rr = ro * 0.20f, gap = ro * 0.075f;
		fcx = cx; fcy = cy; fro = ro; fri = ri; frr = rr; fgap = gap;
		int n = PETALS.length;
		float start = 270 - 180f / n;
		int hovered = Petals.hit((mx - cx) * S, (my - cy) * S, n, start, ri * S, ro * S, rr * S, gap * S);
		float[] hv = new float[n];
		for (int i = 0; i < n; i++) hv[i] = ease("p" + i, hovered == i, 12);
		Petals.draw(c, cx, cy, n, start, ro, ri, rr, gap, 10, null, null, hv, time, VIOLET, CYAN, CYAN, (i, px, py, hov, appear) -> {
			float is = 15 + 2 * hov;
			c.icon(PETALS[i][0], px - is / 2f, py - is / 2f - 5, is, Draw.alpha(0xFFFFFFFF, appear));
			ctext(PETALS[i][1], px, py + 6.5f, 5.8f, BOLD, Draw.alpha(0xFFFFFFFF, (0.85f + 0.15f * hov) * appear));
		});

		// Mitte: Kopf + Name
		float fr = ri * 0.78f;
		float pulse = (float) (0.5 + 0.5 * Math.sin(time * 2.2));
		Draw.glow(c, cx - fr, cy - fr, cx + fr, cy + fr, fr, CYAN, 0.55f + 0.3f * pulse, 9);
		Draw.rect(c, cx - fr, cy - fr, cx + fr, cy + fr, fr, 0xF01E1840, 0xF00E0C22);
		Draw.border(c, cx - fr, cy - fr, cx + fr, cy + fr, fr, 0x88FFFFFF);
		float fs = fr * 1.05f;
		c.face(cx - fs / 2f, cy - fs / 2f - 1, fs);
		String nm = host.playerName();
		float nw = tw(nm, 5.4f, BOLD) + 14;
		Draw.glow(c, cx - nw / 2f, cy + fr - 4, cx + nw / 2f, cy + fr + 8, 6, CYAN, 0.6f, 5);
		Draw.hrect(c, cx - nw / 2f, cy + fr - 4, cx + nw / 2f, cy + fr + 8, 6, VIOLET, CYAN);
		ctext(nm, cx, cy + fr - 1.3f, 5.4f, BOLD, 0xFFFFFFFF);

		// Weitere Seiten als Kapseln
		List<String[]> items = new ArrayList<>(List.of(MORE));
		items.add(new String[]{"Klassisches Menü", ""});
		float size = 5.4f, ph = 13, gx = 5, gy = 4;
		List<List<String[]>> rows = new ArrayList<>();
		List<String[]> row = new ArrayList<>();
		float rowW = 0, maxW = Math.min(w - 20, 420);
		for (String[] it : items) {
			float iw = tw(it[0], size, BOLD) + 14;
			if (rowW + iw > maxW && !row.isEmpty()) { rows.add(row); row = new ArrayList<>(); rowW = 0; }
			row.add(it);
			rowW += iw + gx;
		}
		rows.add(row);
		float y = h - 10 - rows.size() * (ph + gy);
		for (List<String[]> r : rows) {
			float total = -gx;
			for (String[] it : r) total += tw(it[0], size, BOLD) + 14 + gx;
			float x = w / 2f - total / 2f;
			for (String[] it : r) {
				float iw = tw(it[0], size, BOLD) + 14;
				float hv2 = ease("m" + it[0], in(mx, my, x, y, iw, ph), 14);
				boolean classic = it[1].isEmpty();
				if (hv2 > 0.02f) Draw.glow(c, x, y, x + iw, y + ph, ph / 2, CYAN, hv2 * 0.6f, 4);
				if (hv2 > 0.02f) Draw.hrect(c, x, y, x + iw, y + ph, ph / 2, Draw.alpha(VIOLET, hv2), Draw.alpha(CYAN, hv2));
				Draw.rect(c, x, y, x + iw, y + ph, ph / 2, Draw.alpha(0xCC1E1840, 1 - hv2));
				Draw.border(c, x, y, x + iw, y + ph, ph / 2, classic ? 0x66FFFFFF : 0x33FFFFFF);
				c.text(it[0], x + 7, y + 3.6f, size, BOLD, Draw.mix(classic ? MUTED : 0xFFE6DDF7, 0xFFFFFFFF, hv2));
				String target = it[1];
				hits.add(new Hit(x, y, x + iw, y + ph, () -> { if (target.isEmpty()) host.classic(); else host.openScreen(target); }));
				x += iw + gx;
			}
			y += ph + gy;
		}
	}

	public boolean click(double x, double y) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			if (hits.get(i).contains(x, y)) {
				hits.get(i).action().run();
				return true;
			}
		}
		float S = c == null ? 1 : c.scale();
		int n = PETALS.length;
		int p = Petals.hit((float) (x - fcx) * S, (float) (y - fcy) * S, n, 270 - 180f / n, fri * S, fro * S, frr * S, fgap * S);
		if (p >= 0) {
			host.openScreen(PETALS[p][2]);
			return true;
		}
		return false;
	}
}
