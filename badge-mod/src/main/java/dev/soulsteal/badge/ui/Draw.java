package dev.soulsteal.badge.ui;

/** Glatte Formen mit wenigen Zeichenbefehlen (vorberechnete Ecken). Angaben in GUI-Einheiten. */
public final class Draw {
	private Draw() {
	}

	public static int alpha(int c, float a) {
		a = Math.max(0, Math.min(1, a));
		return ((int) (((c >>> 24) & 0xFF) * a) << 24) | (c & 0x00FFFFFF);
	}

	public static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
	}

	private static int[] box(Canvas c, float x1, float y1, float x2, float y2) {
		float s = c.scale();
		return new int[]{Math.round(x1 * s), Math.round(y1 * s), Math.round(x2 * s), Math.round(y2 * s)};
	}

	private static int rad(Canvas c, float radius, int w, int h) {
		return Math.max(0, Math.min(Math.round(radius * c.scale()), Math.min(w, h) / 2));
	}

	/** Abgerundetes Rechteck, Verlauf von oben nach unten. */
	public static void rect(Canvas c, float x1, float y1, float x2, float y2, float radius, int top, int bottom) {
		int[] b = box(c, x1, y1, x2, y2);
		int X1 = b[0], Y1 = b[1], X2 = b[2], Y2 = b[3], w = X2 - X1, h = Y2 - Y1;
		if (w <= 0 || h <= 0 || ((top | bottom) >>> 24) == 0) return;
		int R = rad(c, radius, w, h);
		if (R <= 0) {
			c.vgrad(X1, Y1, X2, Y2, top, bottom);
			return;
		}
		int ct = mix(top, bottom, R / 2f / h), cb = mix(top, bottom, 1 - R / 2f / h);
		int bandT = mix(top, bottom, (float) R / h), bandB = mix(top, bottom, 1 - (float) R / h);
		c.mask(Masks.FILL, R, 0, 0, X1, Y1, R, R, ct);
		c.mask(Masks.FILL, R, 0, 1, X2 - R, Y1, R, R, ct);
		c.mask(Masks.FILL, R, 0, 2, X1, Y2 - R, R, R, cb);
		c.mask(Masks.FILL, R, 0, 3, X2 - R, Y2 - R, R, R, cb);
		c.vgrad(X1 + R, Y1, X2 - R, Y1 + R, top, bandT);
		c.vgrad(X1, Y1 + R, X2, Y2 - R, bandT, bandB);
		c.vgrad(X1 + R, Y2 - R, X2 - R, Y2, bandB, bottom);
	}

	public static void rect(Canvas c, float x1, float y1, float x2, float y2, float radius, int color) {
		rect(c, x1, y1, x2, y2, radius, color, color);
	}

	/** Waagrechter Verlauf (links -> rechts) mit Rundung. */
	public static void hrect(Canvas c, float x1, float y1, float x2, float y2, float radius, int left, int right) {
		int[] b = box(c, x1, y1, x2, y2);
		int X1 = b[0], Y1 = b[1], X2 = b[2], Y2 = b[3], w = X2 - X1, h = Y2 - Y1;
		if (w <= 0 || h <= 0 || ((left | right) >>> 24) == 0) return;
		int R = rad(c, radius, w, h);
		int cl = mix(left, right, R / 2f / w), cr = mix(left, right, 1 - R / 2f / w);
		if (R > 0) {
			c.mask(Masks.FILL, R, 0, 0, X1, Y1, R, R, cl);
			c.mask(Masks.FILL, R, 0, 2, X1, Y2 - R, R, R, cl);
			c.mask(Masks.FILL, R, 0, 1, X2 - R, Y1, R, R, cr);
			c.mask(Masks.FILL, R, 0, 3, X2 - R, Y2 - R, R, R, cr);
			c.px(X1, Y1 + R, X1 + R, Y2 - R, cl);
			c.px(X2 - R, Y1 + R, X2, Y2 - R, cr);
		}
		int mx1 = X1 + R, mx2 = X2 - R, mw = mx2 - mx1;
		int steps = Math.max(1, Math.min(32, mw / 3));
		for (int i = 0; i < steps; i++) {
			int a = mx1 + mw * i / steps, z = mx1 + mw * (i + 1) / steps;
			c.px(a, Y1, z, Y2, mix(left, right, ((a + z) / 2f - X1) / w));
		}
	}

	/** Rahmen (1 Bildschirm-Pixel) mit Rundung. */
	public static void border(Canvas c, float x1, float y1, float x2, float y2, float radius, int color) {
		int[] b = box(c, x1, y1, x2, y2);
		int X1 = b[0], Y1 = b[1], X2 = b[2], Y2 = b[3], w = X2 - X1, h = Y2 - Y1;
		if (w <= 2 || h <= 2 || (color >>> 24) == 0) return;
		int R = rad(c, radius, w, h);
		if (R > 0) {
			c.mask(Masks.RING, R, 0, 0, X1, Y1, R, R, color);
			c.mask(Masks.RING, R, 0, 1, X2 - R, Y1, R, R, color);
			c.mask(Masks.RING, R, 0, 2, X1, Y2 - R, R, R, color);
			c.mask(Masks.RING, R, 0, 3, X2 - R, Y2 - R, R, R, color);
		}
		c.px(X1 + R, Y1, X2 - R, Y1 + 1, color);
		c.px(X1 + R, Y2 - 1, X2 - R, Y2, color);
		c.px(X1, Y1 + R, X1 + 1, Y2 - R, color);
		c.px(X2 - 1, Y1 + R, X2, Y2 - R, color);
	}

	/** Weiches Leuchten außen um eine Fläche. */
	public static void glow(Canvas c, float x1, float y1, float x2, float y2, float radius, int color, float strength, float size) {
		if (strength <= 0.01f) return;
		int[] b = box(c, x1, y1, x2, y2);
		int X1 = b[0], Y1 = b[1], X2 = b[2], Y2 = b[3], w = X2 - X1, h = Y2 - Y1;
		if (w <= 0 || h <= 0) return;
		int R = rad(c, radius, w, h);
		int G = Math.max(2, Math.round(size * c.scale()));
		int col = alpha(color, Math.min(1, strength));
		int N = R + G;
		c.mask(Masks.GLOW, R, G, 0, X1 - G, Y1 - G, N, N, col);
		c.mask(Masks.GLOW, R, G, 1, X2 - R, Y1 - G, N, N, col);
		c.mask(Masks.GLOW, R, G, 2, X1 - G, Y2 - R, N, N, col);
		c.mask(Masks.GLOW, R, G, 3, X2 - R, Y2 - R, N, N, col);
		c.mask(Masks.EDGE_V, 0, G, 0, X1 + R, Y1 - G, w - 2 * R, G, col);
		c.mask(Masks.EDGE_V, 0, G, 1, X1 + R, Y2, w - 2 * R, G, col);
		c.mask(Masks.EDGE_H, 0, G, 0, X1 - G, Y1 + R, G, h - 2 * R, col);
		c.mask(Masks.EDGE_H, 0, G, 1, X2, Y1 + R, G, h - 2 * R, col);
	}

	/** Weicher Schatten unter einer Fläche. */
	public static void shadow(Canvas c, float x1, float y1, float x2, float y2, float radius, float size) {
		glow(c, x1, y1 + size * 0.35f, x2, y2 + size * 0.35f, radius, 0xFF000000, 0.55f, size);
	}

	/** Schalter wie im Launcher. t = 0 aus, 1 an. */
	public static void toggle(Canvas c, float x, float y, float t, int a1, int a2) {
		float w = 22, h = 12;
		int off = 0xFF2A2238;
		if (t > 0.02f) glow(c, x, y, x + w, y + h, h / 2, a2, t * 0.8f, 3);
		hrect(c, x, y, x + w, y + h, h / 2, mix(off, a1, t), mix(off, a2, t));
		if (t < 0.98f) border(c, x, y, x + w, y + h, h / 2, alpha(0xFFFFFFFF, 0.10f * (1 - t)));
		float k = x + 1.6f + (w - h) * t;
		rect(c, k, y + 1.6f, k + h - 3.2f, y + h - 1.6f, (h - 3.2f) / 2, 0xFFFFFFFF, 0xFFE9E1FF);
	}
}
