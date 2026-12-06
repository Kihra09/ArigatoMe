package ru.playsoftware.j2meloader.config;

/** The screen resolution presets. Three of them can also run turned on their side (landscape). */
public final class ScreenSizes {
	/** Portrait forms, in the order they are listed. */
	public static final String[] BASE = {"128x128", "128x160", "176x208", "176x220", "240x320", "240x400", "360x640", "480x800"};

	private ScreenSizes() {
	}

	public static boolean switchable(int w, int h) {
		int a = Math.min(w, h), b = Math.max(w, h);
		return (a == 240 && b == 320) || (a == 360 && b == 640) || (a == 480 && b == 800);
	}

	public static boolean landscape(int w, int h) {
		return w > h;
	}

	/** "240 x 320" or "240 x 320  (switchable)". */
	public static String label(String base) {
		String[] wh = base.split("x");
		String s = wh[0] + " x " + wh[1];
		return switchable(Integer.parseInt(wh[0]), Integer.parseInt(wh[1])) ? s + "  ⇄ " + wh[1] + " x " + wh[0] : s;
	}

	public static String[] labels() {
		String[] r = new String[BASE.length];
		for (int i = 0; i < r.length; i++) r[i] = label(BASE[i]);
		return r;
	}

	/** A chosen preset, turned on its side when it can and the current size already is. */
	public static String choose(String base, boolean wantLandscape) {
		String[] wh = base.split("x");
		int w = Integer.parseInt(wh[0]), h = Integer.parseInt(wh[1]);
		if (wantLandscape && switchable(w, h) && w < h) return h + "x" + w;
		return base;
	}

	public static String text(int w, int h) {
		return w + " x " + h + (switchable(w, h) ? (w > h ? "  (landscape)" : "  (portrait)") : "");
	}
}
