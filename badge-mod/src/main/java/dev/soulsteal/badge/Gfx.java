package dev.soulsteal.badge;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Zeichen-Helfer: abgerundete Flächen, Verläufe, Glühen, Icons. */
public final class Gfx {
	private Gfx() {
	}

	public static int alpha(int color, float a) {
		int base = (color >>> 24) & 0xFF;
		return ((int) (base * Math.max(0, Math.min(1, a))) << 24) | (color & 0x00FFFFFF);
	}

	public static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
	}

	private static int inset(int r, int row) {
		double d = r - row - 0.5;
		return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
	}

	/** Abgerundetes Rechteck mit senkrechtem Farbverlauf. */
	public static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int top, int bottom) {
		int h = y2 - y1;
		if (h <= 0 || x2 <= x1) return;
		r = Math.min(r, Math.min((x2 - x1) / 2, h / 2));
		for (int i = 0; i < r; i++) {
			int in = inset(r, i);
			g.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, mix(top, bottom, (float) i / h));
			g.fill(x1 + in, y2 - i - 1, x2 - in, y2 - i, mix(top, bottom, (float) (h - i - 1) / h));
		}
		if (top == bottom) g.fill(x1, y1 + r, x2, y2 - r, top);
		else g.fillGradient(x1, y1 + r, x2, y2 - r, mix(top, bottom, (float) r / h), mix(top, bottom, (float) (h - r) / h));
	}

	public static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		round(g, x1, y1, x2, y2, r, color, color);
	}

	/** Abgerundeter Rahmen (1 px). */
	public static void border(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
		g.fill(x1 + r, y1, x2 - r, y1 + 1, color);
		g.fill(x1 + r, y2 - 1, x2 - r, y2, color);
		g.fill(x1, y1 + r, x1 + 1, y2 - r, color);
		g.fill(x2 - 1, y1 + r, x2, y2 - r, color);
		for (int i = 0; i < r; i++) {
			int in = inset(r, i), next = i + 1 < r ? inset(r, i + 1) : 0;
			int w = Math.max(1, in - next);
			g.fill(x1 + next, y1 + i, x1 + next + w, y1 + i + 1, color);
			g.fill(x2 - next - w, y1 + i, x2 - next, y1 + i + 1, color);
			g.fill(x1 + next, y2 - i - 1, x1 + next + w, y2 - i, color);
			g.fill(x2 - next - w, y2 - i - 1, x2 - next, y2 - i, color);
		}
	}

	/** Weiches Leuchten um eine Fläche. */
	public static void glow(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color, float strength) {
		for (int i = 4; i >= 1; i--) {
			float a = strength * (0.10f + 0.06f * (4 - i));
			round(g, x1 - i, y1 - i, x2 + i, y2 + i, r + i, alpha(color, a));
		}
	}

	/** Schatten unter einer Fläche. */
	public static void shadow(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r) {
		for (int i = 6; i >= 1; i -= 2) round(g, x1 - i + 2, y1 - i + 4, x2 + i + 2, y2 + i + 4, r + i, 0x14000000);
	}

	public static void icon(GuiGraphicsExtractor g, String name, int x, int y, int size, int color) {
		Identifier id = Identifier.fromNamespaceAndPath("soulsteal_badge", "textures/gui/icons/" + name + ".png");
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, size, size, 16, 16, 16, 16, color);
	}

	public static void text(GuiGraphicsExtractor g, Font font, String s, float x, float y, float scale, int color, boolean shadow) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.text(font, s, 0, 0, color, shadow);
		g.pose().popMatrix();
	}

	public static void toggle(GuiGraphicsExtractor g, int x, int y, float t, int accent, int accent2) {
		int w = 22, h = 12;
		int off = 0xFF2E2440;
		round(g, x, y, x + w, y + h, 6, mix(off, accent, t), mix(off, accent2, t));
		if (t > 0.05f) glow(g, x, y, x + w, y + h, 6, accent, t * 0.6f);
		int kx = (int) (x + 2 + (w - 12) * t);
		round(g, kx, y + 2, kx + 8, y + 10, 4, 0xFFFFFFFF, 0xFFE6DCFF);
	}
}
