package dev.soulsteal.badge.ui;

import dev.soulsteal.badge.SoulConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Das SoulSteal-Menü – Aufbau und Aussehen (unabhängig von Minecraft, damit es eine Vorschau gibt). */
public final class SoulUI {
	public interface Host {
		/** name, version, id */
		List<String[]> mods();
		String version();
		String playerName();
		int online();
		boolean hasCustomizer();
		void open(String url);
		void close();
	}

	// Farben wie im Launcher
	static final int WHITE = 0xFFF5F0FF, MUTED = 0xFF9D8FB8, DIM = 0xFF6C6284;
	static final int RED = 0xFFFF1F4B, VIOLET = 0xFFB026FF, CYAN = 0xFF40E0FF;
	static final int LINE = 0x1AFFFFFF, LINE_HI = 0x33FFFFFF;
	static final String WEBSITE = "https://veleyo716-sys.github.io/soulsteal-client";
	static final String DISCORD = "https://discord.gg/Yb98efsHp";
	static final int REG = 0, BOLD = 1, TITLE = 2;

	public enum View { SPLASH, FEATURES, INSTALLED, HUD, CUSTOMIZER, INFO }

	private record Hit(float x1, float y1, float x2, float y2, Runnable action) {
		boolean contains(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
	}

	public record Feature(String id, String icon, String cat, String name, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {}

	private static final String[] CATS = {"Alle", "HUD", "Grafik", "PvP"};

	private final Host host;
	private final List<Feature> features = new ArrayList<>();
	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, Float> anim = new HashMap<>();
	public View view = View.SPLASH;
	private String cat = "Alle";
	private String search = "";
	private boolean searchFocused;
	private float scroll, scrollTarget, maxScroll, contentTop, contentBottom;
	private float dt = 0.016f, time;
	private final long openedAt = System.currentTimeMillis();
	private long last = System.currentTimeMillis();
	private Canvas c;

	public SoulUI(Host host) {
		this.host = host;
		SoulConfig k = SoulConfig.get();
		add("badge", "badge", "Grafik", "Seelen-Laterne", "Laterne neben deinem Namen und bei allen SoulSteal-Spielern.", () -> k.badge, v -> k.badge = v);
		add("fullbright", "fullbright", "Grafik", "Fullbright", "Alles hell – Höhlen und Nächte ohne Fackeln.", () -> k.fullbright, v -> k.fullbright = v);
		add("noweather", "weather", "Grafik", "Kein Wetter", "Regen, Schnee und Gewitter ausblenden.", () -> k.noWeather, v -> k.noWeather = v);
		add("nofire", "fire", "Grafik", "Kein Feuer-Overlay", "Kein Feuer vor dem Bildschirm, wenn du brennst.", () -> k.noFire, v -> k.noFire = v);
		add("zoom", "zoom", "PvP", "Zoom", "Halte C gedrückt und zoome wie mit einem Fernglas.", () -> k.zoom, v -> k.zoom = v);
		add("sprint", "sprint", "PvP", "Auto-Sprint", "Du sprintest automatisch, sobald du nach vorne läufst.", () -> k.autoSprint, v -> k.autoSprint = v);
		add("hurtcam", "hurtcam", "PvP", "Kein Kamera-Wackeln", "Der Bildschirm wackelt nicht mehr bei Schaden.", () -> k.noHurtCam, v -> k.noHurtCam = v);
		add("fps", "fps", "HUD", "FPS-Anzeige", "Deine Bilder pro Sekunde immer im Blick.", () -> k.fps, v -> k.fps = v);
		add("coords", "coords", "HUD", "Koordinaten", "Deine Position mit X, Y und Z.", () -> k.coords, v -> k.coords = v);
		add("direction", "direction", "HUD", "Blickrichtung", "Norden, Süden, Osten oder Westen.", () -> k.direction, v -> k.direction = v);
		add("clock", "clock", "HUD", "Uhrzeit", "Die echte Uhrzeit, damit du nicht zu lange zockst.", () -> k.clock, v -> k.clock = v);
		add("ping", "ping", "HUD", "Ping", "Deine Verbindung zum Server in Millisekunden.", () -> k.ping, v -> k.ping = v);
		add("speed", "speed", "HUD", "Tempo", "Wie schnell du bist, in Blöcken pro Sekunde.", () -> k.speed, v -> k.speed = v);
		add("memory", "memory", "HUD", "Arbeitsspeicher", "Wie viel RAM Minecraft gerade benutzt.", () -> k.memory, v -> k.memory = v);
		add("armor", "armor", "HUD", "Rüstungs-Anzeige", "Deine Rüstung mit Haltbarkeit am Rand.", () -> k.armor, v -> k.armor = v);
		add("keys", "keys", "HUD", "Tastenanzeige", "W, A, S, D, Maus und Leertaste – ideal für Videos.", () -> k.keystrokes, v -> k.keystrokes = v);
	}

	private void add(String id, String icon, String cat, String name, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {
		features.add(new Feature(id, icon, cat, name, desc, get, set));
	}

	// ============================================================ Rahmen

	public void draw(Canvas canvas, float w, float h, float mx, float my) {
		this.c = canvas;
		long now = System.currentTimeMillis();
		dt = Math.min(0.1f, (now - last) / 1000f);
		last = now;
		time = (now - openedAt) / 1000f;
		scroll += (scrollTarget - scroll) * Math.min(1f, dt * 14f);
		hits.clear();
		if (view == View.SPLASH) splash(w, h, mx, my);
		else panel(w, h, mx, my);
	}

	private float open() {
		float t = Math.min(1f, time / 0.32f);
		return 1 - (1 - t) * (1 - t) * (1 - t);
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

	private void text(String s, float x, float y, float size, int style, int color) {
		c.text(s, x, y, size, style, color);
	}

	private float tw(String s, float size, int style) {
		return c.width(s, size, style);
	}

	private void ctext(String s, float cx, float y, float size, int style, int color) {
		text(s, cx - tw(s, size, style) / 2f, y, size, style, color);
	}

	private String cut(String s, float maxW, float size, int style) {
		if (tw(s, size, style) <= maxW) return s;
		while (s.length() > 1 && tw(s + "…", size, style) > maxW) s = s.substring(0, s.length() - 1);
		return s + "…";
	}

	// ============================================================ Startbild

	private void splash(float w, float h, float mx, float my) {
		SoulConfig k = SoulConfig.get();
		int g1 = k.grad1(), g2 = k.grad2();
		float o = open();
		float S = c.scale();
		float cx = w / 2f, cy = h / 2f + 6;
		Draw.rect(c, 0, 0, w, h, 0, 0x40000000, 0x80000000);

		// schwebende Seelen-Partikel
		for (int i = 0; i < 42; i++) {
			float seed = i * 12.9898f;
			float fx = (float) ((Math.sin(seed) * 43758.5453) % 1 + 1) % 1;
			float speed = 0.04f + 0.05f * ((i * 7) % 10) / 10f;
			float fy = (time * speed + (i * 0.137f)) % 1.1f - 0.05f;
			float px = fx * w + (float) Math.sin(time * 0.8 + i) * 10, py = fy * h;
			int col = i % 3 == 0 ? CYAN : i % 3 == 1 ? g1 : g2;
			float a = 0.25f + 0.35f * (float) (0.5 + 0.5 * Math.sin(time * 1.5 + i));
			float pw = 1.6f + (i % 4) * 0.5f, ph = pw * 2.2f;
			Draw.rect(c, px, py, px + pw, py + ph, pw / 2, Draw.alpha(col, a));
		}

		// Kopfzeile wie „Atmosphere“
		String top = "SoulSteal Client";
		float tw0 = tw(top, 6.5f, BOLD) + 30, tx0 = cx - tw0 / 2f, ty0 = 14;
		Draw.glow(c, tx0, ty0, tx0 + tw0, ty0 + 16, 8, g2, 0.5f, 6);
		Draw.rect(c, tx0, ty0, tx0 + tw0, ty0 + 16, 8, 0xCC2A1844, 0xCC160C26);
		Draw.border(c, tx0, ty0, tx0 + tw0, ty0 + 16, 8, 0x55FFFFFF);
		c.lantern(tx0 + 6, ty0 + 2.5f, 11);
		text(top, tx0 + 20, ty0 + 4.6f, 6.5f, BOLD, WHITE);

		// Blüte
		float ro = Math.min(118, Math.min(w, h) * 0.36f) * (0.92f + 0.08f * o), ri = ro * 0.34f, rr = ro * 0.27f, gap = ro * 0.09f, gl = 10;
		float Ro = ro * S, Ri = ri * S, RR = rr * S, GAP = gap * S, GL = gl * S;
		int CX = Math.round(cx * S), CY = Math.round(cy * S);
		String[][] petals = {{"mods", "Features"}, {"hud", "HUD"}, {"search", "Mod-Liste"}, {"cosmetics", "Cosmetics"}, {"info", "Info"}};
		View[] to = {View.FEATURES, View.HUD, View.INSTALLED, View.CUSTOMIZER, View.INFO};
		int hovered = Petals.hit(mx * S - CX, my * S - CY, Ri, Ro, RR, GAP);
		String geo = Math.round(Ro) + ":" + Math.round(Ri) + ":" + Math.round(RR) + ":" + Math.round(GAP) + ":" + Math.round(GL) + ":" + S;
		for (int i = 0; i < Petals.COUNT; i++) {
			final int idx = i;
			float hv = ease("petal" + i, hovered == i, 12);
			float appear = Math.max(0, Math.min(1, (time - i * 0.05f) / 0.35f));
			float sc = (0.85f + 0.15f * appear) * (1 + 0.045f * hv);
			int[] bb = Petals.bounds(i, Ri, Ro, GL);
			int dx = Math.round(CX + bb[0] * sc), dy = Math.round(CY + bb[1] * sc), dw = Math.round(bb[2] * sc), dh = Math.round(bb[3] * sc);
			int fill = Draw.mix(g1, g2, i / 4f);
			float ra = Ro, rI = Ri, rR = RR, gP = GAP, gL = GL, sS = S;
			c.shape("pf" + i + ":" + geo, bb[2], bb[3], () -> Petals.make(0, idx, rI, ra, rR, gP, gL, sS), dx, dy, dw, dh, Draw.alpha(fill, (0.38f + 0.27f * hv) * appear));
			c.shape("pf" + i + ":" + geo, bb[2], bb[3], () -> Petals.make(0, idx, rI, ra, rR, gP, gL, sS), dx, dy, dw, dh, Draw.alpha(0xFF0B0614, 0.35f * appear));
			c.shape("po" + i + ":" + geo, bb[2], bb[3], () -> Petals.make(1, idx, rI, ra, rR, gP, gL, sS), dx, dy, dw, dh, Draw.alpha(Draw.mix(0xFFF1E6FF, g2, 0.25f + 0.2f * hv), (0.75f + 0.25f * hv) * appear));
			// Icon + Name in der Blattmitte
			double ang = Math.toRadians(Petals.ANGLES[i]);
			float rm = (ri + ro) / 2f * sc + 2;
			float px = cx + (float) Math.cos(ang) * rm, py = cy + (float) Math.sin(ang) * rm;
			float is = 18 + 2 * hv;
			c.icon(petals[i][0], px - is / 2f, py - is / 2f - 6, is, Draw.alpha(0xFFFFFFFF, appear));
			ctext(petals[i][1], px, py + 8, 6.6f, BOLD, Draw.alpha(0xFFFFFFFF, (0.85f + 0.15f * hv) * appear));
		}

		// Mitte: Kopf des Spielers
		float fr = ri * 0.78f;
		float pulse = (float) (0.5 + 0.5 * Math.sin(time * 2.2));
		Draw.glow(c, cx - fr, cy - fr, cx + fr, cy + fr, fr, g2, 0.6f + 0.3f * pulse, 9);
		Draw.rect(c, cx - fr, cy - fr, cx + fr, cy + fr, fr, 0xF02A1844, 0xF0140A22);
		Draw.border(c, cx - fr, cy - fr, cx + fr, cy + fr, fr, 0x88FFFFFF);
		float fs = fr * 1.05f;
		c.face(cx - fs / 2f, cy - fs / 2f - 1, fs);
		String nm = host.playerName();
		float nw = tw(nm, 5.6f, BOLD) + 14;
		Draw.glow(c, cx - nw / 2f, cy + fr - 4, cx + nw / 2f, cy + fr + 8, 6, g2, 0.6f, 5);
		Draw.hrect(c, cx - nw / 2f, cy + fr - 4, cx + nw / 2f, cy + fr + 8, 6, g1, g2);
		ctext(nm, cx, cy + fr - 1.2f, 5.6f, BOLD, 0xFFFFFFFF);

		ctext("Klick auf ein Blatt  ·  Rechts-Shift schließt das Menü", cx, h - 14, 5.5f, REG, Draw.alpha(WHITE, 0.45f));
		hits.add(new Hit(0, 0, w, h, () -> {
			int hv2 = Petals.hit(mx * S - CX, my * S - CY, Ri, Ro, RR, GAP);
			if (hv2 >= 0) go(to[hv2]);
		}));
	}

	// ============================================================ Hauptfenster

	private void panel(float w, float h, float mx, float my) {
		SoulConfig k = SoulConfig.get();
		int g1 = k.grad1(), g2 = k.grad2();
		float o = open();
		float side = 54, gap = 8;
		float pw = Math.min(430, w - side - gap - 24), ph = Math.min(276, h - 20);
		float x0 = (w - pw - side - gap) / 2f, y0 = (h - ph) / 2f + (1 - o) * 12;
		float px = x0 + side + gap;

		// ---- Seitenleiste
		Draw.shadow(c, x0, y0, x0 + side, y0 + ph, 16, 10);
		Draw.rect(c, x0, y0, x0 + side, y0 + ph, 16, 0xF0160C24, 0xF0090512);
		Draw.border(c, x0, y0, x0 + side, y0 + ph, 16, LINE);
		float pulse = (float) (0.5 + 0.5 * Math.sin(time * 2));
		Draw.glow(c, x0 + side / 2f - 6, y0 + 12, x0 + side / 2f + 6, y0 + 26, 6, CYAN, 0.35f + 0.3f * pulse, 8);
		c.lantern(x0 + side / 2f - 10, y0 + 8, 20);
		hits.add(new Hit(x0, y0, x0 + side, y0 + 32, () -> go(View.SPLASH)));
		String[][] nav = {{"mods", "Mods"}, {"hud", "HUD"}, {"cosmetics", "Cosmetics"}, {"info", "Info"}};
		View[] to = {View.FEATURES, View.HUD, View.CUSTOMIZER, View.INFO};
		for (int i = 0; i < nav.length; i++) {
			float ny = y0 + 40 + i * 44, nx = x0 + 6, nw = side - 12, nh = 38;
			boolean active = view == to[i] || (i == 0 && view == View.INSTALLED);
			float hv = ease("nav" + i, in(mx, my, nx, ny, nw, nh), 12), a = ease("nava" + i, active, 10);
			if (a > 0.02f) {
				Draw.glow(c, nx, ny, nx + nw, ny + nh, 11, g2, a * 0.6f, 6);
				Draw.rect(c, nx, ny, nx + nw, ny + nh, 11, Draw.alpha(Draw.mix(g1, g2, 0.3f), 0.42f * a), Draw.alpha(g2, 0.32f * a));
				Draw.border(c, nx, ny, nx + nw, ny + nh, 11, Draw.alpha(0xFFFFFFFF, 0.12f * a));
				Draw.rect(c, x0 + 1.5f, ny + 10, x0 + 3.5f, ny + nh - 10, 1, Draw.alpha(g1, a), Draw.alpha(g2, a));
			} else if (hv > 0.02f) {
				Draw.rect(c, nx, ny, nx + nw, ny + nh, 11, Draw.alpha(0xFFFFFFFF, 0.06f * hv));
			}
			c.icon(nav[i][0], nx + nw / 2f - 6.5f, ny + 7, 13, Draw.mix(0xFFB3A6CF, 0xFFFFFFFF, Math.max(a, hv)));
			ctext(nav[i][1], nx + nw / 2f, ny + 24, 5.2f, BOLD, Draw.mix(MUTED, WHITE, Math.max(a, hv)));
			View v = to[i];
			hits.add(new Hit(nx, ny, nx + nw, ny + nh, () -> go(v)));
		}

		// ---- Hauptfenster
		Draw.shadow(c, px, y0, px + pw, y0 + ph, 16, 12);
		Draw.rect(c, px, y0, px + pw, y0 + ph, 16, 0xF2140B22, 0xF2080510);
		Draw.border(c, px, y0, px + pw, y0 + ph, 16, LINE);
		// sanftes Farblicht oben
		Draw.rect(c, px + 1, y0 + 1, px + pw - 1, y0 + 40, 15, Draw.alpha(g2, 0.10f), 0x00000000);

		String title = switch (view) {
			case FEATURES, INSTALLED -> "Mods";
			case HUD -> "HUD";
			case CUSTOMIZER -> "Cosmetics";
			default -> "Info";
		};
		text(title, px + 16, y0 + 12, 15, TITLE, WHITE);
		float tx = px + 16 + tw(title, 15, TITLE) + 12;
		if (view == View.FEATURES || view == View.INSTALLED) {
			tx = pill(mx, my, tx, y0 + 14, "Features", view == View.FEATURES, g1, g2, () -> go(View.FEATURES));
			pill(mx, my, tx + 5, y0 + 14, "Installiert  " + host.mods().size(), view == View.INSTALLED, g1, g2, () -> go(View.INSTALLED));
			// Suche
			float sw = 118, sx = px + pw - sw - 14, sy = y0 + 13;
			float f = ease("search", searchFocused, 14);
			Draw.rect(c, sx, sy, sx + sw, sy + 17, 8.5f, 0x66000000);
			Draw.border(c, sx, sy, sx + sw, sy + 17, 8.5f, Draw.mix(LINE_HI, Draw.alpha(CYAN, 0.9f), f));
			c.icon("search", sx + 7, sy + 4.5f, 8, Draw.mix(MUTED, CYAN, f));
			boolean blink = searchFocused && ((int) (time * 2.2f)) % 2 == 0;
			String shown = search.isEmpty() && !searchFocused ? "Suchen…" : search + (blink ? "|" : "");
			text(cut(shown, sw - 28, 6.5f, REG), sx + 19, sy + 5, 6.5f, REG, search.isEmpty() && !searchFocused ? DIM : WHITE);
			hits.add(new Hit(sx, sy, sx + sw, sy + 17, () -> searchFocused = true));
		}
		Draw.rect(c, px + 14, y0 + 38, px + pw - 14, y0 + 38.5f, 0, LINE);

		float top = y0 + 46;
		if (view == View.FEATURES) {
			float cxp = px + 16;
			for (String kk : CATS) {
				cxp = chip(mx, my, cxp, top, kk, cat.equals(kk), g1, g2, () -> { cat = kk; scrollTarget = 0; }) + 5;
			}
			int on = (int) features.stream().filter(f -> f.get().get()).count();
			String cnt = on + " von " + features.size() + " aktiv";
			text(cnt, px + pw - 16 - tw(cnt, 6, REG), top + 4, 6, REG, MUTED);
			top += 22;
		}

		contentTop = top;
		contentBottom = y0 + ph - 22;
		float cx0 = px + 16, cw = pw - 32;
		c.clip(px + 1, contentTop, px + pw - 1, contentBottom);
		float startY = contentTop + 2 - scroll;
		float endY = switch (view) {
			case FEATURES -> features(mx, my, cx0, startY, cw, g1, g2);
			case INSTALLED -> installed(mx, my, cx0, startY, cw, g1, g2);
			case HUD -> hud(mx, my, cx0, startY, cw, g1, g2);
			case CUSTOMIZER -> customizer(cx0, startY, cw, g1, g2);
			default -> info(mx, my, cx0, startY, cw, g1, g2);
		};
		c.unclip();
		// weicher Übergang oben und unten
		Draw.rect(c, px + 1, contentTop, px + pw - 1, contentTop + 5, 0, 0xCC100920, 0x00100920);
		Draw.rect(c, px + 1, contentBottom - 10, px + pw - 1, contentBottom, 0, 0x000A0614, 0xF20A0614);
		maxScroll = Math.max(0, endY + scroll - contentBottom + 6);
		if (scrollTarget > maxScroll) scrollTarget = maxScroll;
		if (maxScroll > 0) {
			float track = contentBottom - contentTop;
			float barH = Math.max(20, track * track / (track + maxScroll));
			float barY = contentTop + (track - barH) * (scroll / maxScroll);
			Draw.rect(c, px + pw - 6, barY, px + pw - 3.5f, barY + barH, 1.25f, g1, g2);
		}

		// Fuß
		Draw.rect(c, px + 14, y0 + ph - 20, px + pw - 14, y0 + ph - 19.5f, 0, LINE);
		int online = host.online();
		String ol = online + (online == 1 ? " SoulSteal-Spieler online" : " SoulSteal-Spieler online");
		float ow = tw(ol, 5.5f, REG);
		float blink = (float) (0.55 + 0.45 * Math.sin(time * 3));
		float dx = px + pw - 16 - ow - 8;
		Draw.glow(c, dx, y0 + ph - 12.5f, dx + 4, y0 + ph - 8.5f, 2, 0xFF3DDC84, blink * 0.8f, 3);
		Draw.rect(c, dx, y0 + ph - 12.5f, dx + 4, y0 + ph - 8.5f, 2, 0xFF3DDC84);
		text(ol, px + pw - 16 - ow, y0 + ph - 13, 5.5f, REG, MUTED);
		text("SoulSteal Client  ·  v" + host.version(), px + 16, y0 + ph - 13, 5.5f, REG, DIM);
	}

	private float pill(float mx, float my, float x, float y, String label, boolean active, int g1, int g2, Runnable r) {
		float w = tw(label, 6.5f, BOLD) + 16, h = 15;
		float hv = ease("pill" + label, in(mx, my, x, y, w, h), 14), a = ease("pilla" + label, active, 12);
		if (a > 0.02f) {
			Draw.glow(c, x, y, x + w, y + h, h / 2, g2, 0.5f * a, 5);
			Draw.hrect(c, x, y, x + w, y + h, h / 2, Draw.alpha(g1, a), Draw.alpha(g2, a));
		} else {
			Draw.rect(c, x, y, x + w, y + h, h / 2, Draw.alpha(0xFFFFFFFF, 0.05f + 0.05f * hv));
		}
		if (a < 0.98f) Draw.border(c, x, y, x + w, y + h, h / 2, Draw.alpha(0xFFFFFFFF, (0.12f + 0.1f * hv) * (1 - a)));
		text(label, x + 8, y + 4.2f, 6.5f, BOLD, Draw.mix(Draw.mix(MUTED, WHITE, hv), 0xFFFFFFFF, a));
		hits.add(new Hit(x, y, x + w, y + h, r));
		return x + w;
	}

	private float chip(float mx, float my, float x, float y, String label, boolean active, int g1, int g2, Runnable r) {
		return pill(mx, my, x, y, label, active, g1, g2, r);
	}

	// ============================================================ Inhalte

	private float features(float mx, float my, float x, float y, float w, int g1, int g2) {
		String q = search.toLowerCase(Locale.ROOT).trim();
		int cols = 2;
		float gap = 8, colW = (w - gap) / cols, cardH = 48;
		int i = 0;
		for (Feature f : features) {
			if (!cat.equals("Alle") && !cat.equals(f.cat())) continue;
			if (!q.isEmpty() && !(f.name() + " " + f.desc()).toLowerCase(Locale.ROOT).contains(q)) continue;
			float cx = x + (i % cols) * (colW + gap), cy = y + (i / cols) * (cardH + gap);
			i++;
			if (cy + cardH < contentTop - 6 || cy > contentBottom + 6) continue;
			boolean on = f.get().get();
			boolean hov = my >= contentTop && my < contentBottom && in(mx, my, cx, cy, colW, cardH);
			float hv = ease("h" + f.id(), hov, 14), t = ease("t" + f.id(), on, 12);
			float cy2 = cy - hv * 1.5f;
			if (hv > 0.02f) Draw.glow(c, cx, cy2, cx + colW, cy2 + cardH, 12, g2, hv * 0.6f, 6);
			Draw.rect(c, cx, cy2, cx + colW, cy2 + cardH, 12, Draw.mix(0xCC1D1230, 0xE62A1A44, hv), Draw.mix(0xCC110A1E, 0xE6180E2A, hv));
			Draw.border(c, cx, cy2, cx + colW, cy2 + cardH, 12, Draw.mix(Draw.mix(LINE, Draw.alpha(g2, 0.55f), t), Draw.alpha(CYAN, 0.8f), hv));
			// Icon-Kachel
			float ib = 28, ix = cx + 10, iy = cy2 + (cardH - ib) / 2f;
			if (t > 0.02f) Draw.glow(c, ix, iy, ix + ib, iy + ib, 9, g2, t * 0.7f, 5);
			Draw.rect(c, ix, iy, ix + ib, iy + ib, 9, 0x1AFFFFFF);
			if (t > 0.02f) Draw.hrect(c, ix, iy, ix + ib, iy + ib, 9, Draw.alpha(g1, t), Draw.alpha(g2, t));
			if (f.id().equals("badge")) c.lantern(ix + 4, iy + 4, 20);
			else c.icon(f.icon(), ix + 6, iy + 6, 16, Draw.mix(0xFFB3A6CF, 0xFFFFFFFF, t));
			// Texte
			float tx = ix + ib + 10, maxW = colW - (tx - cx) - 38;
			text(f.cat().toUpperCase(Locale.ROOT), tx, cy2 + 8, 4.6f, BOLD, Draw.mix(DIM, Draw.mix(g1, CYAN, 0.5f), t));
			text(cut(f.name(), maxW, 8, BOLD), tx, cy2 + 15, 8, BOLD, WHITE);
			wrap(f.desc(), tx, cy2 + 27.5f, maxW, 5.6f, MUTED);
			Draw.toggle(c, cx + colW - 32, cy2 + cardH / 2f - 6, t, g1, g2);
			hits.add(new Hit(cx, Math.max(cy, contentTop), cx + colW, Math.min(cy + cardH, contentBottom), () -> {
				f.set().accept(!f.get().get());
				SoulConfig.get().save();
			}));
		}
		if (i == 0) ctext("Nichts gefunden", x + w / 2f, y + 24, 7, REG, MUTED);
		return y + ((i + cols - 1) / cols) * (cardH + gap);
	}

	private float installed(float mx, float my, float x, float y, float w, int g1, int g2) {
		String q = search.toLowerCase(Locale.ROOT).trim();
		int cols = 2, i = 0;
		float gap = 8, colW = (w - gap) / cols, rowH = 32;
		for (String[] m : host.mods()) {
			if (!q.isEmpty() && !(m[0] + " " + m[2]).toLowerCase(Locale.ROOT).contains(q)) continue;
			float cx = x + (i % cols) * (colW + gap), cy = y + (i / cols) * (rowH + gap);
			i++;
			if (cy + rowH < contentTop - 6 || cy > contentBottom + 6) continue;
			boolean special = m[2].contains("veleyo") || m[2].equals("soulsteal_badge");
			float hv = ease("m" + m[2], my >= contentTop && my < contentBottom && in(mx, my, cx, cy, colW, rowH), 14);
			Draw.rect(c, cx, cy, cx + colW, cy + rowH, 10, Draw.mix(0xCC1D1230, 0xE62A1A44, hv), Draw.mix(0xCC110A1E, 0xE6180E2A, hv));
			Draw.border(c, cx, cy, cx + colW, cy + rowH, 10, special ? Draw.alpha(g2, 0.7f) : Draw.mix(LINE, Draw.alpha(CYAN, 0.7f), hv));
			float ib = 22, ix = cx + 6, iy = cy + 5;
			if (special) Draw.hrect(c, ix, iy, ix + ib, iy + ib, 7, g1, g2);
			else Draw.rect(c, ix, iy, ix + ib, iy + ib, 7, 0x22FFFFFF, 0x12FFFFFF);
			if (m[2].equals("soulsteal_badge")) c.lantern(ix + 3, iy + 3, 16);
			else ctext(m[0].isEmpty() ? "?" : m[0].substring(0, 1).toUpperCase(Locale.ROOT), ix + ib / 2f, iy + 6, 9, TITLE, WHITE);
			float tx = ix + ib + 8;
			text(cut(m[0], colW - (tx - cx) - 8, 7, BOLD), tx, cy + 7, 7, BOLD, WHITE);
			String sub = "v" + m[1] + (m[2].contains("veleyo") ? "   ·   Taste J" : "");
			text(cut(sub, colW - (tx - cx) - 8, 5.4f, REG), tx, cy + 18, 5.4f, REG, special ? Draw.mix(g2, WHITE, 0.4f) : MUTED);
		}
		if (i == 0) ctext("Nichts gefunden", x + w / 2f, y + 24, 7, REG, MUTED);
		return y + ((i + cols - 1) / cols) * (rowH + gap);
	}

	private float hud(float mx, float my, float x, float y, float w, int g1, int g2) {
		SoulConfig k = SoulConfig.get();
		y = option(mx, my, x, y, w, "hud", "Seite der Anzeigen", k.hudSide == 1 ? "Rechts" : "Links", g1, g2, () -> k.hudSide = 1 - k.hudSide);
		y = option(mx, my, x, y, w, "cosmetics", "Farbe", k.accentName(), g1, g2, () -> k.accent = (k.accent + 1) % 4);
		y += 6;
		text("VORSCHAU", x, y, 5, BOLD, MUTED);
		y += 10;
		float ph = 70;
		Draw.rect(c, x, y, x + w, y + ph, 12, 0x6625405A, 0x66101A24);
		Draw.border(c, x, y, x + w, y + ph, 12, LINE);
		String[][] demo = {{"FPS", "240"}, {"XYZ", "12 64 -30"}, {"Blick", "Norden"}};
		float yy = y + 8;
		for (String[] d : demo) {
			float dw = tw(d[0], 6.5f, BOLD) + tw(d[1], 6.5f, REG) + 20;
			float dx = k.hudSide == 1 ? x + w - dw - 8 : x + 8;
			Draw.rect(c, dx, yy, dx + dw, yy + 15, 7.5f, 0xB31A0F2C, 0xB30D0717);
			Draw.border(c, dx, yy, dx + dw, yy + 15, 7.5f, Draw.alpha(k.accentColor(), 0.5f));
			text(d[0], dx + 8, yy + 4.3f, 6.5f, BOLD, k.accentColor());
			text(d[1], dx + 12 + tw(d[0], 6.5f, BOLD), yy + 4.3f, 6.5f, REG, WHITE);
			yy += 19;
		}
		y += ph + 10;
		wrap("Welche Anzeigen du siehst, stellst du bei Mods › HUD ein. Die Farbe gilt auch für dieses Menü.", x, y, w, 6, MUTED);
		return y + 18;
	}

	private float customizer(float x, float y, float w, int g1, int g2) {
		boolean has = host.hasCustomizer();
		float bh = 62;
		Draw.glow(c, x, y, x + w, y + bh, 14, g2, 0.6f, 8);
		Draw.hrect(c, x, y, x + w, y + bh, 14, Draw.alpha(g1, 0.85f), Draw.alpha(g2, 0.85f));
		Draw.rect(c, x, y, x + w, y + bh, 14, 0x22FFFFFF, 0x00000000);
		c.icon("cosmetics", x + 14, y + 15, 32, 0xFFFFFFFF);
		text("Veleyos Customizer", x + 58, y + 14, 13, TITLE, 0xFFFFFFFF);
		text(has ? "Drück im Spiel J für das Menü und R für das Emote-Rad." : "Starte ein SoulSteal-Profil – der Client lädt ihn automatisch.", x + 58, y + 36, 6.2f, REG, 0xE6FFFFFF);
		y += bh + 12;
		String[][] list = {{"cosmetics", "32 Neon-Cosmetics", "Hüte, Trails, Auras, Spark-Krone"}, {"sprint", "36 Emotes", "Emote-Rad mit der Taste R"}, {"fire", "28 Glow-Kill-Effects", "Eigene Farben und epische Sounds"}, {"clock", "Spotify & 12 Themes", "Dein Song im Bild, viele Looks"}};
		float colW = (w - 8) / 2;
		for (int i = 0; i < list.length; i++) {
			float cx = x + (i % 2) * (colW + 8), cy = y + (i / 2) * 42;
			Draw.rect(c, cx, cy, cx + colW, cy + 36, 11, 0xCC1D1230, 0xCC110A1E);
			Draw.border(c, cx, cy, cx + colW, cy + 36, 11, LINE);
			Draw.hrect(c, cx + 8, cy + 7, cx + 30, cy + 29, 7, g1, g2);
			c.icon(list[i][0], cx + 12, cy + 11, 14, 0xFFFFFFFF);
			text(list[i][1], cx + 38, cy + 8, 7, BOLD, WHITE);
			text(cut(list[i][2], colW - 46, 5.4f, REG), cx + 38, cy + 20, 5.4f, REG, MUTED);
		}
		return y + 2 * 42;
	}

	private float info(float mx, float my, float x, float y, float w, int g1, int g2) {
		float bh = 66;
		Draw.glow(c, x, y, x + w, y + bh, 14, g2, 0.6f, 8);
		Draw.hrect(c, x, y, x + w, y + bh, 14, Draw.alpha(g1, 0.85f), Draw.alpha(g2, 0.85f));
		Draw.rect(c, x, y, x + w, y + bh, 14, 0x22FFFFFF, 0x00000000);
		c.lantern(x + 12, y + 10, 46);
		text("SOULSTEAL CLIENT", x + 66, y + 14, 14, TITLE, 0xFFFFFFFF);
		text("Version " + host.version() + "   ·   Owner: Ve4leyo_", x + 66, y + 34, 6.4f, BOLD, 0xF0FFFFFF);
		text("Steal their souls. Not your FPS.", x + 66, y + 46, 6, REG, 0xCCFFFFFF);
		y += bh + 12;
		String[][] keys = {{"Rechts-Shift", "Dieses Menü öffnen und schließen"}, {"C", "Zoom (gedrückt halten)"}, {"J", "Veleyos Customizer"}, {"R", "Emote-Rad"}};
		for (String[] kk : keys) {
			float kw = tw(kk[0], 6, BOLD) + 14;
			Draw.rect(c, x, y, x + kw, y + 15, 5, 0x33FFFFFF, 0x1AFFFFFF);
			Draw.border(c, x, y, x + kw, y + 15, 5, LINE_HI);
			text(kk[0], x + 7, y + 4.4f, 6, BOLD, WHITE);
			text(kk[1], x + kw + 10, y + 4.4f, 6.4f, REG, MUTED);
			y += 20;
		}
		y += 6;
		float bx = button(mx, my, x, y, "Website", WEBSITE, g1, g2);
		button(mx, my, bx + 8, y, "Discord", DISCORD, g1, g2);
		return y + 28;
	}

	private float option(float mx, float my, float x, float y, float w, String icon, String label, String value, int g1, int g2, Runnable action) {
		float h = 30;
		float hv = ease("o" + label, my >= contentTop && my < contentBottom && in(mx, my, x, y, w, h), 14);
		Draw.rect(c, x, y, x + w, y + h, 11, Draw.mix(0xCC1D1230, 0xE62A1A44, hv), Draw.mix(0xCC110A1E, 0xE6180E2A, hv));
		Draw.border(c, x, y, x + w, y + h, 11, Draw.mix(LINE, Draw.alpha(CYAN, 0.8f), hv));
		Draw.hrect(c, x + 7, y + 6, x + 25, y + 24, 6, g1, g2);
		c.icon(icon, x + 10, y + 9, 12, 0xFFFFFFFF);
		text(label, x + 33, y + 10.5f, 7.5f, BOLD, WHITE);
		String v = "‹   " + value + "   ›";
		float vw = tw(v, 6.5f, BOLD) + 16;
		Draw.rect(c, x + w - vw - 8, y + 7, x + w - 8, y + 23, 8, 0x22FFFFFF);
		Draw.border(c, x + w - vw - 8, y + 7, x + w - 8, y + 23, 8, LINE_HI);
		text(v, x + w - vw, y + 11.5f, 6.5f, BOLD, WHITE);
		hits.add(new Hit(x, Math.max(y, contentTop), x + w, Math.min(y + h, contentBottom), () -> {
			action.run();
			SoulConfig.get().save();
		}));
		return y + h + 6;
	}

	private float button(float mx, float my, float x, float y, String label, String url, int g1, int g2) {
		float bw = tw(label, 7, BOLD) + 30, bh = 20;
		float hv = ease("b" + label, in(mx, my, x, y, bw, bh), 14);
		Draw.glow(c, x, y, x + bw, y + bh, bh / 2, g2, 0.4f + 0.5f * hv, 6);
		Draw.hrect(c, x, y - hv, x + bw, y + bh - hv, bh / 2, g1, g2);
		text(label, x + 15, y + 6 - hv, 7, BOLD, 0xFFFFFFFF);
		hits.add(new Hit(x, y, x + bw, y + bh, () -> host.open(url)));
		return x + bw;
	}

	private void wrap(String s, float x, float y, float w, float size, int color) {
		StringBuilder line = new StringBuilder();
		int row = 0;
		for (String word : s.split(" ")) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (tw(test, size, REG) > w && !line.isEmpty()) {
				text(line.toString(), x, y + row * size * 1.35f, size, REG, color);
				if (++row >= 2) return;
				line = new StringBuilder(word);
			} else line = new StringBuilder(test);
		}
		if (!line.isEmpty()) text(cut(line.toString(), w, size, REG), x, y + row * size * 1.35f, size, REG, color);
	}

	public void go(View v) {
		view = v;
		scroll = scrollTarget = 0;
		searchFocused = false;
	}

	// ============================================================ Eingaben

	public boolean click(double x, double y) {
		boolean was = searchFocused;
		searchFocused = false;
		for (int i = hits.size() - 1; i >= 0; i--) {
			if (hits.get(i).contains(x, y)) {
				hits.get(i).action().run();
				return true;
			}
		}
		return was;
	}

	public void wheel(double dy) {
		if (view != View.SPLASH) scrollTarget = (float) Math.max(0, Math.min(maxScroll, scrollTarget - dy * 26));
	}

	/** @return true wenn verbraucht */
	public boolean key(int key) {
		if (key == 344) {
			host.close();
			return true;
		}
		if (searchFocused) {
			if (key == 259) {
				if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
				scrollTarget = 0;
				return true;
			}
			if (key == 256 || key == 257) {
				searchFocused = false;
				return true;
			}
		}
		if (key == 256 && view != View.SPLASH) {
			go(View.SPLASH);
			return true;
		}
		return false;
	}

	public boolean typed(String s) {
		if (!searchFocused || search.length() >= 32) return false;
		search += s;
		scrollTarget = 0;
		if (view != View.FEATURES && view != View.INSTALLED) go(View.FEATURES);
		return true;
	}
}
