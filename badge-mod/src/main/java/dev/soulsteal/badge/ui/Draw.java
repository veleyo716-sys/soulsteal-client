package dev.soulsteal.badge.ui;

/** Glatte Formen (Kantenglättung) auf einer Canvas. Alle Angaben in GUI-Einheiten. */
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

	/** Abgerundetes Rechteck, Verlauf von oben (top) nach unten (bottom). */
	public static void rect(Canvas c, float x1, float y1, float x2, float y2, float radius, int top, int bottom) {
		float s = c.scale();
		int X1 = Math.round(x1 * s), Y1 = Math.round(y1 * s), X2 = Math.round(x2 * s), Y2 = Math.round(y2 * s);
		int w = X2 - X1, h = Y2 - Y1;
		if (w <= 0 || h <= 0) return;
		float r = Math.min(radius * s, Math.min(w, h) / 2f);
		int ri = (int) Math.ceil(r);
		boolean flat = top == bottom;
		int band = flat ? Math.max(1, h - 2 * ri) : Math.max(1, h / 24);
		for (int row = 0; row < h; ) {
			boolean corner = row < ri || row >= h - ri;
			int rows = corner ? 1 : Math.min(band, h - ri - row);
			if (rows <= 0) rows = 1;
			int col = flat ? top : mix(top, bottom, (row + rows / 2f) / h);
			float e = 0;
			if (corner) {
				float dy = row < ri ? (r - row - 0.5f) : (row - (h - r) + 0.5f);
				e = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
			}
			span(c, X1, X2, Y1 + row, Y1 + row + rows, e, col);
			row += rows;
		}
	}

	public static void rect(Canvas c, float x1, float y1, float x2, float y2, float radius, int color) {
		rect(c, x1, y1, x2, y2, radius, color, color);
	}

	/** Waagrechter Verlauf (links -> rechts) mit Rundung. */
	public static void hrect(Canvas c, float x1, float y1, float x2, float y2, float radius, int left, int right) {
		float s = c.scale();
		int X1 = Math.round(x1 * s), Y1 = Math.round(y1 * s), X2 = Math.round(x2 * s), Y2 = Math.round(y2 * s);
		int w = X2 - X1, h = Y2 - Y1;
		if (w <= 0 || h <= 0) return;
		float r = Math.min(radius * s, Math.min(w, h) / 2f);
		int step = Math.max(1, w / 64);
		for (int col = 0; col < w; ) {
			boolean edge = col < r + 1 || col >= w - r - 1;
			int cw = edge ? 1 : Math.max(1, Math.min(step, (int) (w - r - 1) - col));
			int color = mix(left, right, (col + cw / 2f) / w);
			float e = 0;
			if (col < r || col + cw > w - r) {
				float dx = col < r ? (r - col - 0.5f) : (col + cw - (w - r) - 0.5f);
				e = r - (float) Math.sqrt(Math.max(0, r * r - dx * dx));
			}
			int t = (int) Math.floor(e);
			float frac = e - t;
			c.px(X1 + col, Y1 + t + (frac > 0 ? 1 : 0), X1 + col + cw, Y2 - t - (frac > 0 ? 1 : 0), color);
			if (frac > 0) {
				int a = alpha(color, 1 - frac);
				c.px(X1 + col, Y1 + t, X1 + col + cw, Y1 + t + 1, a);
				c.px(X1 + col, Y2 - t - 1, X1 + col + cw, Y2 - t, a);
			}
			col += cw;
		}
	}

	private static void span(Canvas c, int X1, int X2, int y1, int y2, float e, int col) {
		int t = (int) Math.floor(e);
		float frac = e - t;
		int inner = t + (frac > 0 ? 1 : 0);
		c.px(X1 + inner, y1, X2 - inner, y2, col);
		if (frac > 0) {
			int a = alpha(col, 1 - frac);
			c.px(X1 + t, y1, X1 + t + 1, y2, a);
			c.px(X2 - t - 1, y1, X2 - t, y2, a);
		}
	}

	/** Rahmen (1 Bildschirm-Pixel) mit Rundung. */
	public static void border(Canvas c, float x1, float y1, float x2, float y2, float radius, int color) {
		float s = c.scale();
		int X1 = Math.round(x1 * s), Y1 = Math.round(y1 * s), X2 = Math.round(x2 * s), Y2 = Math.round(y2 * s);
		int w = X2 - X1, h = Y2 - Y1;
		if (w <= 2 || h <= 2) return;
		float r = Math.min(radius * s, Math.min(w, h) / 2f);
		int ri = (int) Math.ceil(r);
		c.px(X1 + ri, Y1, X2 - ri, Y1 + 1, color);
		c.px(X1 + ri, Y2 - 1, X2 - ri, Y2, color);
		c.px(X1, Y1 + ri, X1 + 1, Y2 - ri, color);
		c.px(X2 - 1, Y1 + ri, X2, Y2 - ri, color);
		// Ecken: nur die Pixel auf dem Kreisbogen (schnell + weich)
		for (int i = 0; i < ri; i++) {
			float dy = r - i - 0.5f;
			float outer = (float) Math.sqrt(Math.max(0, (r + 0.5f) * (r + 0.5f) - dy * dy));
			float inner = (float) Math.sqrt(Math.max(0, (r - 1.5f) * (r - 1.5f) - dy * dy));
			int jFrom = Math.max(0, (int) Math.floor(r - outer)), jTo = Math.min(ri, (int) Math.ceil(r - inner) + 1);
			for (int j = jFrom; j < jTo; j++) {
				float dx = r - j - 0.5f;
				float d = (float) Math.sqrt(dx * dx + dy * dy);
				float cov = 1 - Math.abs(d - (r - 0.5f));
				if (cov <= 0.02f) continue;
				int col = alpha(color, Math.min(1, cov));
				c.px(X1 + j, Y1 + i, X1 + j + 1, Y1 + i + 1, col);
				c.px(X2 - j - 1, Y1 + i, X2 - j, Y1 + i + 1, col);
				c.px(X1 + j, Y2 - i - 1, X1 + j + 1, Y2 - i, col);
				c.px(X2 - j - 1, Y2 - i - 1, X2 - j, Y2 - i, col);
			}
		}
	}

	/** Weiches Leuchten außen um eine Fläche. */
	public static void glow(Canvas c, float x1, float y1, float x2, float y2, float radius, int color, float strength, float size) {
		float s = c.scale();
		int steps = Math.max(3, Math.min(7, Math.round(size * s / 2f)));
		for (int k = steps; k >= 1; k--) {
			float o = k * size / steps;
			float a = strength * 0.22f * (1 - (float) k / (steps + 1)) * (1 - (float) k / (steps + 1));
			border(c, x1 - o, y1 - o, x2 + o, y2 + o, radius + o, alpha(color, a));
		}
	}

	/** Weicher Schatten unter einer Fläche. */
	public static void shadow(Canvas c, float x1, float y1, float x2, float y2, float radius, float size) {
		for (int k = 4; k >= 1; k--) {
			float o = k * size / 4f;
			rect(c, x1 - o * 0.6f, y1 - o * 0.2f + size * 0.4f, x2 + o * 0.6f, y2 + o + size * 0.4f, radius + o, alpha(0xFF000000, 0.07f));
		}
	}

	/** Schalter wie im Launcher. t = 0 aus, 1 an. */
	public static void toggle(Canvas c, float x, float y, float t, int a1, int a2) {
		float w = 22, h = 12;
		int off = 0xFF2A2238;
		if (t > 0.02f) glow(c, x, y, x + w, y + h, h / 2, a1, t * 0.9f, 3);
		hrect(c, x, y, x + w, y + h, h / 2, mix(off, a1, t), mix(off, a2, t));
		if (t < 0.98f) border(c, x, y, x + w, y + h, h / 2, alpha(0xFFFFFFFF, 0.08f * (1 - t)));
		float k = x + 1.6f + (w - h) * t;
		rect(c, k, y + 1.6f, k + h - 3.2f, y + h - 1.6f, (h - 3.2f) / 2, 0xFFFFFFFF, 0xFFE9E1FF);
	}
}
