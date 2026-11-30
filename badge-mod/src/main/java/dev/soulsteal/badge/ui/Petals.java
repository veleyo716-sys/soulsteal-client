package dev.soulsteal.badge.ui;

/** Organische Blüten-Blätter für das Rechts-Shift-Menü (Masken per Abstandsfeld). */
public final class Petals {
	public static final int COUNT = 5;
	/** Mitte jedes Blatts in Grad (Bildschirm: 0 = rechts, 90 = unten). */
	public static final float[] ANGLES = {234, 306, 18, 90, 162};

	private Petals() {
	}

	/** Bereich eines Blatts relativ zur Blütenmitte, in Pixeln: {x, y, w, h}. */
	public static int[] bounds(int i, float ri, float ro, float glow) {
		float minX = 1e9f, minY = 1e9f, maxX = -1e9f, maxY = -1e9f;
		double c = Math.toRadians(ANGLES[i]), half = Math.toRadians(36);
		for (int k = 0; k <= 24; k++) {
			double a = c - half + 2 * half * k / 24.0;
			for (float r : new float[]{ri, ro}) {
				float x = (float) (Math.cos(a) * r), y = (float) (Math.sin(a) * r);
				minX = Math.min(minX, x); maxX = Math.max(maxX, x);
				minY = Math.min(minY, y); maxY = Math.max(maxY, y);
			}
		}
		int pad = (int) Math.ceil(glow) + 2;
		int x = (int) Math.floor(minX) - pad, y = (int) Math.floor(minY) - pad;
		return new int[]{x, y, (int) Math.ceil(maxX) + pad - x, (int) Math.ceil(maxY) + pad - y};
	}

	/** Abstand zum Blattrand in Pixeln (negativ = innen). */
	static float sdf(float px, float py, int i, float ri, float ro, float rr, float gap) {
		float r = (float) Math.hypot(px, py);
		double a = Math.atan2(py, px), c = Math.toRadians(ANGLES[i]);
		double d = a - c;
		while (d > Math.PI) d -= 2 * Math.PI;
		while (d < -Math.PI) d += 2 * Math.PI;
		double half = Math.toRadians(36);
		float rm = (ri + ro) / 2f, hr = (ro - ri) / 2f - rr;
		float qx = Math.abs(r - rm) - hr;
		float qy = (float) (r * Math.sin(Math.min(Math.PI / 2, Math.abs(d) - half))) + gap / 2f + rr;
		float ox = Math.max(qx, 0), oy = Math.max(qy, 0);
		float sd = (float) Math.hypot(ox, oy) + Math.min(Math.max(qx, qy), 0) - rr;
		// leicht organische Form
		sd += (float) (Math.sin(a * 3 + i * 1.7) * rr * 0.06 + Math.sin(a * 7 + i) * rr * 0.03);
		return sd;
	}

	/** kind 0 = Fläche, 1 = Rand + Leuchten. Maske für bounds(i,...). */
	public static float[] make(int kind, int i, float ri, float ro, float rr, float gap, float glow, float s) {
		int[] b = bounds(i, ri, ro, glow);
		float[] out = new float[b[2] * b[3]];
		for (int y = 0; y < b[3]; y++) {
			for (int x = 0; x < b[2]; x++) {
				float sd = sdf(b[0] + x + 0.5f, b[1] + y + 0.5f, i, ri, ro, rr, gap);
				float v;
				if (kind == 0) {
					v = clamp(0.5f - sd);
					// Glas: zum Rand hin etwas heller
					if (v > 0) v *= 0.55f + 0.45f * clamp(1 + sd / (14 * s));
				} else {
					float line = clamp(1 - Math.abs(sd + 1.0f * s) / (1.1f * s));
					float outer = sd > 0 ? (float) Math.pow(clamp(1 - sd / glow), 2) * 0.55f : 0;
					float inner = sd <= 0 ? (float) Math.pow(clamp(1 + sd / (6 * s)), 2) * 0.35f : 0;
					v = Math.max(line, Math.max(outer, inner));
				}
				out[y * b[2] + x] = v;
			}
		}
		return out;
	}

	/** Welches Blatt liegt unter dem Punkt (relativ zur Mitte, Pixel)? -1 = keins. */
	public static int hit(float px, float py, float ri, float ro, float rr, float gap) {
		for (int i = 0; i < COUNT; i++) if (sdf(px, py, i, ri, ro, rr, gap) < 0) return i;
		return -1;
	}

	private static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}
}
