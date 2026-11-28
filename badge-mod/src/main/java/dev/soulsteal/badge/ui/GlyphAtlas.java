package dev.soulsteal.badge.ui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Weiche Schrift (Poppins) für eine feste Pixelgröße – einmal gezeichnet, dann als Textur benutzt. */
public final class GlyphAtlas {
	public static final String CHARS = " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~"
			+ "ÄÖÜäöüß–—…‹›·•°×";

	public record Glyph(int u, int v, int w, int h, int xOff, int yOff, float adv) {}

	private static final String[] FILES = {"Poppins-Medium.ttf", "Poppins-Bold.ttf", "Poppins-Bold.ttf"};
	private static final Font[] BASE = new Font[3];
	private static final Map<String, GlyphAtlas> CACHE = new HashMap<>();
	private static int counter;

	public final Identifier id;
	public final int texW, texH, px;
	private final Map<Character, Glyph> glyphs = new HashMap<>();
	private final Font font;
	private final FontRenderContext frc = new FontRenderContext(null, true, true);

	public static synchronized GlyphAtlas get(int px, int style) {
		px = Math.max(4, Math.min(200, px));
		String key = style + ":" + px;
		GlyphAtlas a = CACHE.get(key);
		if (a == null) {
			a = new GlyphAtlas(px, style);
			CACHE.put(key, a);
		}
		return a;
	}

	static Font base(int style) {
		if (BASE[style] == null) {
			try (InputStream in = GlyphAtlas.class.getResourceAsStream("/assets/soulsteal_badge/fonts/" + FILES[style])) {
				BASE[style] = Font.createFont(Font.TRUETYPE_FONT, in);
			} catch (Exception e) {
				BASE[style] = new Font(Font.SANS_SERIF, style == 0 ? Font.PLAIN : Font.BOLD, 12);
			}
		}
		return BASE[style];
	}

	private GlyphAtlas(int px, int style) {
		this.px = px;
		this.font = base(style).deriveFont((float) px);
		// Platz berechnen
		int pad = 2, rowH = 0, x = pad, y = pad, maxW = 1024;
		Map<Character, Rectangle> bounds = new HashMap<>();
		Map<Character, int[]> pos = new HashMap<>();
		for (char ch : CHARS.toCharArray()) {
			GlyphVector gv = font.createGlyphVector(frc, String.valueOf(ch));
			Rectangle b = gv.getPixelBounds(frc, 0, 0);
			if (b.width <= 0 || b.height <= 0) b = new Rectangle(0, 0, 1, 1);
			if (x + b.width + pad > maxW) {
				x = pad;
				y += rowH + pad;
				rowH = 0;
			}
			bounds.put(ch, b);
			pos.put(ch, new int[]{x, y});
			x += b.width + pad;
			rowH = Math.max(rowH, b.height);
		}
		int h = Integer.highestOneBit(Math.max(16, y + rowH + pad) - 1) << 1;
		this.texW = maxW;
		this.texH = h;
		BufferedImage img = new BufferedImage(texW, texH, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setColor(java.awt.Color.WHITE);
		for (char ch : CHARS.toCharArray()) {
			GlyphVector gv = font.createGlyphVector(frc, String.valueOf(ch));
			Rectangle b = bounds.get(ch);
			int[] p = pos.get(ch);
			g.drawGlyphVector(gv, p[0] - b.x, p[1] - b.y);
			glyphs.put(ch, new Glyph(p[0], p[1], b.width, b.height, b.x, b.y, (float) gv.getGlyphMetrics(0).getAdvance()));
		}
		g.dispose();
		NativeImage ni = new NativeImage(texW, texH, true);
		for (int yy = 0; yy < texH; yy++) {
			for (int xx = 0; xx < texW; xx++) {
				int a = (img.getRGB(xx, yy) >>> 24) & 0xFF;
				ni.setPixel(xx, yy, (a << 24) | 0xFFFFFF);
			}
		}
		this.id = Identifier.fromNamespaceAndPath("soulsteal_badge", "dyn/glyphs_" + style + "_" + px + "_" + (counter++));
		DynamicTexture tex = new DynamicTexture(() -> "soulsteal glyphs " + px, ni);
		Minecraft.getInstance().getTextureManager().register(id, tex);
	}

	public Glyph glyph(char ch) {
		Glyph gl = glyphs.get(ch);
		return gl != null ? gl : glyphs.get('?');
	}

	public float width(String s) {
		float w = 0;
		for (int i = 0; i < s.length(); i++) w += glyph(s.charAt(i)).adv();
		return w;
	}
}
