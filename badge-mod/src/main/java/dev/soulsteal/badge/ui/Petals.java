package dev.soulsteal.badge.ui;

/** Organische Blüten-Blätter (Masken per Abstandsfeld). n Blätter, start = Mitte des ersten Blatts in Grad. */
public final class Petals {
	private Petals() {
	}

	public static float angle(int n, float start, int i) {
		return start + i * 360f / n;
	}

	/** Bereich eines Blatts relativ zur Blütenmitte, in Pixeln: {x, y, w, h}. */
	public static int[] bounds(int n, float start, int i, float ri, float ro, float glow) {
		float minX = 1e9f, minY = 1e9f, maxX = -1e9f, maxY = -1e9f;
		double c = Math.toRadians(angle(n, start, i)), half = Math.PI / n;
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
	static float sdf(float px, float py, int n, float start, int i, float ri, float ro, float rr, float gap) {
		float r = (float) Math.hypot(px, py);
		double a = Math.atan2(py, px), c = Math.toRadians(angle(n, start, i));
		double d = a - c;
		while (d > Math.PI) d -= 2 * Math.PI;
		while (d < -Math.PI) d += 2 * Math.PI;
		double half = Math.PI / n;
		float rm = (ri + ro) / 2f, hr = (ro - ri) / 2f - rr;
		float qx = Math.abs(r - rm) - hr;
		float qy = (float) (r * Math.sin(Math.min(Math.PI / 2, Math.abs(d) - half))) + gap / 2f + rr;
		float ox = Math.max(qx, 0), oy = Math.max(qy, 0);
		float sd = (float) Math.hypot(ox, oy) + Math.min(Math.max(qx, qy), 0) - rr;
		sd += (float) (Math.sin(a * 3 + i * 1.7) * rr * 0.06 + Math.sin(a * 7 + i) * rr * 0.03);
		return sd;
	}

	/** kind 0 = Fläche, 1 = Rand + Leuchten. */
	public static float[] make(int kind, int n, float start, int i, float ri, float ro, float rr, float gap, float glow, float s) {
		int[] b = bounds(n, start, i, ri, ro, glow);
		float[] out = new float[b[2] * b[3]];
		for (int y = 0; y < b[3]; y++) {
			for (int x = 0; x < b[2]; x++) {
				float sd = sdf(b[0] + x + 0.5f, b[1] + y + 0.5f, n, start, i, ri, ro, rr, gap);
				float v;
				if (kind == 0) {
					v = clamp(0.5f - sd);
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
	public static int hit(float px, float py, int n, float start, float ri, float ro, float rr, float gap) {
		for (int i = 0; i < n; i++) if (sdf(px, py, n, start, i, ri, ro, rr, gap) < 0) return i;
		return -1;
	}

	private static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}

	/**
	 * Zeichnet eine komplette Blüte. Gibt das Blatt unter der Maus zurück (-1 = keins).
	 * icons/labels: je Blatt; anim = Hover-Werte je Blatt (0..1); appear = Einblenden (0..1).
	 */
	public static void draw(Canvas c, float cx, float cy, int n, float start, float ro, float ri, float rr, float gap, float gl,
	                        String[] icons, String[] labels, float[] hover, float time, int col1, int col2, int line, LabelFn label) {
		float S = c.scale();
		float Ro = ro * S, Ri = ri * S, RR = rr * S, GAP = gap * S, GL = gl * S;
		int CX = Math.round(cx * S), CY = Math.round(cy * S);
		String geo = n + ":" + start + ":" + Math.round(Ro) + ":" + Math.round(Ri) + ":" + Math.round(RR) + ":" + Math.round(GAP) + ":" + Math.round(GL) + ":" + S;
		for (int i = 0; i < n; i++) {
			final int idx = i;
			float hv = hover[i];
			float appear = Math.max(0, Math.min(1, (time - i * 0.04f) / 0.35f));
			float sc = (0.85f + 0.15f * appear) * (1 + 0.045f * hv);
			int[] bb = bounds(n, start, i, Ri, Ro, GL);
			int dx = Math.round(CX + bb[0] * sc), dy = Math.round(CY + bb[1] * sc), dw = Math.round(bb[2] * sc), dh = Math.round(bb[3] * sc);
			int fill = Draw.mix(col1, col2, n == 1 ? 0 : i / (float) (n - 1));
			float ra = Ro, rI = Ri, rR = RR, gP = GAP, gL = GL, sS = S;
			c.shape("pf" + i + ":" + geo, bb[2], bb[3], () -> make(0, n, start, idx, rI, ra, rR, gP, gL, sS), dx, dy, dw, dh, Draw.alpha(fill, (0.38f + 0.27f * hv) * appear));
			c.shape("pf" + i + ":" + geo, bb[2], bb[3], () -> make(0, n, start, idx, rI, ra, rR, gP, gL, sS), dx, dy, dw, dh, Draw.alpha(0xFF0B0614, 0.35f * appear));
			c.shape("po" + i + ":" + geo, bb[2], bb[3], () -> make(1, n, start, idx, rI, ra, rR, gP, gL, sS), dx, dy, dw, dh, Draw.alpha(Draw.mix(0xFFF1E6FF, line, 0.25f + 0.2f * hv), (0.75f + 0.25f * hv) * appear));
			double ang = Math.toRadians(angle(n, start, i));
			float rm = (ri + ro) / 2f * sc + 2;
			float px = cx + (float) Math.cos(ang) * rm, py = cy + (float) Math.sin(ang) * rm;
			label.draw(i, px, py, hv, appear);
		}
	}

	public interface LabelFn {
		void draw(int i, float x, float y, float hover, float appear);
	}
}
