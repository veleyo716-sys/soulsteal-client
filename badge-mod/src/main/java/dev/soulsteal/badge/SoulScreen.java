package dev.soulsteal.badge;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Das SoulSteal-Menü (Rechts-Shift): erst der Startbildschirm, dann das Mod-Menü. */
public class SoulScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF, MUTED = 0xFF9D8FB8, DARK = 0xF0100818, CARD = 0xE01A0F2A, CARD_HI = 0xF0281844, LINE = 0x40C896FF;
	private static final int RED = 0xFFFF1F4B, VIOLET = 0xFFB026FF;
	private static final String WEBSITE = "https://veleyo716-sys.github.io/soulsteal-client";
	private static final String DISCORD = "https://discord.gg/Yb98efsHp";

	private enum View { SPLASH, MODS, HUD, CUSTOMIZER, INFO }

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
		boolean contains(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
	}

	private record Feature(String name, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {}

	private View view;
	private final List<Hit> hits = new ArrayList<>();
	private final List<Feature> features = new ArrayList<>();
	private final List<ModMetadata> mods = new ArrayList<>();
	private String search = "";
	private boolean searchFocused = false;
	private double scroll = 0;
	private int contentMaxScroll = 0;
	private int contentTop, contentBottom;
	private final long openedAt = System.currentTimeMillis();

	public SoulScreen() {
		this(View.SPLASH);
	}

	private SoulScreen(View view) {
		super(Component.literal("SoulSteal"));
		this.view = view;
		SoulConfig c = SoulConfig.get();
		features.add(new Feature("Seelen-Laterne", "Laterne neben deinem Namen und bei allen SoulSteal-Spielern.", () -> c.badge, v -> c.badge = v));
		features.add(new Feature("FPS-Anzeige", "Zeigt deine Bilder pro Sekunde oben im Bild.", () -> c.fps, v -> c.fps = v));
		features.add(new Feature("Koordinaten", "Zeigt X, Y und Z deiner Position.", () -> c.coords, v -> c.coords = v));
		features.add(new Feature("Blickrichtung", "Zeigt, ob du nach Norden, Süden, Osten oder Westen schaust.", () -> c.direction, v -> c.direction = v));
		features.add(new Feature("Uhrzeit", "Echte Uhrzeit, damit du nicht zu lange zockst.", () -> c.clock, v -> c.clock = v));
		features.add(new Feature("Ping", "Deine Verbindung zum Server in Millisekunden.", () -> c.ping, v -> c.ping = v));
		features.add(new Feature("Tastenanzeige", "W, A, S, D, Maus und Leertaste – perfekt für Videos.", () -> c.keystrokes, v -> c.keystrokes = v));
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			ModMetadata md = m.getMetadata();
			if ("builtin".equals(md.getType()) || md.getId().startsWith("fabric-") && !md.getId().equals("fabric-api")) continue;
			if (md.getId().equals("java") || md.getId().equals("minecraft") || md.getId().equals("fabricloader") || md.getId().equals("mixinextras")) continue;
			mods.add(md);
		}
		mods.sort(Comparator.comparing(md -> md.getName().toLowerCase(Locale.ROOT)));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ------------------------------------------------------------ Zeichnen

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		hits.clear();
		if (view == View.SPLASH) splash(g, mouseX, mouseY);
		else panel(g, mouseX, mouseY);
	}

	private float anim() {
		return Math.min(1f, (System.currentTimeMillis() - openedAt) / 220f);
	}

	private void splash(GuiGraphicsExtractor g, int mx, int my) {
		int accent = SoulConfig.get().accentColor();
		int cx = width / 2, cy = height / 2 - 10 + (int) ((1 - anim()) * 12);
		// Titel: Laterne + SOULSTEAL CLIENT
		float s = 2.6f;
		String soul = "SOULSTEAL", client = "CLIENT";
		int wSoul = (int) (font.width(soul) * s), wClient = (int) (font.width(client) * s), wLantern = (int) (font.width(SoulBadge.GLYPH) * s * 1.3f);
		int total = wSoul + wLantern + wClient + 16;
		int x = cx - total / 2, y = cy - 34;
		scaled(g, soul, x, y, s, WHITE);
		scaled(g, SoulBadge.GLYPH, x + wSoul + 8, y - 4, s * 1.3f, WHITE);
		scaled(g, client, x + wSoul + wLantern + 16, y, s, accent);

		// MOD MENU
		int bw = 200, bh = 20, bx = cx - bw / 2, by = cy + 2;
		boolean hov = in(mx, my, bx, by, bw, bh);
		g.fill(bx, by, bx + bw, by + bh, hov ? CARD_HI : DARK);
		g.fill(bx, by + bh - 1, bx + bw, by + bh, accent);
		g.centeredText(font, "MOD MENU", cx, by + 6, WHITE);
		hits.add(new Hit(bx, by, bx + bw, by + bh, () -> go(View.MODS)));

		// Symbole darunter
		String[][] icons = {{"☰", "Mods"}, {"▦", "HUD"}, {"✦", "Customizer"}, {"ⓘ", "Info"}};
		View[] targets = {View.MODS, View.HUD, View.CUSTOMIZER, View.INFO};
		int is = 24, gap = 6, row = icons.length * is + (icons.length - 1) * gap;
		int ix = cx - row / 2, iy = by + bh + 8;
		for (int i = 0; i < icons.length; i++) {
			int bx2 = ix + i * (is + gap);
			boolean h = in(mx, my, bx2, iy, is, is);
			g.fill(bx2, iy, bx2 + is, iy + is, h ? CARD_HI : DARK);
			if (h) g.outline(bx2, iy, is, is, accent);
			scaled(g, icons[i][0], bx2 + (is - (int) (font.width(icons[i][0]) * 1.5f)) / 2, iy + 6, 1.5f, h ? accent : WHITE);
			if (h) g.centeredText(font, icons[i][1], bx2 + is / 2, iy + is + 4, MUTED);
			View t = targets[i];
			hits.add(new Hit(bx2, iy, bx2 + is, iy + is, () -> go(t)));
		}
		g.centeredText(font, "Rechts-Shift öffnet und schließt dieses Menü", cx, height - 14, 0x80FFFFFF);
	}

	private void panel(GuiGraphicsExtractor g, int mx, int my) {
		SoulConfig c = SoulConfig.get();
		int accent = c.accentColor();
		int pw = Math.min(380, width - 20), ph = Math.min(250, height - 20);
		int side = 38;
		int x0 = (width - pw - side - 4) / 2, y0 = (height - ph) / 2 + (int) ((1 - anim()) * 10);
		int px = x0 + side + 4;

		// Seitenleiste
		g.fill(x0, y0, x0 + side, y0 + ph, DARK);
		g.outline(x0, y0, side, ph, LINE);
		scaled(g, SoulBadge.GLYPH, x0 + 10, y0 + 6, 1.8f, WHITE);
		hits.add(new Hit(x0, y0, x0 + side, y0 + 24, () -> go(View.SPLASH)));
		String[][] nav = {{"☰", "MODS"}, {"▦", "HUD"}, {"✦", "COSM."}, {"ⓘ", "INFO"}};
		View[] targets = {View.MODS, View.HUD, View.CUSTOMIZER, View.INFO};
		for (int i = 0; i < nav.length; i++) {
			int ny = y0 + 30 + i * 34;
			boolean active = view == targets[i];
			boolean h = in(mx, my, x0, ny, side, 30);
			if (active) g.fill(x0 + 3, ny, x0 + side - 3, ny + 30, 0x30FFFFFF);
			if (active) g.fill(x0, ny + 4, x0 + 2, ny + 26, accent);
			scaled(g, nav[i][0], x0 + (side - (int) (font.width(nav[i][0]) * 1.4f)) / 2, ny + 4, 1.4f, active || h ? accent : WHITE);
			scaled(g, nav[i][1], x0 + (side - (int) (font.width(nav[i][1]) * 0.6f)) / 2, ny + 21, 0.6f, active ? WHITE : MUTED);
			View t = targets[i];
			hits.add(new Hit(x0, ny, x0 + side, ny + 30, () -> go(t)));
		}

		// Hauptfenster
		g.fill(px, y0, px + pw, y0 + ph, DARK);
		g.outline(px, y0, pw, ph, LINE);
		g.fill(px, y0, px + pw, y0 + 1, accent);

		// Kopfzeile mit Reitern
		String[] tabs = {"MODS", "HUD", "INFO"};
		View[] tabViews = {View.MODS, View.HUD, View.INFO};
		int tx = px + 8;
		for (int i = 0; i < tabs.length; i++) {
			int tw = font.width(tabs[i]) + 14;
			boolean active = view == tabViews[i];
			boolean h = in(mx, my, tx, y0 + 8, tw, 16);
			if (active) {
				g.fill(tx, y0 + 8, tx + tw, y0 + 24, 0x40FFFFFF);
				g.outline(tx, y0 + 8, tw, 16, accent);
			}
			g.text(font, tabs[i], tx + 7, y0 + 12, active ? WHITE : h ? accent : MUTED, false);
			View t = tabViews[i];
			hits.add(new Hit(tx, y0 + 8, tx + tw, y0 + 24, () -> go(t)));
			tx += tw + 6;
		}
		if (view == View.MODS) {
			int sw = 110, sx = px + pw - sw - 8, sy = y0 + 8;
			g.fill(sx, sy, sx + sw, sy + 16, 0xA0000000);
			g.outline(sx, sy, sw, 16, searchFocused ? accent : LINE);
			boolean blink = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0;
			String shown = search.isEmpty() && !searchFocused ? "Suchen…" : font.plainSubstrByWidth(search, sw - 12, true) + (blink ? "_" : "");
			g.text(font, shown, sx + 5, sy + 4, search.isEmpty() && !searchFocused ? MUTED : WHITE, false);
			hits.add(new Hit(sx, sy, sx + sw, sy + 16, () -> searchFocused = true));
		}
		g.fill(px + 1, y0 + 30, px + pw - 1, y0 + 31, LINE);

		// Inhalt (scrollbar)
		contentTop = y0 + 34;
		contentBottom = y0 + ph - 18;
		int cx0 = px + 8, cw = pw - 16;
		g.enableScissor(px + 1, contentTop, px + pw - 1, contentBottom);
		int startY = contentTop + 2 - (int) scroll;
		int endY = switch (view) {
			case MODS -> modsTab(g, mx, my, cx0, startY, cw, accent);
			case HUD -> hudTab(g, mx, my, cx0, startY, cw, accent);
			case CUSTOMIZER -> customizerTab(g, cx0, startY, cw, accent);
			default -> infoTab(g, mx, my, cx0, startY, cw, accent);
		};
		g.disableScissor();
		contentMaxScroll = Math.max(0, endY + (int) scroll - contentBottom + 4);
		if (contentMaxScroll > 0) {
			int trackH = contentBottom - contentTop;
			int barH = Math.max(16, trackH * trackH / (trackH + contentMaxScroll));
			int barY = contentTop + (int) ((trackH - barH) * (scroll / contentMaxScroll));
			g.fill(px + pw - 4, barY, px + pw - 2, barY + barH, accent);
		}

		// Fußzeile
		int online = SoulBadge.onlineCount();
		g.fill(px + 1, y0 + ph - 15, px + pw - 1, y0 + ph - 14, LINE);
		g.fill(px + pw - 10 - font.width(online + " SOULSTEAL-SPIELER ONLINE") * 3 / 4 - 8, y0 + ph - 10, px + pw - 10 - font.width(online + " SOULSTEAL-SPIELER ONLINE") * 3 / 4 - 4, y0 + ph - 6, 0xFF3DDC84);
		scaled(g, online + " SOULSTEAL-SPIELER ONLINE", px + pw - 8 - font.width(online + " SOULSTEAL-SPIELER ONLINE") * 3 / 4, y0 + ph - 11, 0.75f, MUTED);
		scaled(g, "SOULSTEAL CLIENT · v" + SoulBadge.version(), px + 8, y0 + ph - 11, 0.75f, MUTED);
	}

	private int modsTab(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent) {
		String q = search.toLowerCase(Locale.ROOT).trim();
		int colW = (w - 6) / 2, cardH = 40;
		section(g, "SOULSTEAL FEATURES", x, y, accent);
		y += 12;
		int i = 0;
		for (Feature f : features) {
			if (!q.isEmpty() && !f.name().toLowerCase(Locale.ROOT).contains(q) && !f.desc().toLowerCase(Locale.ROOT).contains(q)) continue;
			int cx = x + (i % 2) * (colW + 6), cy = y + (i / 2) * (cardH + 6);
			boolean on = f.get().get();
			boolean h = visible(my) && in(mx, my, cx, cy, colW, cardH);
			g.fill(cx, cy, cx + colW, cy + cardH, h ? CARD_HI : CARD);
			if (on) g.fill(cx, cy, cx + 2, cy + cardH, accent);
			g.outline(cx, cy, colW, cardH, h ? accent : LINE);
			scaled(g, "SOULSTEAL", cx + 6, cy + 4, 0.6f, accent);
			g.text(font, f.name().toUpperCase(Locale.ROOT), cx + 6, cy + 11, WHITE, false);
			wrap(g, f.desc(), cx + 6, cy + 23, colW - 44, 0.65f, MUTED);
			toggle(g, cx + colW - 30, cy + cardH / 2 - 6, on, accent);
			if (visible(cy) || visible(cy + cardH)) hits.add(new Hit(cx, Math.max(cy, contentTop), cx + colW, Math.min(cy + cardH, contentBottom), () -> {
				f.set().accept(!f.get().get());
				SoulConfig.get().save();
			}));
			i++;
		}
		y += ((i + 1) / 2) * (cardH + 6) + 6;

		List<ModMetadata> shown = new ArrayList<>();
		for (ModMetadata md : mods) {
			if (q.isEmpty() || md.getName().toLowerCase(Locale.ROOT).contains(q) || md.getId().contains(q)) shown.add(md);
		}
		section(g, "INSTALLIERTE MODS (" + shown.size() + ")", x, y, accent);
		y += 12;
		int rowH = 22;
		for (int k = 0; k < shown.size(); k++) {
			ModMetadata md = shown.get(k);
			int cx = x + (k % 2) * (colW + 6), cy = y + (k / 2) * (rowH + 4);
			g.fill(cx, cy, cx + colW, cy + rowH, CARD);
			g.outline(cx, cy, colW, rowH, LINE);
			boolean veleyo = md.getId().contains("veleyo");
			String name = font.plainSubstrByWidth(md.getName(), colW - 12, false);
			g.text(font, name, cx + 6, cy + 3, veleyo ? accent : WHITE, false);
			String sub = "v" + md.getVersion().getFriendlyString() + (veleyo ? " · Taste J" : "");
			scaled(g, font.plainSubstrByWidth(sub, (int) ((colW - 12) / 0.65f), false), cx + 6, cy + 13, 0.65f, MUTED);
		}
		return y + ((shown.size() + 1) / 2) * (rowH + 4);
	}

	private int hudTab(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent) {
		SoulConfig c = SoulConfig.get();
		section(g, "HUD-EINSTELLUNGEN", x, y, accent);
		y += 14;
		y = optionRow(g, mx, my, x, y, w, "Seite", c.hudSide == 1 ? "Rechts" : "Links", accent, () -> c.hudSide = 1 - c.hudSide);
		y = optionRow(g, mx, my, x, y, w, "Farbe", c.accentName(), accent, () -> c.accent = (c.accent + 1) % 3);
		y += 6;
		section(g, "VORSCHAU", x, y, accent);
		y += 14;
		g.fill(x, y, x + w, y + 60, 0x60000000);
		int bx = c.hudSide == 1 ? x + w - 80 : x + 4;
		String[] demo = {"FPS  240", "XYZ  12 64 -30"};
		int yy = y + 4;
		for (String d : demo) {
			int dw = font.width(d) + 10;
			int dx = c.hudSide == 1 ? x + w - dw - 4 : bx;
			g.fill(dx, yy, dx + dw, yy + 13, 0x90100818);
			g.fill(c.hudSide == 1 ? dx + dw - 2 : dx, yy, c.hudSide == 1 ? dx + dw : dx + 2, yy + 13, accent);
			String label = d.substring(0, d.indexOf("  "));
			g.text(font, label, dx + 5, yy + 3, accent, true);
			g.text(font, d.substring(d.indexOf("  ")), dx + 5 + font.width(label), yy + 3, WHITE, true);
			yy += 15;
		}
		y += 66;
		wrap(g, "Welche Anzeigen du siehst, stellst du im Reiter MODS ein.", x, y, w, 0.8f, MUTED);
		return y + 12;
	}

	private int customizerTab(GuiGraphicsExtractor g, int x, int y, int w, int accent) {
		section(g, "VELEYOS CUSTOMIZER", x, y, accent);
		y += 16;
		boolean has = FabricLoader.getInstance().getAllMods().stream().anyMatch(m -> m.getMetadata().getId().contains("veleyo"));
		scaled(g, "✦", x, y, 2.5f, accent);
		g.text(font, has ? "Cosmetics, Emotes & Kill Effects" : "Veleyos Customizer fehlt", x + 26, y + 2, WHITE, false);
		scaled(g, has ? "Drück im Spiel J für das Menü und R für das Emote-Rad." : "Starte ein SoulSteal-Profil – der Client lädt ihn automatisch.", x + 26, y + 14, 0.8f, MUTED);
		y += 34;
		String[] list = {"32 Neon-Cosmetics: Hüte, Trails, Auras, Spark-Krone", "36 Emotes – Emote-Rad mit R", "28 Glow-Kill-Effects mit eigenen Farben", "Spotify-Anzeige und 12 Themes"};
		for (String s : list) {
			g.fill(x, y + 3, x + 3, y + 6, accent);
			g.text(font, s, x + 8, y, WHITE, false);
			y += 13;
		}
		return y;
	}

	private int infoTab(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int accent) {
		scaled(g, SoulBadge.GLYPH, x, y + 2, 3.5f, WHITE);
		scaled(g, "SOULSTEAL CLIENT", x + 40, y + 4, 1.4f, WHITE);
		g.text(font, "Version " + SoulBadge.version() + " · Owner: Ve4leyo_", x + 40, y + 20, MUTED, false);
		y += 42;
		String[] lines = {"Rechts-Shift: dieses Menü öffnen und schließen", "J: Veleyos Customizer · R: Emote-Rad", "Die Seelen-Laterne zeigt dir, wer auch SoulSteal spielt."};
		for (String s : lines) {
			g.fill(x, y + 3, x + 3, y + 6, accent);
			g.text(font, s, x + 8, y, WHITE, false);
			y += 13;
		}
		y += 8;
		y = linkButton(g, mx, my, x, y, "Website öffnen", WEBSITE, accent);
		y = linkButton(g, mx, my, x + 110, y - 22, "Discord beitreten", DISCORD, accent);
		return y;
	}

	// ------------------------------------------------------------ Bausteine

	private int optionRow(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, String label, String value, int accent, Runnable action) {
		boolean h = visible(my) && in(mx, my, x, y, w, 20);
		g.fill(x, y, x + w, y + 20, h ? CARD_HI : CARD);
		g.outline(x, y, w, 20, h ? accent : LINE);
		g.text(font, label, x + 8, y + 6, WHITE, false);
		String v = "◀ " + value + " ▶";
		g.text(font, v, x + w - 8 - font.width(v), y + 6, accent, false);
		hits.add(new Hit(x, Math.max(y, contentTop), x + w, Math.min(y + 20, contentBottom), () -> {
			action.run();
			SoulConfig.get().save();
		}));
		return y + 24;
	}

	private int linkButton(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, String url, int accent) {
		int bw = font.width(label) + 20;
		boolean h = visible(my) && in(mx, my, x, y, bw, 18);
		g.fill(x, y, x + bw, y + 18, h ? accent : CARD);
		g.outline(x, y, bw, 18, accent);
		g.text(font, label, x + 10, y + 5, h ? 0xFF100818 : WHITE, false);
		hits.add(new Hit(x, y, x + bw, y + 18, () -> Util.getPlatform().openUri(url)));
		return y + 22;
	}

	private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, int accent) {
		g.fill(x, y, x + 22, y + 12, on ? accent : 0xFF3A3050);
		int k = on ? x + 12 : x + 2;
		g.fill(k, y + 2, k + 8, y + 10, WHITE);
	}

	private void section(GuiGraphicsExtractor g, String title, int x, int y, int accent) {
		g.fill(x, y + 2, x + 2, y + 8, accent);
		scaled(g, title, x + 6, y + 2, 0.75f, MUTED);
	}

	private void scaled(GuiGraphicsExtractor g, String text, int x, int y, float s, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s, s);
		g.text(font, text, 0, 0, color, false);
		g.pose().popMatrix();
	}

	private void wrap(GuiGraphicsExtractor g, String text, int x, int y, int w, float s, int color) {
		int maxW = (int) (w / s);
		String[] words = text.split(" ");
		StringBuilder line = new StringBuilder();
		int row = 0;
		for (String word : words) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (font.width(test) > maxW && !line.isEmpty()) {
				scaled(g, line.toString(), x, y + (int) (row * 10 * s), s, color);
				if (++row >= 2) return;
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(test);
			}
		}
		if (!line.isEmpty()) scaled(g, font.plainSubstrByWidth(line.toString(), maxW, false), x, y + (int) (row * 10 * s), s, color);
	}

	private boolean visible(int y) {
		return y >= contentTop && y < contentBottom;
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void go(View v) {
		view = v;
		scroll = 0;
		searchFocused = false;
	}

	// ------------------------------------------------------------ Eingaben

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
			scroll = Math.max(0, Math.min(contentMaxScroll, scroll - scrollY * 18));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == 344) { // Rechts-Shift schließt das Menü wieder
			onClose();
			return true;
		}
		if (searchFocused) {
			if (key == 259 && !search.isEmpty()) { // Backspace
				search = search.substring(0, search.length() - 1);
				scroll = 0;
				return true;
			}
			if (key == 256) { // Esc beendet nur die Suche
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
			scroll = 0;
			return true;
		}
		return super.charTyped(event);
	}
}
