package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.RectF;
import android.util.DisplayMetrics;

import java.io.InputStream;
import java.util.ArrayList;

/**
 * An image phone body (bezel + keys). Everything is in fractions of the full bezel image, so the
 * same spec works at any size. The upper part (above {@code slice}) frames the screen; the lower
 * part is the keypad with one hit box per key.
 */
public final class Chassis {

	public static final class Key {
		public final RectF r;
		public final int code;
		public final boolean repeat;
		public final char base; // QWERTY base char, 0 = not a text key
		public final int mod;   // 0 none, 1 shift, 2 sym, 3 ctrl, 4 fn

		Key(float x0, float y0, float x1, float y1, int code, boolean repeat, char base, int mod) {
			this.r = new RectF(x0 / 100f, y0 / 100f, x1 / 100f, y1 / 100f);
			this.code = code;
			this.repeat = repeat;
			this.base = base;
			this.mod = mod;
		}
	}

	public float cx0 = 0f, cx1 = 1f, cy0 = 0f, cy1 = 1f; // visible part of the image (thin bezels only)
	public float navY = 1f; // end of the control cluster (soft keys, call/end, D-pad) when the number keys are folded away
	/** The picture is only a keypad: the screen keeps the ordinary bezel. */
	public boolean keypadOnly;
	public boolean land; // true = this is the phone turned 90 degrees (keys on the right)
	private Chassis landCopy;
	public final String id, label, asset;
	public float sx0, sy0, sx1, sy1, slice;
	public final int w, h; // preferred screen size
	public final boolean qwerty;
	public final ArrayList<Key> keys = new ArrayList<>();
	public RectF dpad; // d-pad area (null if none)
	private Bitmap bmp;

	private Chassis(String id, String label, String asset, float sx0, float sy0, float sx1, float sy1,
					float slice, int w, int h, boolean qwerty) {
		this.id = id;
		this.label = label;
		this.asset = asset;
		this.sx0 = sx0;
		this.sy0 = sy0;
		this.sx1 = sx1;
		this.sy1 = sy1;
		this.slice = slice;
		this.w = w;
		this.h = h;
		this.qwerty = qwerty;
	}

	private void add(float x0, float y0, float x1, float y1, int code, boolean rep) {
		keys.add(new Key(x0, y0, x1, y1, code, rep, (char) 0, 0));
	}

	private void txt(float x0, float y0, float x1, float y1, char c) {
		keys.add(new Key(x0, y0, x1, y1, 0, true, c, 0));
	}

	private void mod(float x0, float y0, float x1, float y1, int m) {
		keys.add(new Key(x0, y0, x1, y1, 0, false, (char) 0, m));
	}

	private void dpad(float x0, float y0, float x1, float y1) {
		dpad = new RectF(x0 / 100f, y0 / 100f, x1 / 100f, y1 / 100f);
		float w = x1 - x0, h = y1 - y0;
		add(x0 + .22f * w, y0 + .02f * h, x1 - .22f * w, y0 + .30f * h, PhoneKeypadView.UP, true);
		add(x0 + .22f * w, y1 - .30f * h, x1 - .22f * w, y1 - .02f * h, PhoneKeypadView.DOWN, true);
		add(x0 + .02f * w, y0 + .22f * h, x0 + .30f * w, y1 - .22f * h, PhoneKeypadView.LEFT, true);
		add(x1 - .30f * w, y0 + .22f * h, x1 - .02f * w, y1 - .22f * h, PhoneKeypadView.RIGHT, true);
		add(x0 + .30f * w, y0 + .30f * h, x1 - .30f * w, y1 - .30f * h, PhoneKeypadView.FIRE, false);
	}

	/** Frees the decoded image (the other orientation is in use). */
	public synchronized void release() {
		bmp = null;
	}

	public Bitmap bitmap(Context c) {
		if (bmp == null) {
			try (InputStream in = c.getAssets().open("chassis/" + asset)) {
				BitmapFactory.Options o = new BitmapFactory.Options();
				o.inMutable = true;
				bmp = BitmapFactory.decodeStream(in, null, o);
				if (!keypadOnly || "c3-00.png".equals(asset)) glass(bmp);
			} catch (Exception e) {
				bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
			}
			if (land) {
				android.graphics.Matrix m = new android.graphics.Matrix();
				m.postRotate(-90);
				bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
			}
		}
		return bmp;
	}

	/** Turns the dark plastic into see-through glass; glyphs, edges and highlights stay solid. */
	private static void glass(Bitmap b) {
		try {
			int w = b.getWidth(), h = b.getHeight();
			int[] px = new int[w];
			for (int y = 0; y < h; y++) {
				b.getPixels(px, 0, w, 0, y, w, 1);
				for (int x = 0; x < w; x++) {
					int p = px[x], a = p >>> 24;
					if (a == 0) continue;
					float lum = (((p >> 16) & 255) * .299f + ((p >> 8) & 255) * .587f + (p & 255) * .114f) / 255f;
					float k = Math.max(.6f, Math.min(1f, .6f + (lum - .10f) * 1.6f));
					px[x] = ((int) (a * k) << 24) | (p & 0xFFFFFF);
				}
				b.setPixels(px, 0, w, 0, y, w, 1);
			}
		} catch (Throwable ignored) {
		}
	}

	/** Color behind the glass: follows the active theme. */
	public static int panel() {
		ru.playsoftware.j2meloader.util.Theme th = ru.playsoftware.j2meloader.util.Theme.cur;
		if (th == null) return 0xFF1A2330;
		try {
			int pan = ru.playsoftware.j2meloader.util.Theme.mix(th.bg() | 0xFF000000, th.title() | 0xFF000000, 0.35f);
			return ru.playsoftware.j2meloader.util.Theme.mix(pan, th.hi() | 0xFF000000, 0.25f) | 0xFF000000;
		} catch (Throwable t) {
			return 0xFF1A2330;
		}
	}

	private static RectF rotRect(RectF r) {
		return new RectF(r.top, 1f - r.right, r.bottom, 1f - r.left);
	}

	/** The same phone turned a quarter turn: screen on the left, keys on the right. */
	public synchronized Chassis rot() {
		if (landCopy != null) return landCopy;
		Chassis c = new Chassis(id, label, asset, 0, 0, 0, 0, 0, w, h, qwerty);
		c.land = true;
		c.keypadOnly = keypadOnly;
		c.sx0 = sy0;
		c.sx1 = sy1;
		c.sy0 = 1f - sx1;
		c.sy1 = 1f - sx0;
		c.slice = slice;
		c.navY = navY;
		c.cx0 = cy0;
		c.cx1 = cy1;
		c.cy0 = 1f - cx1;
		c.cy1 = 1f - cx0;
		for (Key k : keys) {
			RectF r = rotRect(k.r);
			c.keys.add(new Key(r.left * 100f, r.top * 100f, r.right * 100f, r.bottom * 100f,
					k.code, k.repeat, k.base, k.mod));
		}
		if (dpad != null) c.dpad = rotRect(dpad);
		landCopy = c;
		return c;
	}

	/** Pixels per bitmap pixel for a view of this width (the keypad is capped at 60% of the display). */
	public float originX(Context c, int viewW, float s) {
		Bitmap b = bitmap(c);
		float vis = (cx1 - cx0) * b.getWidth() * s;
		return (viewW - vis) / 2f - cx0 * b.getWidth() * s;
	}

	public float originY(Context c, int viewH, float s) {
		Bitmap b = bitmap(c);
		float vis = (cy1 - cy0) * b.getHeight() * s;
		return (viewH - vis) / 2f - cy0 * b.getHeight() * s;
	}

	/** Portrait: viewW is the width. Landscape (land copy): pass the height of the view. */
	public float scale(Context c, int viewSize) {
		Bitmap b = bitmap(c);
		DisplayMetrics dm = c.getResources().getDisplayMetrics();
		float big = Math.max(dm.heightPixels, dm.widthPixels);
		if (land) {
			float s1 = viewSize / ((cy1 - cy0) * b.getHeight());
			float s2 = 0.45f * big / ((cx1 - slice) * b.getWidth());
			return Math.min(s1, s2);
		}
		int step = PadPrefs.get(c).getInt("t9_size", 0);
		float frac = step <= 0 ? 1f : step == 1 ? 0.92f : step == 2 ? 0.84f : 0.76f;
		return viewSize * frac / ((cx1 - cx0) * b.getWidth()); // full width unless Settings > Controls > Keypad size
	}

	// ---------------------------------------------------------------- registry
	public static final Chassis T9K, C3;
	private static final Chassis[] ALL;

	static {
		final int N = PhoneKeypadView.NUM0;
		T9K = new Chassis("t9", "T9", "keypad-t9.png", 0f, 0f, 0f, 0f, 0f, 240, 320, false);
		T9K.keypadOnly = true;
		T9K.add(108 / 20.48f, 44 / 13.6f, 680 / 20.48f, 172 / 13.6f, PhoneKeypadView.SOFT_LEFT, false);
		T9K.add(108 / 20.48f, 196 / 13.6f, 680 / 20.48f, 324 / 13.6f, PhoneKeypadView.SEND, false);
		T9K.add(1368 / 20.48f, 44 / 13.6f, 1940 / 20.48f, 172 / 13.6f, PhoneKeypadView.SOFT_RIGHT, false);
		T9K.add(1368 / 20.48f, 196 / 13.6f, 1940 / 20.48f, 324 / 13.6f, PhoneKeypadView.END, false);
		T9K.add(108 / 20.48f, 348 / 13.6f, 680 / 20.48f, 476 / 13.6f, QwertyKeys.KEY_HOME, false);
		T9K.add(1368 / 20.48f, 348 / 13.6f, 1940 / 20.48f, 476 / 13.6f, QwertyKeys.KEY_RECENTS, false);
		T9K.dpad(736 / 20.48f, 32 / 13.6f, 1312 / 20.48f, 560 / 13.6f);
		final float[][] cols = {{92, 688}, {726, 1322}, {1360, 1956}};
		final float[][] rowsY = {{645, 795}, {813, 963}, {981, 1131}, {1149, 1299}};
		int[][] codes = {{N + 1, N + 2, N + 3}, {N + 4, N + 5, N + 6}, {N + 7, N + 8, N + 9},
				{PhoneKeypadView.STAR, N, PhoneKeypadView.POUND}};
		for (int r = 0; r < 4; r++) {
			for (int c = 0; c < 3; c++) {
				T9K.add(cols[c][0] / 20.48f, rowsY[r][0] / 13.6f, cols[c][1] / 20.48f, rowsY[r][1] / 13.6f, codes[r][c], true);
			}
		}
		T9K.cx0 = .0156f; T9K.cx1 = .984f; T9K.cy0 = 0f; T9K.cy1 = .99f;
		T9K.navY = 612f / 1360f;

		// QWERTY keypad: the T9 keypad picture with letter keys instead of the number block (same look, same theming)
		C3 = new Chassis("c3-00", "QWERTY", "keypad-qwerty.png", 0f, 0f, 0f, 0f, 0f, 320, 240, true);
		C3.keypadOnly = true;
		C3.add(108 / 20.48f, 44 / 13.6f, 680 / 20.48f, 172 / 13.6f, PhoneKeypadView.SOFT_LEFT, false);
		C3.add(108 / 20.48f, 196 / 13.6f, 680 / 20.48f, 324 / 13.6f, PhoneKeypadView.SEND, false);
		C3.add(1368 / 20.48f, 44 / 13.6f, 1940 / 20.48f, 172 / 13.6f, PhoneKeypadView.SOFT_RIGHT, false);
		C3.add(1368 / 20.48f, 196 / 13.6f, 1940 / 20.48f, 324 / 13.6f, PhoneKeypadView.END, false);
		C3.add(108 / 20.48f, 348 / 13.6f, 680 / 20.48f, 476 / 13.6f, QwertyKeys.KEY_HOME, false);
		C3.add(1368 / 20.48f, 348 / 13.6f, 1940 / 20.48f, 476 / 13.6f, QwertyKeys.KEY_RECENTS, false);
		C3.dpad(736 / 20.48f, 32 / 13.6f, 1312 / 20.48f, 560 / 13.6f);
		final float qL = 92f, qPitch = (1864f - 9 * 14f) / 10f + 14f, qW = qPitch - 14f;
		final float[][] qRows = {{645, 795}, {813, 963}, {981, 1131}, {1149, 1299}};
		String[] qLetters = {"qwertyuiop", "asdfghjkl\b", "zxcvbnm,.\n"};
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 10; c++) {
				C3.txt((qL + c * qPitch) / 20.48f, qRows[r][0] / 13.6f, (qL + c * qPitch + qW) / 20.48f, qRows[r][1] / 13.6f, qLetters[r].charAt(c));
			}
		}
		final float by0 = qRows[3][0] / 13.6f, by1 = qRows[3][1] / 13.6f;
		C3.mod((qL) / 20.48f, by0, (qL + qW) / 20.48f, by1, 4);                       // Fn
		C3.mod((qL + qPitch) / 20.48f, by0, (qL + qPitch + qW) / 20.48f, by1, 1);       // Shift
		C3.mod((qL + 2 * qPitch) / 20.48f, by0, (qL + 2 * qPitch + qW) / 20.48f, by1, 2); // Sym
		C3.txt((qL + 3 * qPitch) / 20.48f, by0, (qL + 6 * qPitch + qW) / 20.48f, by1, ' ');
		C3.txt((qL + 7 * qPitch) / 20.48f, by0, (qL + 7 * qPitch + qW) / 20.48f, by1, '@');
		C3.txt((qL + 8 * qPitch) / 20.48f, by0, (qL + 8 * qPitch + qW) / 20.48f, by1, '?');
		C3.mod((qL + 9 * qPitch) / 20.48f, by0, (qL + 9 * qPitch + qW) / 20.48f, by1, 3);  // Ctrl
		C3.cx0 = .0156f; C3.cx1 = .984f; C3.cy0 = 0f; C3.cy1 = .99f;
		C3.navY = 612f / 1360f;
		ALL = new Chassis[]{T9K, C3};
	}

	private static Object tintFor;
	private static android.graphics.ColorFilter tintFilter;

	/** Color filter that paints the bezel and keys in the active theme's colors (null = original look). */
	public static synchronized android.graphics.ColorFilter themeFilter() {
		ru.playsoftware.j2meloader.util.Theme th = ru.playsoftware.j2meloader.util.Theme.cur;
		if (th == null) {
			tintFor = null;
			tintFilter = null;
			return null;
		}
		if (tintFor == th) return tintFilter;
		try {
			int pan = ru.playsoftware.j2meloader.util.Theme.mix(th.bg() | 0xFF000000, th.title() | 0xFF000000, 0.25f);
			int tc = ru.playsoftware.j2meloader.util.Theme.mix(pan, th.hi() | 0xFF000000, 0.45f);
			float r = ((tc >> 16) & 0xFF) / 127.5f, g = ((tc >> 8) & 0xFF) / 127.5f, b = (tc & 0xFF) / 127.5f;
			float a = 0.65f, ia = 1f - a;
			float lr = .299f * a, lg = .587f * a, lb = .114f * a;
			android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix(new float[]{
					ia + lr * r, lg * r, lb * r, 0, 0,
					lr * g, ia + lg * g, lb * g, 0, 0,
					lr * b, lg * b, ia + lb * b, 0, 0,
					0, 0, 0, 1, 0});
			tintFilter = new android.graphics.ColorMatrixColorFilter(cm);
		} catch (Throwable t) {
			tintFilter = null;
		}
		tintFor = th;
		return tintFilter;
	}

	public static Chassis byId(String id) {
		if (id != null) for (Chassis c : ALL) if (c.id.equals(id)) return c;
		return T9K;
	}

	public static Chassis[] all() {
		return ALL;
	}
}
