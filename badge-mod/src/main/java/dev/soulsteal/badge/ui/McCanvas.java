package dev.soulsteal.badge.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.util.HashMap;
import java.util.Map;

/** Canvas für Minecraft: zeichnet in echten Bildschirm-Pixeln. */
public final class McCanvas implements Canvas {
	private static final Identifier LANTERN = Identifier.fromNamespaceAndPath("soulsteal_badge", "textures/font/lantern.png");
	private final GuiGraphicsExtractor g;
	private final float s;

	public McCanvas(GuiGraphicsExtractor g) {
		this.g = g;
		this.s = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
	}

	/** Vor dem Zeichnen aufrufen (wechselt auf Bildschirm-Pixel). */
	public McCanvas begin() {
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		return this;
	}

	public void end() {
		g.pose().popMatrix();
	}

	@Override
	public float scale() {
		return s;
	}

	@Override
	public void px(int x1, int y1, int x2, int y2, int argb) {
		if (x2 <= x1 || y2 <= y1 || (argb >>> 24) == 0) return;
		g.fill(x1, y1, x2, y2, argb);
	}

	@Override
	public void vgrad(int x1, int y1, int x2, int y2, int top, int bottom) {
		if (x2 <= x1 || y2 <= y1 || ((top | bottom) >>> 24) == 0) return;
		if (top == bottom) g.fill(x1, y1, x2, y2, top);
		else g.fillGradient(x1, y1, x2, y2, top, bottom);
	}

	private static final Map<String, Object[]> MASKS = new HashMap<>();
	private static int maskCounter;

	@Override
	public void mask(int kind, int r, int gl, int quad, int x, int y, int w, int h, int argb) {
		if (w <= 0 || h <= 0 || (argb >>> 24) == 0) return;
		String key = kind + ":" + r + ":" + gl + ":" + quad;
		Object[] m = MASKS.get(key);
		if (m == null) {
			int[] sz = Masks.size(kind, r, gl);
			float[] a = Masks.make(kind, r, gl, quad);
			NativeImage ni = new NativeImage(sz[0], sz[1], true);
			for (int yy = 0; yy < sz[1]; yy++)
				for (int xx = 0; xx < sz[0]; xx++)
					ni.setPixel(xx, yy, (Math.round(a[yy * sz[0] + xx] * 255) << 24) | 0xFFFFFF);
			Identifier id = Identifier.fromNamespaceAndPath("soulsteal_badge", "dyn/mask_" + (maskCounter++));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "soulsteal mask " + key, ni));
			m = new Object[]{id, sz[0], sz[1]};
			MASKS.put(key, m);
		}
		int mw = (Integer) m[1], mh = (Integer) m[2];
		g.blit(RenderPipelines.GUI_TEXTURED, (Identifier) m[0], x, y, 0f, 0f, w, h, mw, mh, mw, mh, argb);
	}

	private static final Map<String, Object[]> SHAPES = new HashMap<>();

	@Override
	public void shape(String key, int w, int h, java.util.function.Supplier<float[]> gen, int x, int y, int dw, int dh, int argb) {
		if (dw <= 0 || dh <= 0 || (argb >>> 24) == 0) return;
		Object[] m = SHAPES.get(key);
		if (m == null) {
			float[] a = gen.get();
			NativeImage ni = new NativeImage(w, h, true);
			for (int yy = 0; yy < h; yy++)
				for (int xx = 0; xx < w; xx++)
					ni.setPixel(xx, yy, (Math.round(a[yy * w + xx] * 255) << 24) | 0xFFFFFF);
			Identifier id = Identifier.fromNamespaceAndPath("soulsteal_badge", "dyn/shape_" + (maskCounter++));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "soulsteal shape " + key, ni));
			m = new Object[]{id};
			SHAPES.put(key, m);
		}
		g.blit(RenderPipelines.GUI_TEXTURED, (Identifier) m[0], x, y, 0f, 0f, dw, dh, w, h, w, h, argb);
	}

	@Override
	public void face(float x, float y, float size) {
		var p = Minecraft.getInstance().player;
		if (p == null) return;
		net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, p.getSkin(), Math.round(x * s), Math.round(y * s), Math.round(size * s));
	}

	private GlyphAtlas atlas(float size, int style) {
		return GlyphAtlas.get(Math.round(size * s), style);
	}

	@Override
	public void text(String str, float x, float y, float size, int style, int argb) {
		if (str.isEmpty() || (argb >>> 24) == 0) return;
		GlyphAtlas a = atlas(size, style);
		float pen = x * s;
		int base = Math.round(y * s + size * s * 0.78f);
		for (int i = 0; i < str.length(); i++) {
			GlyphAtlas.Glyph gl = a.glyph(str.charAt(i));
			if (gl.w() > 1 && str.charAt(i) != ' ') {
				g.blit(RenderPipelines.GUI_TEXTURED, a.id, Math.round(pen) + gl.xOff(), base + gl.yOff(), gl.u(), gl.v(),
						gl.w(), gl.h(), gl.w(), gl.h(), a.texW, a.texH, argb);
			}
			pen += gl.adv();
		}
	}

	@Override
	public float width(String str, float size, int style) {
		return atlas(size, style).width(str) / s;
	}

	@Override
	public void icon(String name, float x, float y, float size, int argb) {
		Identifier id = Identifier.fromNamespaceAndPath("soulsteal_badge", "textures/gui/icons/" + name + ".png");
		int px = Math.round(size * s);
		g.blit(RenderPipelines.GUI_TEXTURED, id, Math.round(x * s), Math.round(y * s), 0f, 0f, px, px, 16, 16, 16, 16, argb);
	}

	@Override
	public void lantern(float x, float y, float size) {
		int px = Math.round(size * s);
		g.blit(RenderPipelines.GUI_TEXTURED, LANTERN, Math.round(x * s), Math.round(y * s), 0f, 0f, px, px, 16, 16, 16, 16, 0xFFFFFFFF);
	}

	@Override
	public void clip(float x1, float y1, float x2, float y2) {
		g.enableScissor(Math.round(x1 * s), Math.round(y1 * s), Math.round(x2 * s), Math.round(y2 * s));
	}

	@Override
	public void unclip() {
		g.disableScissor();
	}
}
