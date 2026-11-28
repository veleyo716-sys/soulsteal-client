package dev.soulsteal.badge.ui;

/** Zeichenfläche. Formen in echten Bildschirm-Pixeln, Text in GUI-Einheiten. */
public interface Canvas {
	/** Bildschirm-Pixel pro GUI-Einheit. */
	float scale();

	/** Rechteck in Bildschirm-Pixeln. */
	void px(int x1, int y1, int x2, int y2, int argb);

	/** Senkrechter Verlauf in Bildschirm-Pixeln. */
	void vgrad(int x1, int y1, int x2, int y2, int top, int bottom);

	/** Vorberechnete Maske (siehe {@link Masks}), gestreckt auf w x h Bildschirm-Pixel, eingefärbt. */
	void mask(int kind, int r, int g, int quad, int x, int y, int w, int h, int argb);

	/** Text in GUI-Einheiten. style: 0 = normal, 1 = fett, 2 = Titel. size = Höhe in GUI-Einheiten. */
	void text(String s, float x, float y, float size, int style, int argb);

	float width(String s, float size, int style);

	/** Pixel-Icon (16x16) in GUI-Einheiten, eingefärbt. */
	void icon(String name, float x, float y, float size, int argb);

	/** Laternen-Zeichen in GUI-Einheiten. */
	void lantern(float x, float y, float size);

	void clip(float x1, float y1, float x2, float y2);

	void unclip();
}
