package ru.playsoftware.j2meloader.config;

/** The screen resolution presets. Three of them can also run turned on their side (landscape). */
public final class ScreenSizes {
	/** Portrait forms, in the order they are listed. */
	public static final String[] BASE = {"240x320", "320x240", "360x640", "640x360", "480x800", "800x480",
			"128x128", "128x160", "176x208", "176x220", "240x400"};
	public static final String CUSTOM = "Custom size...";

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
		int w = Integer.parseInt(wh[0]), h = Integer.parseInt(wh[1]);
		return w + " x " + h + (switchable(w, h) ? (w > h ? "  (landscape)" : "  (portrait)") : "");
	}

	/** Asks for "WIDTHxHEIGHT" inside the phone screen; ok gets the two numbers (64..2048). */
	public static void askCustom(android.content.Context c, int w, int h, java.util.function.BiConsumer<Integer, Integer> ok) {
		ru.playsoftware.j2meloader.home.MiniApps.input(c, "Custom size (WxH)", w + "x" + h, false, t -> {
			try {
				String[] p = t.toLowerCase().replace(" ", "").split("[x*]");
				int nw = Integer.parseInt(p[0]), nh = Integer.parseInt(p[1]);
				if (nw < 64 || nh < 64 || nw > 2048 || nh > 2048) throw new NumberFormatException();
				ok.accept(nw, nh);
			} catch (Exception e) {
				if (c instanceof ru.playsoftware.j2meloader.home.ScreenHost) {
					((ru.playsoftware.j2meloader.home.ScreenHost) c).screenToast("Use WIDTHxHEIGHT, e.g. 320x480");
				}
			}
		});
	}

	public static String[] labels() {
		String[] r = new String[BASE.length];
		for (int i = 0; i < r.length; i++) r[i] = label(BASE[i]);
		return r;
	}

	/** A chosen preset, turned on its side when it can and the current size already is. */
	public static String choose(String base, boolean wantLandscape) {
		return base;
	}

	public static String text(int w, int h) {
		return w + " x " + h + (switchable(w, h) ? (w > h ? "  (landscape)" : "  (portrait)") : "");
	}
}
