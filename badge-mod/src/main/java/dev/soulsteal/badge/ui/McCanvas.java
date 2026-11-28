package dev.soulsteal.badge.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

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
