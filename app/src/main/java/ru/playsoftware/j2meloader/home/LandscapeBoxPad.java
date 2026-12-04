package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;

import ru.playsoftware.j2meloader.util.Theme;

/**
 * Landscape controls made of box-shaped keys, drawn over the game screen: number pad 1-9 * 0 # on the left,
 * L and R plus an 8-way pad with a fire key on the right. Every key can be moved, resized and faded
 * (Game menu > Layout editor); the keys use the keypad theme, and their letters are never stretched.
 */
public class LandscapeBoxPad extends View {
	private static final int N = 23;
	private static final int[] KEYS = new int[N];
	private static final String[] LABEL = new String[N];
	/** Direction of the arrow drawn on a key in degrees (0 = up), or -1 for a text key. */
	private static final int[] ARROW = new int[N];

	static {
		int i = 0;
		for (int d = 1; d <= 9; d++) {
			KEYS[i] = PhoneKeypadView.NUM0 + d;
			LABEL[i] = String.valueOf(d);
			ARROW[i++] = -1;
		}
		KEYS[i] = PhoneKeypadView.STAR;
		LABEL[i] = "*";
		ARROW[i++] = -1;
		KEYS[i] = PhoneKeypadView.NUM0;
		LABEL[i] = "0";
		ARROW[i++] = -1;
		KEYS[i] = PhoneKeypadView.POUND;
		LABEL[i] = "#";
		ARROW[i++] = -1;
		KEYS[i] = PhoneKeypadView.SOFT_LEFT;
		LABEL[i] = "L";
		ARROW[i++] = -1;
		KEYS[i] = PhoneKeypadView.SOFT_RIGHT;
		LABEL[i] = "R";
		ARROW[i++] = -1;
		// 8-way pad: up-left, up, up-right, left, fire, right, down-left, down, down-right
		int[] pk = {PhoneKeypadView.NUM0 + 7, PhoneKeypadView.UP, PhoneKeypadView.NUM0 + 9,
				PhoneKeypadView.LEFT, PhoneKeypadView.FIRE, PhoneKeypadView.RIGHT,
				PhoneKeypadView.NUM0 + 1, PhoneKeypadView.DOWN, PhoneKeypadView.NUM0 + 3};
		int[] pa = {315, 0, 45, 270, -1, 90, 225, 180, 135};
		for (int k = 0; k < 9; k++) {
			KEYS[i] = pk[k];
			LABEL[i] = pa[k] < 0 ? "F" : "";
			ARROW[i++] = pa[k];
		}
	}

	// per key: centre x, centre y (fractions of width / height), width and height scale, opacity
	private float[] kx = new float[N], ky = new float[N], ksx = new float[N], ksy = new float[N], kal = new float[N];
	private final ArrayDeque<float[][]> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
	private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF r = new RectF();
	private final Path path = new Path();
	private final boolean[] down = new boolean[N];
	private final SparseIntArray pointerKey = new SparseIntArray();
	private PhoneKeypadView.KeyListener listener;
	private boolean editing;
	private int sel = -1;
	private float dragDx, dragDy;
	private Runnable editListener;
	private int[] colors;
	private int slot = -1;
	private long lastAdjust;

	public LandscapeBoxPad(Context c) {
		super(c);
		line.setStyle(Paint.Style.STROKE);
		text.setTextAlign(Paint.Align.CENTER);
		text.setFakeBoldText(true);
		defaults();
		applyTheme();
	}

	public void setKeyListener(PhoneKeypadView.KeyListener l) {
		listener = l;
	}

	public void setEditListener(Runnable r) {
		editListener = r;
	}

	// ------------------------------------------------------------------ layout

	private float keyW(int i) {
		return 0.215f * getHeight() * ksx[i];
	}

	private float keyH(int i) {
		return 0.165f * getHeight() * ksy[i];
	}

	/** The arrangement from the reference picture: numbers left, L / R and the 8-way pad right. */
	private void defaults() {
		// positions are fractions; computed against a 2.1:1 screen so keys come out about square-ish
		float aspect = 2.1f;
		float cell = 0.235f / aspect; // horizontal spacing as a fraction of the width
		float left0 = 0.075f, right0 = 0.925f - 2 * cell;
		float[] rows = {0.30f, 0.48f, 0.66f, 0.84f};
		for (int d = 1; d <= 9; d++) {
			int c = (d - 1) % 3, rw = (d - 1) / 3;
			kx[d - 1] = left0 + c * cell;
			ky[d - 1] = rows[rw];
		}
		kx[9] = left0;
		ky[9] = rows[3];
		kx[10] = left0 + cell;
		ky[10] = rows[3];
		kx[11] = left0 + 2 * cell;
		ky[11] = rows[3];
		kx[12] = right0;
		ky[12] = 0.10f;
		kx[13] = right0 + 2 * cell;
		ky[13] = 0.10f;
		float[] prow = {0.30f, 0.30f, 0.30f, 0.57f, 0.57f, 0.57f, 0.84f, 0.84f, 0.84f};
		for (int k = 0; k < 9; k++) {
			kx[14 + k] = right0 + (k % 3) * cell;
			ky[14 + k] = prow[k];
		}
		for (int i = 0; i < N; i++) {
			ksx[i] = 1f;
			ksy[i] = 1f;
			kal[i] = 1f;
		}
	}

	private String prefKey() {
		return "lb_" + PhoneKeypadView.currentLayoutSlot();
	}

	/** Reads the saved arrangement of the current layout slot. */
	void load() {
		slot = PhoneKeypadView.currentLayoutSlot();
		defaults();
		String s = PadPrefs.get(getContext()).getString(prefKey(), "");
		if (s.isEmpty()) return;
		String[] p = s.split(",");
		if (p.length != N * 5) return;
		try {
			for (int i = 0; i < N; i++) {
				kx[i] = Float.parseFloat(p[i * 5]);
				ky[i] = Float.parseFloat(p[i * 5 + 1]);
				ksx[i] = Float.parseFloat(p[i * 5 + 2]);
				ksy[i] = Float.parseFloat(p[i * 5 + 3]);
				kal[i] = Float.parseFloat(p[i * 5 + 4]);
			}
		} catch (NumberFormatException e) {
			defaults();
		}
	}

	private void save() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < N; i++) {
			if (i > 0) sb.append(',');
			sb.append(kx[i]).append(',').append(ky[i]).append(',').append(ksx[i]).append(',').append(ksy[i]).append(',').append(kal[i]);
		}
		PadPrefs.get(getContext()).edit().putString(prefKey(), sb.toString()).apply();
	}

	private float[][] snap() {
		return new float[][]{kx.clone(), ky.clone(), ksx.clone(), ksy.clone(), kal.clone()};
	}

	private void restore(float[][] s) {
		kx = s[0];
		ky = s[1];
		ksx = s[2];
		ksy = s[3];
		kal = s[4];
		save();
		invalidate();
	}

	// ------------------------------------------------------------------ editing

	public void setEditing(boolean e) {
		editing = e;
		if (!e) {
			sel = -1;
			editListener = null;
		} else if (slot != PhoneKeypadView.currentLayoutSlot()) {
			load();
		}
		invalidate();
	}

	public String selectedName() {
		if (!editing || sel < 0) return null;
		return ARROW[sel] >= 0 ? "Direction key" : (LABEL[sel].equals("F") ? "Fire key" : "Key " + LABEL[sel]);
	}

	public void editAdjust(float dW, float dH, float dAlpha) {
		if (!editing || sel < 0) return;
		long now = android.os.SystemClock.uptimeMillis();
		if (now - lastAdjust > 700) { // one undo step per press, not one per repeat
			undo.push(snap());
			redo.clear();
		}
		lastAdjust = now;
		ksx[sel] = Math.max(0.4f, Math.min(3f, ksx[sel] + dW));
		ksy[sel] = Math.max(0.4f, Math.min(3f, ksy[sel] + dH));
		kal[sel] = Math.max(0.1f, Math.min(1f, kal[sel] + dAlpha));
		save();
		invalidate();
	}

	public void editReset() {
		undo.push(snap());
		redo.clear();
		defaults();
		PadPrefs.get(getContext()).edit().remove(prefKey()).apply();
		invalidate();
	}

	public void editUndo() {
		if (undo.isEmpty()) return;
		redo.push(snap());
		restore(undo.pop());
	}

	public void editRedo() {
		if (redo.isEmpty()) return;
		undo.push(snap());
		restore(redo.pop());
	}

	// ------------------------------------------------------------------ drawing

	/** Re-reads the keypad theme. */
	public void applyTheme() {
		Theme th = Theme.cur;
		if (th != null) {
			int pan = Theme.mix(th.bg() | 0xFF000000, th.title() | 0xFF000000, 0.25f);
			boolean dark = Theme.lum(pan) < 128;
			int key = Theme.mix(pan, dark ? 0xFFFFFFFF : 0xFF000000, dark ? 0.14f : 0.07f);
			int fg = dark ? 0xFFF2F4FF : 0xFF111827;
			int acc = th.hi() | 0xFF000000;
			int accFg = Theme.lum(acc) > 150 ? 0xFF111111 : 0xFFFFFFFF;
			int ln = Theme.mix(pan, fg, 0.35f);
			colors = new int[]{key, fg, acc, accFg, ln};
		} else {
			int[] v = ru.playsoftware.j2meloader.config.VkThemes.colors(0);
			colors = new int[]{v[0] | 0xFF000000, v[1] | 0xFF000000, v[2] | 0xFF000000, v[3] | 0xFF000000, v[4] | 0xFF000000};
		}
		invalidate();
	}

	private int baseAlpha() {
		try {
			return Math.max(70, Math.min(255, 255 * Integer.parseInt(android.preference.PreferenceManager
					.getDefaultSharedPreferences(getContext()).getString("pref_keypad_alpha", "100")) / 100 - 25));
		} catch (Exception e) {
			return 215;
		}
	}

	@Override
	protected void onSizeChanged(int w, int h, int ow, int oh) {
		super.onSizeChanged(w, h, ow, oh);
		if (slot != PhoneKeypadView.currentLayoutSlot()) load();
	}

	@Override
	protected void onDraw(Canvas c) {
		if (colors == null) applyTheme();
		int base = baseAlpha();
		for (int i = 0; i < N; i++) {
			float w = keyW(i), h = keyH(i);
			float s = down[i] ? 0.94f : 1f;
			float cx = kx[i] * getWidth(), cy = ky[i] * getHeight();
			r.set(cx - w * s / 2, cy - h * s / 2, cx + w * s / 2, cy + h * s / 2);
			int a = Math.round(base * kal[i]);
			float rad = Math.min(r.width(), r.height()) * 0.16f;
			int rgb = down[i] ? colors[2] : colors[0];
			int top = Theme.mix(rgb, down[i] ? 0xFF000000 : 0xFFFFFFFF, down[i] ? 0.18f : 0.20f);
			int bot = Theme.mix(rgb, 0xFF000000, down[i] ? 0.04f : 0.14f);
			fill.setStyle(Paint.Style.FILL);
			fill.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bot, Shader.TileMode.CLAMP));
			fill.setAlpha(a);
			c.drawRoundRect(r, rad, rad, fill);
			fill.setShader(null);
			line.setStrokeWidth(Math.max(2f, r.height() * 0.045f));
			line.setColor(colors[4]);
			line.setAlpha(a);
			c.drawRoundRect(r, rad, rad, line);
			int fg = down[i] ? colors[3] : colors[1];
			if (ARROW[i] >= 0) {
				float t = Math.min(r.width(), r.height()) * 0.22f;
				path.rewind();
				path.moveTo(0, -t);
				path.lineTo(-t, t * 0.7f);
				path.lineTo(t, t * 0.7f);
				path.close();
				c.save();
				c.rotate(ARROW[i], r.centerX(), r.centerY());
				c.translate(r.centerX(), r.centerY());
				fill.setColor(fg);
				fill.setAlpha(a);
				c.drawPath(path, fill);
				c.restore();
			} else {
				// the letter keeps its own size; only the box around it is stretched
				text.setTextSize(Math.min(r.width(), r.height()) * 0.52f);
				text.setColor(fg);
				text.setAlpha(a);
				c.drawText(LABEL[i], r.centerX(), r.centerY() - (text.ascent() + text.descent()) / 2f, text);
			}
			if (editing && i == sel) {
				line.setColor(0xFFFF3B30);
				line.setAlpha(255);
				line.setStrokeWidth(5f);
				c.drawRoundRect(r, rad, rad, line);
			}
		}
	}

	// ------------------------------------------------------------------ touch

	private int hit(float x, float y) {
		int best = -1;
		float bestD = Float.MAX_VALUE;
		for (int i = N - 1; i >= 0; i--) {
			float cx = kx[i] * getWidth(), cy = ky[i] * getHeight();
			float w = keyW(i), h = keyH(i);
			if (Math.abs(x - cx) <= w / 2 * 1.08f && Math.abs(y - cy) <= h / 2 * 1.08f) {
				float d = (float) Math.hypot(x - cx, y - cy);
				if (d < bestD) {
					bestD = d;
					best = i;
				}
			}
		}
		return best;
	}

	private void setDown(int i, boolean d) {
		if (i >= 0 && down[i] != d) {
			down[i] = d;
			if (listener != null) listener.onKey(KEYS[i], d ? PhoneKeypadView.ACTION_DOWN : PhoneKeypadView.ACTION_UP);
			invalidate();
		}
	}

	private boolean editTouch(MotionEvent e) {
		switch (e.getActionMasked()) {
			case MotionEvent.ACTION_DOWN: {
				sel = hit(e.getX(), e.getY());
				if (sel >= 0) {
					dragDx = kx[sel] * getWidth() - e.getX();
					dragDy = ky[sel] * getHeight() - e.getY();
					undo.push(snap());
					redo.clear();
				}
				if (editListener != null) editListener.run();
				invalidate();
				return true;
			}
			case MotionEvent.ACTION_MOVE:
				if (sel >= 0 && getWidth() > 0 && getHeight() > 0) {
					kx[sel] = Math.max(0.02f, Math.min(0.98f, (e.getX() + dragDx) / getWidth()));
					ky[sel] = Math.max(0.03f, Math.min(0.97f, (e.getY() + dragDy) / getHeight()));
					invalidate();
				}
				return true;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				if (sel >= 0) save();
				return true;
		}
		return true;
	}

	@Override
	public boolean onTouchEvent(MotionEvent e) {
		if (editing) return editTouch(e);
		int act = e.getActionMasked();
		switch (act) {
			case MotionEvent.ACTION_DOWN:
			case MotionEvent.ACTION_POINTER_DOWN: {
				int idx = e.getActionIndex();
				int h = hit(e.getX(idx), e.getY(idx));
				if (h < 0) return act != MotionEvent.ACTION_DOWN;
				pointerKey.put(e.getPointerId(idx), h);
				setDown(h, true);
				return true;
			}
			case MotionEvent.ACTION_MOVE:
				for (int p = 0; p < e.getPointerCount(); p++) {
					int id = e.getPointerId(p);
					if (pointerKey.indexOfKey(id) < 0) continue;
					int cur = pointerKey.get(id, -1);
					int h = hit(e.getX(p), e.getY(p));
					if (h != cur) {
						setDown(cur, false);
						if (h >= 0) setDown(h, true);
						pointerKey.put(id, h);
					}
				}
				return true;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_POINTER_UP:
			case MotionEvent.ACTION_CANCEL: {
				if (act == MotionEvent.ACTION_CANCEL) {
					for (int p = 0; p < pointerKey.size(); p++) setDown(pointerKey.valueAt(p), false);
					pointerKey.clear();
				} else {
					int id = e.getPointerId(e.getActionIndex());
					setDown(pointerKey.get(id, -1), false);
					pointerKey.delete(id);
				}
				return true;
			}
		}
		return true;
	}
}
