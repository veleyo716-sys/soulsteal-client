package dev.soulsteal.badge;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Das SoulSteal-Menü (Rechts-Shift). */
public class SoulScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF, MUTED = 0xFFA79BC2, DIM = 0xFF6F6488;
	private static final int BG_TOP = 0xF21C1030, BG_BOTTOM = 0xF20B0614, SIDE_TOP = 0xF2180D29, SIDE_BOTTOM = 0xF2090510;
	private static final int CARD_TOP = 0xE0261841, CARD_BOTTOM = 0xE0160D26, CARD_HI_TOP = 0xF0362158, CARD_HI_BOTTOM = 0xF01E1233;
	private static final int LINE = 0x33D8B4FF;
	private static final String WEBSITE = "https://veleyo716-sys.github.io/soulsteal-client";
	private static final String DISCORD = "https://discord.gg/Yb98efsHp";

	private enum View { SPLASH, FEATURES, INSTALLED, HUD, CUSTOMIZER, INFO }

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
		boolean contains(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
	}

	private record Feature(String id, String icon, String cat, String name, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {}

	private static final String[] CATS = {"ALLE", "HUD", "GRAFIK", "PVP"};

	private View view;
	private String cat = "ALLE";
	private final List<Hit> hits = new ArrayList<>();
	private final List<Feature> features = new ArrayList<>();
	private final List<ModMetadata> mods = new ArrayList<>();
	private final Map<String, Float> anim = new HashMap<>();
	private String search = "";
	private boolean searchFocused;
	private double scroll, scrollTarget;
	private int contentMaxScroll, contentTop, contentBottom;
	private final long openedAt = System.currentTimeMillis();
	private long lastFrame = System.currentTimeMillis();
	private float dt;

	public SoulScreen() {
		super(Component.literal("SoulSteal"));
		this.view = View.SPLASH;
		SoulConfig c = SoulConfig.get();
		add("badge", "badge", "GRAFIK", "Seelen-Laterne", "Laterne neben deinem Namen und bei allen SoulSteal-Spielern.", () -> c.badge, v -> c.badge = v);
		add("fullbright", "fullbright", "GRAFIK", "Fullbright", "Alles hell – Höhlen und Nächte ohne Fackeln sehen.", () -> c.fullbright, v -> c.fullbright = v);
		add("noweather", "weather", "GRAFIK", "Kein Wetter", "Regen, Schnee und Gewitter ausblenden.", () -> c.noWeather, v -> c.noWeather = v);
		add("nofire", "fire", "GRAFIK", "Kein Feuer-Overlay", "Kein Feuer mehr vor dem Bildschirm, wenn du brennst.", () -> c.noFire, v -> c.noFire = v);
		add("zoom", "zoom", "PVP", "Zoom", "Halte C gedrückt, um wie mit einem Fernglas zu zoomen.", () -> c.zoom, v -> c.zoom = v);
		add("sprint", "sprint", "PVP", "Auto-Sprint", "Du sprintest automatisch, sobald du nach vorne läufst.", () -> c.autoSprint, v -> c.autoSprint = v);
		add("hurtcam", "hurtcam", "PVP", "Kein Kamera-Wackeln", "Der Bildschirm wackelt nicht mehr, wenn du Schaden nimmst.", () -> c.noHurtCam, v -> c.noHurtCam = v);
		add("fps", "fps", "HUD", "FPS-Anzeige", "Deine Bilder pro Sekunde oben im Bild.", () -> c.fps, v -> c.fps = v);
		add("coords", "coords", "HUD", "Koordinaten", "Deine Position mit X, Y und Z.", () -> c.coords, v -> c.coords = v);
		add("direction", "direction", "HUD", "Blickrichtung", "Norden, Süden, Osten oder Westen.", () -> c.direction, v -> c.direction = v);
		add("clock", "clock", "HUD", "Uhrzeit", "Die echte Uhrzeit, damit du nicht zu lange zockst.", () -> c.clock, v -> c.clock = v);
		add("ping", "ping", "HUD", "Ping", "Deine Verbindung zum Server in Millisekunden.", () -> c.ping, v -> c.ping = v);
		add("speed", "speed", "HUD", "Tempo", "Wie schnell du gerade bist, in Blöcken pro Sekunde.", () -> c.speed, v -> c.speed = v);
		add("memory", "memory", "HUD", "Arbeitsspeicher", "Wie viel RAM Minecraft gerade benutzt.", () -> c.memory, v -> c.memory = v);
		add("armor", "armor", "HUD", "Rüstungs-Anzeige", "Deine Rüstung mit Haltbarkeit am Rand.", () -> c.armor, v -> c.armor = v);
		add("keys", "keys", "HUD", "Tastenanzeige", "W, A, S, D, Maus und Leertaste – perfekt für Videos.", () -> c.keystrokes, v -> c.keystrokes = v);
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			ModMetadata md = m.getMetadata();
			String id = md.getId();
			if ("builtin".equals(md.getType()) || id.equals("java") || id.equals("minecraft") || id.equals("fabricloader") || id.equals("mixinextras")) continue;
			if (id.startsWith("fabric-") && !id.equals("fabric-api") && !id.equals("fabric-language-kotlin")) continue;
			if (m.getContainingMod().isPresent()) continue;
			mods.add(md);
		}
		mods.sort(Comparator.comparing(md -> md.getName().toLowerCase(Locale.ROOT)));
	}

	private void add(String id, String icon, String cat, String name, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {
		features.add(new Feature(id, icon, cat, name, desc, get, set));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ============================================================ Zeichnen

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		long now = System.currentTimeMillis();
		dt = Math.min(0.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		scroll += (scrollTarget - scroll) * Math.min(1f, dt * 14f);
		hits.clear();
		if (view == View.SPLASH) splash(g, mouseX, mouseY);
		else panel(g, mouseX, mouseY);
	}

	private float open() {
		float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 260f);
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	/** Weiche Übergänge (Hover, Schalter). */
	private float ease(String key, boolean target, float speed) {
		float v = anim.getOrDefault(key, target ? 1f : 0f);
		v += ((target ? 1f : 0f) - v) * Math.min(1f, dt * speed);
		anim.put(key, v);
		return v;
	}

	private void splash(GuiGraphicsExtractor g, int mx, int my) {
		SoulConfig c = SoulConfig.get();
		int accent = c.accentColor(), accent2 = c.accentColor2();
		float o = open();
		int cx = width / 2, cy = height / 2 + (int) ((1 - o) * 14);
		float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 600.0));

		// Laterne mit Leuchten
		float ls = 3.2f;
		int lw = (int) (font.width(SoulBadge.GLYPH) * ls);
		int ly = cy - 74;
		Gfx.glow(g, cx - 14, ly + 6, cx + 14, ly + 26, 14, accent, 0.5f + 0.4f * pulse);
		Gfx.text(g, font, SoulBadge.GLYPH, cx - lw / 2f, ly, ls, WHITE, false);

		// SOULSTEAL CLIENT
		float ts = 2.4f;
		String a = "SOULSTEAL", b = " CLIENT";
		float wa = font.width(a) * ts, wb = font.width(b) * ts;
		float tx = cx - (wa + wb) / 2f, ty = cy - 38;
		Gfx.text(g, font, a, tx + 1.5f, ty + 1.5f, ts, Gfx.alpha(accent2, 0.6f), false);
		Gfx.text(g, font, a, tx, ty, ts, WHITE, false);
		Gfx.text(g, font, b, tx + wa, ty, ts, accent, false);
		Gfx.text(g, font, "STEAL THEIR SOULS · NOT YOUR FPS", cx - font.width("STEAL THEIR SOULS · NOT YOUR FPS") * 0.6f / 2f, ty + 24, 0.6f, Gfx.alpha(MUTED, 0.9f), false);

		// MOD MENU
		int bw = 168, bh = 22, bx = cx - bw / 2, by = cy - 4;
		float h = ease("modmenu", in(mx, my, bx, by, bw, bh), 12);
		Gfx.shadow(g, bx, by, bx + bw, by + bh, 8);
		Gfx.glow(g, bx, by, bx + bw, by + bh, 8, accent, 0.35f + 0.5f * h);
		Gfx.round(g, bx, by, bx + bw, by + bh, 8, Gfx.mix(0xF0241538, accent, h * 0.85f), Gfx.mix(0xF0120A1F, accent2, h * 0.85f));
		Gfx.border(g, bx, by, bx + bw, by + bh, 8, Gfx.alpha(accent, 0.7f + 0.3f * h));
		Gfx.icon(g, "mods", bx + 10, by + 7, 8, WHITE);
		g.centeredText(font, "MOD MENU", cx + 4, by + 7, WHITE);
		hits.add(new Hit(bx, by, bx + bw, by + bh, () -> go(View.FEATURES)));

		// Icon-Knöpfe
		String[][] btn = {{"mods", "Features"}, {"hud", "HUD"}, {"cosmetics", "Cosmetics"}, {"info", "Info"}};
		View[] to = {View.FEATURES, View.HUD, View.CUSTOMIZER, View.INFO};
		int s = 30, gap = 8, row = btn.length * s + (btn.length - 1) * gap, ix = cx - row / 2, iy = by + bh + 10;
		for (int i = 0; i < btn.length; i++) {
			int x = ix + i * (s + gap);
			boolean hov = in(mx, my, x, iy, s, s);
			float t = ease("ib" + i, hov, 12);
			int lift = (int) (t * 2);
			Gfx.round(g, x, iy - lift, x + s, iy + s - lift, 8, Gfx.mix(0xE0241538, 0xF0352055, t), Gfx.mix(0xE0120A1F, 0xF01C1030, t));
			Gfx.border(g, x, iy - lift, x + s, iy + s - lift, 8, Gfx.mix(LINE, accent, t));
			if (t > 0.05f) Gfx.glow(g, x, iy - lift, x + s, iy + s - lift, 8, accent, t * 0.5f);
			Gfx.icon(g, btn[i][0], x + 7, iy + 7 - lift, 16, Gfx.mix(WHITE, accent, t));
			if (t > 0.05f) {
				int lw2 = font.width(btn[i][1]);
				g.text(font, btn[i][1], x + s / 2 - lw2 / 2, iy + s + 5, Gfx.alpha(WHITE, t), true);
			}
			View v = to[i];
			hits.add(new Hit(x, iy, x + s, iy + s, () -> go(v)));
		}
		String hint = "Rechts-Shift öffnet und schließt das Menü";
		Gfx.text(g, font, hint, cx - font.width(hint) * 0.7f / 2f, height - 12, 0.7f, Gfx.alpha(WHITE, 0.45f), false);
	}

	private void panel(GuiGraphicsExtractor g, int mx, int my) {
		SoulConfig c = SoulConfig.get();
		int accent = c.accentColor(), accent2 = c.accentColor2();
		float o = open();
		int side = 44, gap = 6;
		int pw = Math.min(400, width - side - gap - 20), ph = Math.min(258, height - 16);
		int x0 = (width - pw - side - gap) / 2, y0 = (height - ph) / 2 + (int) ((1 - o) * 12);
		int px = x0 + side + gap;

		// ---- Seitenleiste
		Gfx.shadow(g, x0, y0, x0 + side, y0 + ph, 10);
		Gfx.round(g, x0, y0, x0 + side, y0 + ph, 10, SIDE_TOP, SIDE_BOTTOM);
		Gfx.border(g, x0, y0, x0 + side, y0 + ph, 10, LINE);
		float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 700.0));
		Gfx.glow(g, x0 + 15, y0 + 11, x0 + side - 15, y0 + 25, 7, accent, 0.25f + 0.25f * pulse);
		Gfx.text(g, font, SoulBadge.GLYPH, x0 + side / 2f - font.width(SoulBadge.GLYPH) * 1.8f / 2f, y0 + 7, 1.8f, WHITE, false);
		hits.add(new Hit(x0, y0, x0 + side, y0 + 30, () -> go(View.SPLASH)));
		g.fill(x0 + 10, y0 + 34, x0 + side - 10, y0 + 35, LINE);
		String[][] nav = {{"mods", "MODS"}, {"hud", "HUD"}, {"cosmetics", "COSMETICS"}, {"info", "INFO"}};
		View[] to = {View.FEATURES, View.HUD, View.CUSTOMIZER, View.INFO};
		for (int i = 0; i < nav.length; i++) {
			int ny = y0 + 42 + i * 40;
			boolean active = view == to[i] || (i == 0 && view == View.INSTALLED);
			float t = ease("nav" + i, active || in(mx, my, x0, ny, side, 34), 12);
			if (active) {
				Gfx.round(g, x0 + 5, ny, x0 + side - 5, ny + 34, 8, Gfx.alpha(accent, 0.30f), Gfx.alpha(accent2, 0.20f));
				Gfx.border(g, x0 + 5, ny, x0 + side - 5, ny + 34, 8, Gfx.alpha(accent, 0.55f));
				Gfx.round(g, x0 + 1, ny + 8, x0 + 3, ny + 26, 1, accent);
			}
			Gfx.icon(g, nav[i][0], x0 + side / 2 - 7, ny + 4, 14, Gfx.mix(MUTED, active ? WHITE : accent, t));
			String lab = nav[i][1];
			Gfx.text(g, font, lab, x0 + side / 2f - font.width(lab) * 0.55f / 2f, ny + 23, 0.55f, active ? WHITE : MUTED, false);
			View v = to[i];
			hits.add(new Hit(x0, ny, x0 + side, ny + 34, () -> go(v)));
		}

		// ---- Hauptfenster
		Gfx.shadow(g, px, y0, px + pw, y0 + ph, 10);
		Gfx.round(g, px, y0, px + pw, y0 + ph, 10, BG_TOP, BG_BOTTOM);
		Gfx.border(g, px, y0, px + pw, y0 + ph, 10, LINE);
		g.fillGradient(px + 10, y0, px + pw - 10, y0 + 1, accent, accent);
		Gfx.round(g, px + pw / 2 - 40, y0 - 1, px + pw / 2 + 40, y0 + 1, 1, Gfx.alpha(accent, 0.9f));

		// Kopf: Titel + Reiter
		String title = switch (view) {
			case FEATURES, INSTALLED -> "Mods";
			case HUD -> "HUD";
			case CUSTOMIZER -> "Cosmetics";
			default -> "Info";
		};
		Gfx.text(g, font, title, px + 12, y0 + 10, 1.35f, WHITE, true);
		int tx = px + 14 + (int) (font.width(title) * 1.35f) + 10;
		if (view == View.FEATURES || view == View.INSTALLED) {
			tx = tab(g, mx, my, tx, y0 + 9, "FEATURES", view == View.FEATURES, accent, () -> go(View.FEATURES));
			tab(g, mx, my, tx, y0 + 9, "INSTALLIERT (" + mods.size() + ")", view == View.INSTALLED, accent, () -> go(View.INSTALLED));
			// Suche
			int sw = 104, sx = px + pw - sw - 10, sy = y0 + 8;
			float f = ease("search", searchFocused, 14);
			Gfx.round(g, sx, sy, sx + sw, sy + 16, 8, 0xA0000000);
			Gfx.border(g, sx, sy, sx + sw, sy + 16, 8, Gfx.mix(LINE, accent, f));
			Gfx.icon(g, "search", sx + 5, sy + 4, 8, Gfx.mix(MUTED, accent, f));
			boolean blink = searchFocused && (System.currentTimeMillis() / 450) % 2 == 0;
			String shown = search.isEmpty() && !searchFocused ? "Suchen…" : font.plainSubstrByWidth(search, sw - 26, true) + (blink ? "|" : "");
			g.text(font, shown, sx + 16, sy + 4, search.isEmpty() && !searchFocused ? DIM : WHITE, false);
			hits.add(new Hit(sx, sy, sx + sw, sy + 16, () -> searchFocused = true));
		}
		g.fill(px + 10, y0 + 30, px + pw - 10, y0 + 31, LINE);

		// Kategorien (nur Features)
		int top = y0 + 36;
		if (view == View.FEATURES) {
			int cxp = px + 12;
			for (String k : CATS) {
				boolean act = cat.equals(k);
				int w = font.width(k) + 14;
				float t = ease("cat" + k, act || in(mx, my, cxp, top, w, 14), 14);
				if (act) {
					Gfx.round(g, cxp, top, cxp + w, top + 14, 7, accent, accent2);
				} else {
					Gfx.round(g, cxp, top, cxp + w, top + 14, 7, Gfx.mix(0x14FFFFFF, 0x30FFFFFF, t));
					Gfx.border(g, cxp, top, cxp + w, top + 14, 7, Gfx.mix(LINE, accent, t));
				}
				g.text(font, k, cxp + 7, top + 3, act ? 0xFF100818 : WHITE, false);
				String kk = k;
				hits.add(new Hit(cxp, top, cxp + w, top + 14, () -> { cat = kk; scrollTarget = 0; }));
				cxp += w + 5;
			}
			int on = (int) features.stream().filter(f -> f.get().get()).count();
			String cnt = on + " von " + features.size() + " aktiv";
			Gfx.text(g, font, cnt, px + pw - 12 - font.width(cnt) * 0.7f, top + 4, 0.7f, MUTED, false);
			top += 20;
		}

		// Inhalt
		contentTop = top;
		contentBottom = y0 + ph - 20;
		int cx0 = px + 12, cw = pw - 24;
		g.enableScissor(px + 1, contentTop, px + pw - 1, contentBottom);
		int startY = contentTop + 2 - (int) Math.round(scroll);
		int endY = switch (view) {
			case FEATURES -> features(g, mx, my, cx0, startY, cw, accent, accent2);
			case INSTALLED -> installed(g, mx, my, cx0, startY, cw, accent);
			case HUD -> hud(g, mx, my, cx0, startY, cw, accent, accent2);
			case CUSTOMIZER -> customizer(g, cx0, startY, cw, accent);
			default -> info(g, mx, my, cx0, startY, cw, accent, accent2);
		};
		g.disableScissor();
		// Weiche Kanten oben/unten
		g.fillGradient(px + 1, contentTop, px + pw - 1, contentTop + 6, 0xC0140B22, 0x00140B22);
		g.fillGradient(px + 1, contentBottom - 8, px + pw - 1, contentBottom, 0x000C0716, 0xE00C0716);
		contentMaxScroll = Math.max(0, endY + (int) Math.round(scroll) - contentBottom + 6);
		if (scrollTarget > contentMaxScroll) scrollTarget = contentMaxScroll;
		if (contentMaxScroll > 0) {
			int track = contentBottom - contentTop;
			int barH = Math.max(18, track * track / (track + contentMaxScroll));
			int barY = contentTop + (int) ((track - barH) * (scroll / contentMaxScroll));
			Gfx.round(g, px + pw - 5, barY, px + pw - 3, barY + barH, 1, accent, accent2);
		}

		// Fuß
		int online = SoulBadge.onlineCount();
		String ol = online + (online == 1 ? " SOULSTEAL-SPIELER ONLINE" : " SOULSTEAL-SPIELER ONLINE");
		float ow = font.width(ol) * 0.6f;
		g.fill(px + 10, y0 + ph - 18, px + pw - 10, y0 + ph - 17, LINE);
		float blink = (float) (0.6 + 0.4 * Math.sin(System.currentTimeMillis() / 400.0));
		Gfx.round(g, (int) (px + pw - 14 - ow - 7), y0 + ph - 11, (int) (px + pw - 14 - ow - 2), y0 + ph - 6, 2, Gfx.alpha(0xFF3DDC84, blink));
		Gfx.text(g, font, ol, px + pw - 12 - ow, y0 + ph - 11, 0.6f, MUTED, false);
		Gfx.text(g, font, "SOULSTEAL CLIENT  ·  v" + SoulBadge.version(), px + 12, y0 + ph - 11, 0.6f, DIM, false);
	}

	private int tab(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, boolean active, int accent, Runnable r) {
		int w = font.width(label) + 12;
		float t = ease("tab" + label, active || in(mx, my, x, y, w, 15), 14);
		if (active) {
			Gfx.round(g, x, y, x + w, y + 15, 7, Gfx.alpha(accent, 0.25f));
			Gfx.border(g, x, y, x + w, y + 15, 7, Gfx.alpha(accent, 0.8f));
		}
		g.text(font, label, x + 6, y + 4, Gfx.mix(MUTED, WHITE, t), false);
		hits.add(new Hit(x, y, x + w, y + 15, r));
		return x + w + 4;
	}

	private int features(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent, int accent2) {
		String q = search.toLowerCase(Locale.ROOT).trim();
		int cols = 2, gap = 6, colW = (w - gap) / cols, cardH = 44;
		int i = 0;
		for (Feature f : features) {
			if (!cat.equals("ALLE") && !cat.equals(f.cat())) continue;
			if (!q.isEmpty() && !(f.name() + " " + f.desc()).toLowerCase(Locale.ROOT).contains(q)) continue;
			int cx = x + (i % cols) * (colW + gap), cy = y + (i / cols) * (cardH + gap);
			i++;
			if (cy + cardH < contentTop - 4 || cy > contentBottom + 4) continue;
			boolean on = f.get().get();
			boolean hov = visible(my) && in(mx, my, cx, cy, colW, cardH);
			float h = ease("h" + f.id(), hov, 14), t = ease("t" + f.id(), on, 12);
			int lift = (int) (h * 1.5f);
			int cy2 = cy - lift;
			if (t > 0.05f) Gfx.glow(g, cx, cy2, cx + colW, cy2 + cardH, 8, accent, t * 0.28f + h * 0.2f);
			Gfx.round(g, cx, cy2, cx + colW, cy2 + cardH, 8, Gfx.mix(CARD_TOP, CARD_HI_TOP, h), Gfx.mix(CARD_BOTTOM, CARD_HI_BOTTOM, h));
			Gfx.border(g, cx, cy2, cx + colW, cy2 + cardH, 8, Gfx.mix(Gfx.mix(LINE, Gfx.alpha(accent, 0.55f), t), accent, h));
			// Icon-Kachel
			int ib = 24, ix = cx + 8, iy = cy2 + (cardH - ib) / 2;
			Gfx.round(g, ix, iy, ix + ib, iy + ib, 7, Gfx.mix(0x22FFFFFF, Gfx.alpha(accent, 0.9f), t), Gfx.mix(0x18FFFFFF, Gfx.alpha(accent2, 0.9f), t));
			if (f.id().equals("badge")) Gfx.text(g, font, SoulBadge.GLYPH, ix + 4, iy + 3, 1.6f, WHITE, false);
			else Gfx.icon(g, f.icon(), ix + 4, iy + 4, 16, Gfx.mix(MUTED, WHITE, t));
			// Texte
			int tx = ix + ib + 8;
			Gfx.text(g, font, f.cat(), tx, cy2 + 7, 0.55f, Gfx.mix(DIM, accent, t), false);
			g.text(font, font.plainSubstrByWidth(f.name(), colW - (tx - cx) - 34, false), tx, cy2 + 13, WHITE, true);
			wrap(g, f.desc(), tx, cy2 + 25, colW - (tx - cx) - 34, 0.62f, MUTED);
			Gfx.toggle(g, cx + colW - 30, cy2 + cardH / 2 - 6, t, accent, accent2);
			hits.add(new Hit(cx, Math.max(cy, contentTop), cx + colW, Math.min(cy + cardH, contentBottom), () -> {
				f.set().accept(!f.get().get());
				SoulConfig.get().save();
			}));
		}
		if (i == 0) g.centeredText(font, "Nichts gefunden", x + w / 2, y + 20, MUTED);
		return y + ((i + cols - 1) / cols) * (cardH + gap);
	}

	private int installed(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent) {
		String q = search.toLowerCase(Locale.ROOT).trim();
		int cols = 2, gap = 5, colW = (w - gap) / cols, rowH = 26, i = 0;
		for (ModMetadata md : mods) {
			if (!q.isEmpty() && !(md.getName() + " " + md.getId()).toLowerCase(Locale.ROOT).contains(q)) continue;
			int cx = x + (i % cols) * (colW + gap), cy = y + (i / cols) * (rowH + gap);
			i++;
			if (cy + rowH < contentTop - 4 || cy > contentBottom + 4) continue;
			boolean special = md.getId().contains("veleyo") || md.getId().equals("soulsteal_badge");
			boolean hov = visible(my) && in(mx, my, cx, cy, colW, rowH);
			float h = ease("m" + md.getId(), hov, 14);
			Gfx.round(g, cx, cy, cx + colW, cy + rowH, 7, Gfx.mix(CARD_TOP, CARD_HI_TOP, h), Gfx.mix(CARD_BOTTOM, CARD_HI_BOTTOM, h));
			Gfx.border(g, cx, cy, cx + colW, cy + rowH, 7, special ? Gfx.alpha(accent, 0.6f) : Gfx.mix(LINE, accent, h));
			String letter = md.getName().isEmpty() ? "?" : md.getName().substring(0, 1).toUpperCase(Locale.ROOT);
			Gfx.round(g, cx + 5, cy + 5, cx + 21, cy + 21, 5, special ? accent : 0x40FFFFFF, special ? SoulConfig.get().accentColor2() : 0x20FFFFFF);
			g.centeredText(font, letter, cx + 13, cy + 9, special ? 0xFF100818 : WHITE);
			g.text(font, font.plainSubstrByWidth(md.getName(), colW - 34, false), cx + 26, cy + 4, special ? accent : WHITE, true);
			String sub = "v" + md.getVersion().getFriendlyString().replaceAll("\\+.*$", "") + (md.getId().contains("veleyo") ? "  ·  Taste J" : "");
			Gfx.text(g, font, font.plainSubstrByWidth(sub, (int) ((colW - 34) / 0.62f), false), cx + 26, cy + 15, 0.62f, MUTED, false);
		}
		return y + ((i + cols - 1) / cols) * (rowH + gap);
	}

	private int hud(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent, int accent2) {
		SoulConfig c = SoulConfig.get();
		y = option(g, mx, my, x, y, w, "hud", "Seite der Anzeigen", c.hudSide == 1 ? "Rechts" : "Links", accent, () -> c.hudSide = 1 - c.hudSide);
		y = option(g, mx, my, x, y, w, "cosmetics", "Farbe", c.accentName(), accent, () -> c.accent = (c.accent + 1) % 4);
		y += 4;
		Gfx.text(g, font, "VORSCHAU", x, y, 0.65f, MUTED, false);
		y += 8;
		int ph = 64;
		Gfx.round(g, x, y, x + w, y + ph, 8, 0x8020304A, 0x80101820);
		Gfx.border(g, x, y, x + w, y + ph, 8, LINE);
		String[][] demo = {{"FPS", "240"}, {"XYZ", "12 64 -30"}, {"Blick", "Norden"}};
		int yy = y + 6;
		for (String[] d : demo) {
			int dw = font.width(d[0]) + font.width(d[1]) + 16;
			int dx = c.hudSide == 1 ? x + w - dw - 6 : x + 6;
			SoulHud.pill(g, font, dx, yy, d[0], d[1], c);
			yy += 17;
		}
		y += ph + 8;
		wrap(g, "Welche Anzeigen du siehst, stellst du bei MODS → HUD ein. Die Farbe gilt auch für dieses Menü.", x, y, w, 0.7f, MUTED);
		return y + 16;
	}

	private int customizer(GuiGraphicsExtractor g, int x, int y, int w, int accent) {
		boolean has = FabricLoader.getInstance().getAllMods().stream().anyMatch(m -> m.getMetadata().getId().contains("veleyo"));
		int bh = 54;
		Gfx.round(g, x, y, x + w, y + bh, 9, Gfx.alpha(accent, 0.35f), Gfx.alpha(SoulConfig.get().accentColor2(), 0.25f));
		Gfx.border(g, x, y, x + w, y + bh, 9, Gfx.alpha(accent, 0.7f));
		Gfx.icon(g, "cosmetics", x + 10, y + 11, 32, WHITE);
		Gfx.text(g, font, "Veleyos Customizer", x + 50, y + 12, 1.2f, WHITE, true);
		Gfx.text(g, font, has ? "Drück im Spiel J für das Menü und R für das Emote-Rad." : "Starte ein SoulSteal-Profil – der Client lädt ihn automatisch.", x + 50, y + 28, 0.7f, WHITE, false);
		y += bh + 10;
		String[][] list = {{"cosmetics", "32 Neon-Cosmetics", "Hüte, Trails, Auras und die Spark-Krone"}, {"sprint", "36 Emotes", "Emote-Rad mit der Taste R"}, {"fire", "28 Glow-Kill-Effects", "Mit eigenen Farben und epischen Sounds"}, {"clock", "Spotify & 12 Themes", "Dein Song im Bild und viele Looks"}};
		int colW = (w - 6) / 2, i = 0;
		for (String[] it : list) {
			int cx = x + (i % 2) * (colW + 6), cy = y + (i / 2) * 36;
			Gfx.round(g, cx, cy, cx + colW, cy + 30, 7, CARD_TOP, CARD_BOTTOM);
			Gfx.border(g, cx, cy, cx + colW, cy + 30, 7, LINE);
			Gfx.icon(g, it[0], cx + 7, cy + 7, 16, accent);
			g.text(font, it[1], cx + 29, cy + 6, WHITE, true);
			Gfx.text(g, font, font.plainSubstrByWidth(it[2], (int) ((colW - 34) / 0.62f), false), cx + 29, cy + 18, 0.62f, MUTED, false);
			i++;
		}
		return y + 2 * 36;
	}

	private int info(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent, int accent2) {
		int bh = 58;
		Gfx.round(g, x, y, x + w, y + bh, 9, Gfx.alpha(accent, 0.30f), Gfx.alpha(accent2, 0.25f));
		Gfx.border(g, x, y, x + w, y + bh, 9, Gfx.alpha(accent, 0.7f));
		Gfx.text(g, font, SoulBadge.GLYPH, x + 10, y + 9, 4f, WHITE, false);
		Gfx.text(g, font, "SOULSTEAL CLIENT", x + 54, y + 12, 1.5f, WHITE, true);
		Gfx.text(g, font, "Version " + SoulBadge.version() + "  ·  Owner: Ve4leyo_", x + 54, y + 30, 0.75f, WHITE, false);
		Gfx.text(g, font, "Steal their souls. Not your FPS.", x + 54, y + 41, 0.75f, Gfx.alpha(WHITE, 0.7f), false);
		y += bh + 10;
		String[][] keys = {{"R-SHIFT", "Dieses Menü öffnen und schließen"}, {"C", "Zoom (gedrückt halten)"}, {"J", "Veleyos Customizer"}, {"R", "Emote-Rad"}};
		for (String[] k : keys) {
			int kw = font.width(k[0]) + 10;
			Gfx.round(g, x, y, x + kw, y + 13, 4, 0x50FFFFFF, 0x30FFFFFF);
			Gfx.border(g, x, y, x + kw, y + 13, 4, Gfx.alpha(accent, 0.6f));
			g.text(font, k[0], x + 5, y + 3, WHITE, false);
			g.text(font, k[1], x + kw + 8, y + 3, MUTED, false);
			y += 17;
		}
		y += 6;
		int bx = button(g, mx, my, x, y, "Website", WEBSITE, accent, accent2);
		button(g, mx, my, bx + 6, y, "Discord", DISCORD, accent, accent2);
		return y + 26;
	}

	// ============================================================ Bausteine

	private int option(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, String icon, String label, String value, int accent, Runnable action) {
		boolean hov = visible(my) && in(mx, my, x, y, w, 24);
		float h = ease("o" + label, hov, 14);
		Gfx.round(g, x, y, x + w, y + 24, 8, Gfx.mix(CARD_TOP, CARD_HI_TOP, h), Gfx.mix(CARD_BOTTOM, CARD_HI_BOTTOM, h));
		Gfx.border(g, x, y, x + w, y + 24, 8, Gfx.mix(LINE, accent, h));
		Gfx.icon(g, icon, x + 8, y + 6, 12, accent);
		g.text(font, label, x + 26, y + 8, WHITE, true);
		String v = "‹  " + value + "  ›";
		int vw = font.width(v) + 12;
		Gfx.round(g, x + w - vw - 6, y + 5, x + w - 6, y + 19, 7, Gfx.alpha(accent, 0.25f));
		g.text(font, v, x + w - vw, y + 8, accent, false);
		hits.add(new Hit(x, Math.max(y, contentTop), x + w, Math.min(y + 24, contentBottom), () -> {
			action.run();
			SoulConfig.get().save();
		}));
		return y + 28;
	}

	private int button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, String url, int accent, int accent2) {
		int bw = font.width(label) + 24;
		boolean hov = visible(my) && in(mx, my, x, y, bw, 20);
		float h = ease("b" + label, hov, 14);
		Gfx.glow(g, x, y, x + bw, y + 20, 10, accent, 0.2f + 0.4f * h);
		Gfx.round(g, x, y, x + bw, y + 20, 10, Gfx.mix(0xF0241538, accent, 0.6f + 0.4f * h), Gfx.mix(0xF0120A1F, accent2, 0.6f + 0.4f * h));
		g.text(font, label, x + 12, y + 6, WHITE, true);
		hits.add(new Hit(x, y, x + bw, y + 20, () -> Util.getPlatform().openUri(url)));
		return x + bw;
	}

	private void wrap(GuiGraphicsExtractor g, String text, int x, int y, int w, float s, int color) {
		int maxW = (int) (w / s);
		StringBuilder line = new StringBuilder();
		int row = 0;
		for (String word : text.split(" ")) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (font.width(test) > maxW && !line.isEmpty()) {
				Gfx.text(g, font, line.toString(), x, y + row * 10 * s, s, color, false);
				if (++row >= 2) return;
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(test);
			}
		}
		if (!line.isEmpty()) Gfx.text(g, font, font.plainSubstrByWidth(line.toString(), maxW, false), x, y + row * 10 * s, s, color, false);
	}

	private boolean visible(int y) {
		return y >= contentTop && y < contentBottom;
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void go(View v) {
		view = v;
		scroll = scrollTarget = 0;
		searchFocused = false;
	}

	// ============================================================ Eingaben

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			boolean wasSearch = searchFocused;
			searchFocused = false;
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit h = hits.get(i);
				if (h.contains(event.x(), event.y())) {
					h.action().run();
					return true;
				}
			}
			if (wasSearch) return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (view != View.SPLASH) {
			scrollTarget = Math.max(0, Math.min(contentMaxScroll, scrollTarget - scrollY * 24));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == 344) {
			onClose();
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
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (searchFocused && event.isAllowedChatCharacter() && search.length() < 32) {
			search += event.codepointAsString();
			scrollTarget = 0;
			if (view != View.FEATURES && view != View.INSTALLED) go(View.FEATURES);
			return true;
		}
		return super.charTyped(event);
	}
}
