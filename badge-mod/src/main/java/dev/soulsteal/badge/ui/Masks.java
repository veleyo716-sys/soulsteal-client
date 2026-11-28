package dev.soulsteal.badge.ui;

/** Vorberechnete Masken (Alpha 0..1) für Ecken, Ränder und Leuchten. */
public final class Masks {
	public static final int FILL = 0, RING = 1, GLOW = 2, EDGE_H = 3, EDGE_V = 4;

	private Masks() {
	}

	/** Größe der Maske in Pixeln {w, h}. */
	public static int[] size(int kind, int r, int g) {
		return switch (kind) {
			case FILL, RING -> new int[]{r, r};
			case GLOW -> new int[]{r + g, r + g};
			case EDGE_H -> new int[]{g, 1};
			default -> new int[]{1, g};
		};
	}

	private static float fall(float d, int g) {
		if (d <= 0) return 0;
		float t = 1 - d / g;
		return t <= 0 ? 0 : t * t * 0.9f;
	}

	/**
	 * quad: Ecke 0 = oben links, 1 = oben rechts, 2 = unten links, 3 = unten rechts.
	 * Kanten: EDGE_H quad 0 = stark rechts (linker Rand), 1 = stark links; EDGE_V quad 0 = stark unten (oberer Rand), 1 = stark oben.
	 */
	public static float[] make(int kind, int r, int g, int quad) {
		int[] s = size(kind, r, g);
		int w = s[0], h = s[1];
		float[] a = new float[w * h];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				float v;
				if (kind == EDGE_H) {
					float d = quad == 0 ? (g - x - 0.5f) : (x + 0.5f);
					v = fall(d, g);
				} else if (kind == EDGE_V) {
					float d = quad == 0 ? (g - y - 0.5f) : (y + 0.5f);
					v = fall(d, g);
				} else {
					// in Oben-links-Lage rechnen, danach spiegeln
					int lx = (quad == 1 || quad == 3) ? (w - 1 - x) : x;
					int ly = (quad == 2 || quad == 3) ? (h - 1 - y) : y;
					float cx = kind == GLOW ? r + g : r, cy = cx;
					float sum = 0;
					for (int sy = 0; sy < 4; sy++) {
						for (int sx = 0; sx < 4; sx++) {
							float px = lx + (sx + 0.5f) / 4f, py = ly + (sy + 0.5f) / 4f;
							float d = (float) Math.hypot(cx - px, cy - py);
							if (kind == FILL) sum += d <= r ? 1 : 0;
							else if (kind == RING) sum += (d <= r && d >= r - 1) ? 1 : 0;
							else sum += fall(d - r, g);
						}
					}
					v = sum / 16f;
				}
				a[y * w + x] = Math.max(0, Math.min(1, v));
			}
		}
		return a;
	}
}
