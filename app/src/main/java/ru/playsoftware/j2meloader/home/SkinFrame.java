package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.widget.FrameLayout;

/** Draws a candy-bar phone body (speaker, bezel, call and end keys) around its screen. */
public class SkinFrame extends FrameLayout {
	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF rect = new RectF();
	private final Path path = new Path();
	private boolean skin;
	private boolean land;
	private String brandText = "";
	private int ink = 0x99000000;
	private android.graphics.Typeface brandFont;

	/** Brand name printed above the screen, like on a real phone. */
	public void setBrand(String text, int panelColor) {
		brandText = text == null ? "" : text;
		int r = (panelColor >> 16) & 0xFF, g = (panelColor >> 8) & 0xFF, b = panelColor & 0xFF;
		ink = (r * 299 + g * 587 + b * 114) / 1000 > 140 ? 0xAA222222 : 0xCCFFFFFF;
		invalidate();
	}

	public SkinFrame(Context context) {
		this(context, null);
	}

	public SkinFrame(Context context, AttributeSet attrs) {
		super(context, attrs);
		setWillNotDraw(false);
	}

	private int dp(float v) {
		return Math.round(v * getResources().getDisplayMetrics().density);
	}

	private Chassis chassis;
	private final android.graphics.Rect csrc = new android.graphics.Rect();
	private final RectF cdst = new RectF();
	private final Paint cpaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

	/** Image phone body (null = the drawn candy-bar). */
	public void setChassis(Chassis c) {
		if (c == chassis) return;
		chassis = c;
		if (c == null) setSkin(skin, land);
		requestLayout();
		invalidate();
	}

	@Override
	protected void onMeasure(int wSpec, int hSpec) {
		if (chassis != null) {
			Chassis ch = chassis;
			android.graphics.Bitmap b = ch.bitmap(getContext());
			int bw = b.getWidth(), bh = b.getHeight();
			int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
			int l, r, t, bt;
			if (!ch.land) {
				float s = ch.scale(getContext(), w);
				float ox = ch.originX(getContext(), w, s);
				l = Math.round(ox + ch.sx0 * bw * s);
				r = Math.round(w - (ox + ch.sx1 * bw * s));
				t = Math.round((ch.sy0 - ch.cy0) * bh * s);
				bt = Math.round((ch.slice - ch.sy1) * bh * s);
			} else {
				float s = ch.scale(getContext(), h);
				float oy = ch.originY(getContext(), h, s);
				l = Math.round((ch.sx0 - ch.cx0) * bw * s);
				r = Math.round((ch.slice - ch.sx1) * bw * s);
				t = Math.round(oy + ch.sy0 * bh * s);
				bt = Math.round(h - (oy + ch.sy1 * bh * s));
			}
			if (l != getPaddingLeft() || r != getPaddingRight() || t != getPaddingTop() || bt != getPaddingBottom()) {
				setPadding(l, Math.max(0, t), r, Math.max(0, bt));
			}
		}
		if (chassis == null && aspect > 0f) {
			int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
			int iw = w - bl - br, ih = h - bt - bb;
			if (iw > 0 && ih > 0) {
				int ex = 0, ey = 0;
				if (iw / (float) ih > aspect) ex = Math.round((iw - ih * aspect) / 2f);
				else ey = Math.round((ih - iw / aspect) / 2f);
				if (getPaddingLeft() != bl + ex || getPaddingTop() != bt + ey
						|| getPaddingRight() != br + ex || getPaddingBottom() != bb + ey) {
					setPadding(bl + ex, bt + ey, br + ex, bb + ey);
				}
			}
		}
		super.onMeasure(wSpec, hSpec);
	}

	private void blit(android.graphics.Bitmap b, float sx0, float sy0, float sx1, float sy1,
					  float dx0, float dy0, float dx1, float dy1) {
		csrc.set(Math.round(sx0), Math.round(sy0), Math.round(sx1), Math.round(sy1));
		if (csrc.width() <= 0 || csrc.height() <= 0 || dx1 <= dx0 || dy1 <= dy0) return;
		cdst.set(dx0, dy0, dx1, dy1);
		cvs.drawBitmap(b, csrc, cdst, cpaint);
	}

	private Canvas cvs;

	private void drawChassis(Canvas c) {
		cvs = c;
		Chassis ch = chassis;
		android.graphics.Bitmap b = ch.bitmap(getContext());
		cpaint.setColorFilter(Chassis.themeFilter());
		int bw = b.getWidth(), bh = b.getHeight();
		float w = getWidth(), h = getHeight();
		float x0 = ch.sx0 * bw, x1 = ch.sx1 * bw, y0 = ch.sy0 * bh, y1 = ch.sy1 * bh, sl = ch.slice;
		if (!ch.land) {
			float s = ch.scale(getContext(), (int) w);
			float ox = ch.originX(getContext(), (int) w, s);
			float top = ch.cy0 * bh, slY = sl * bh;
			float topH = (y0 - top) * s, botH = (slY - y1) * s;
			float L = ox + x0 * s, R = ox + x1 * s;
			blit(b, 0, top, bw, y0, ox, 0, ox + bw * s, topH);
			blit(b, 0, y1, bw, slY, ox, h - botH, ox + bw * s, h);
			float m0 = y0 + (y1 - y0) * 0.08f, m1 = m0 + Math.max(2f, (y1 - y0) * 0.06f);
			blit(b, 0, m0, x0, m1, ox, topH, L, h - botH);
			blit(b, x1, m0, bw, m1, R, topH, ox + bw * s, h - botH);
		} else {
			float s = ch.scale(getContext(), (int) h);
			float oy = ch.originY(getContext(), (int) h, s);
			float left = ch.cx0 * bw, slX = sl * bw;
			float leftW = (x0 - left) * s, rightW = (slX - x1) * s;
			float T = oy + y0 * s, B = oy + y1 * s;
			blit(b, left, 0, x0, bh, 0, oy, leftW, oy + bh * s);
			blit(b, x1, 0, slX, bh, w - rightW, oy, w, oy + bh * s);
			float m0 = x0 + (x1 - x0) * 0.08f, m1 = m0 + Math.max(2f, (x1 - x0) * 0.06f);
			blit(b, m0, 0, m1, y0, leftW, oy, w - rightW, T);
			blit(b, m0, y1, m1, bh, leftW, B, w - rightW, oy + bh * s);
		}
	}

	/** One flat color for the whole phone body: bezel and keypad. */
	public static final int BODY = 0xFF44484E;
	private boolean match;

	/** Bezel drawn to match the T9 keypad picture (same body color and silver rim). */
	public void setMatch(boolean m) {
		if (m == match) return;
		match = m;
		setSkin(skin, land);
	}

	private int bl, bt, br, bb;
	private float aspect;

	private void basePad(int l, int t, int r, int b) {
		bl = l;
		bt = t;
		br = r;
		bb = b;
		setPadding(l, t, r, b);
	}

	/** Keeps the inner screen at this width/height shape, centered (0 = fill). Used for the folded home screen. */
	public void setAspect(float a) {
		if (a == aspect) return;
		aspect = a;
		if (a <= 0f && chassis == null) setPadding(bl, bt, br, bb);
		requestLayout();
		invalidate();
	}

	public void setSkin(boolean on, boolean landscape) {
		skin = on;
		land = landscape;
		if (match && skin && !land && chassis == null) {
			int sw = getResources().getDisplayMetrics().widthPixels;
			basePad(Math.round(sw * 0.055f), dp(34), Math.round(sw * 0.055f), dp(10));
			invalidate();
			return;
		}
		if (chassis != null) {
			invalidate();
			return;
		}
		if (!skin) {
			basePad(0, 0, 0, 0);
		} else if (land) {
			basePad(dp(7), dp(9), dp(7), dp(9));
		} else {
			basePad(dp(14), dp(42), dp(14), dp(10));
		}
		invalidate();
	}

	private void drawMatched(Canvas c, float w, float h) {
		c.drawColor(0xFF1A2330);
		BezelArt.portrait(this, c, w, h, getPaddingLeft(), getPaddingTop(), w - getPaddingRight(),
				h - getPaddingBottom(), brandText, ink, brandFont());
	}

	private android.graphics.Typeface brandFont() {
		if (brandFont == null) {
			try {
				brandFont = android.graphics.Typeface.createFromAsset(getContext().getAssets(), "Pacifico-Regular.ttf");
			} catch (Exception e) {
				brandFont = android.graphics.Typeface.DEFAULT_BOLD;
			}
		}
		return brandFont;
	}


	private Runnable quick;
	private final RectF qr = new RectF();
	private boolean qDown;

	/** Round swap button on the top left of the bezel; tapping it runs r. Null hides it. */
	public void setQuickSwitch(Runnable r) {
		quick = r;
		invalidate();
	}

	private boolean quickRect() {
		if (quick == null || getPaddingTop() < dp(30)) return false;
		float s = dp(34);
		float left = dp(20);
		float cy = Math.min(dp(22), getPaddingTop() * 0.5f);
		qr.set(left, cy - s / 2f, left + s, cy + s / 2f);
		// a bigger invisible touch area around the drawn button
		qt.set(qr.left - dp(8), 0, qr.right + dp(8), Math.max(qr.bottom + dp(6), dp(44)));
		return true;
	}

	private final RectF qt = new RectF();

	@Override
	public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
		if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && quickRect() && qt.contains(e.getX(), e.getY())) {
			qDown = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean onTouchEvent(android.view.MotionEvent e) {
		if (!qDown) return super.onTouchEvent(e);
		switch (e.getActionMasked()) {
			case android.view.MotionEvent.ACTION_DOWN:
				invalidate();
				break;
			case android.view.MotionEvent.ACTION_UP:
				qDown = false;
				invalidate();
				if (quickRect() && qt.contains(e.getX(), e.getY()) && quick != null) {
					performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
					quick.run();
				}
				break;
			case android.view.MotionEvent.ACTION_CANCEL:
				qDown = false;
				invalidate();
				break;
			default:
				break;
		}
		return true;
	}

	@Override
	protected void onDraw(Canvas c) {
		drawBody(c);
		if (!quickRect()) return;
		// drawn like the keypad keys: steel gradient, light border, white icon
		paint.setStyle(Paint.Style.FILL);
		paint.setColorFilter(Chassis.themeFilter());
		paint.setShader(new LinearGradient(0, qr.top, 0, qr.bottom, qDown ? 0xFF2C2F34 : 0xFF535860,
				qDown ? 0xFF3A3E44 : 0xFF2C2F34, Shader.TileMode.CLAMP));
		c.drawRoundRect(qr, dp(9), dp(9), paint);
		paint.setShader(null);
		paint.setColorFilter(null);
		paint.setStyle(Paint.Style.STROKE);
		paint.setStrokeWidth(dp(1.2f));
		paint.setColor(0xFFA8ACB2);
		c.drawRoundRect(qr, dp(9), dp(9), paint);
		paint.setStyle(Paint.Style.FILL);
		android.graphics.drawable.Drawable d = androidx.core.content.ContextCompat.getDrawable(getContext(),
				ru.playsoftware.j2meloader.R.drawable.ic_bar_switch);
		if (d != null) {
			d = d.mutate();
			int in = dp(7);
			d.setBounds(Math.round(qr.left) + in, Math.round(qr.top) + in, Math.round(qr.right) - in, Math.round(qr.bottom) - in);
			d.setTint(0xFFF0F2F6);
			d.draw(c);
		}
	}

	private void drawBody(Canvas c) {
		if (chassis != null) {
			c.drawColor(Chassis.panel());
			drawChassis(c);
			return;
		}
		if (!skin) {
			return;
		}
		float w = getWidth();
		float h = getHeight();
		if (!land) {
			drawMatched(c, w, h);
			return;
		}
		BezelArt.landscape(this, c, w, h, getPaddingLeft(), getPaddingTop(), w - getPaddingRight(), h - getPaddingBottom());
		if (true) return;
		paint.setStyle(Paint.Style.FILL);
		paint.setColor(0xFF000000);
		rect.set(getPaddingLeft() - dp(3), getPaddingTop() - dp(3),
				w - getPaddingRight() + dp(3), h - getPaddingBottom() + dp(3));
		c.drawRoundRect(rect, dp(8), dp(8), paint);
		if (land) {
			return;
		}
		// glossy faceplate on the upper bezel: soft light gradient plus a diagonal shine
		float top = getPaddingTop() - dp(3);
		paint.setShader(new LinearGradient(0, 0, 0, top,
				0x66FFFFFF, 0x0DFFFFFF, Shader.TileMode.CLAMP));
		rect.set(dp(4), dp(3), w - dp(4), top);
		c.drawRoundRect(rect, dp(14), dp(14), paint);
		paint.setShader(null);
		c.save();
		c.clipRect(dp(4), dp(3), w - dp(4), top);
		path.reset();
		path.moveTo(w * 0.08f, top);
		path.lineTo(w * 0.34f, 0);
		path.lineTo(w * 0.52f, 0);
		path.lineTo(w * 0.26f, top);
		path.close();
		paint.setColor(0x26FFFFFF);
		c.drawPath(path, paint);
		path.reset();
		path.moveTo(w * 0.60f, top);
		path.lineTo(w * 0.72f, 0);
		path.lineTo(w * 0.78f, 0);
		path.lineTo(w * 0.66f, top);
		path.close();
		paint.setColor(0x16FFFFFF);
		c.drawPath(path, paint);
		c.restore();
		// earpiece slot
		paint.setColor(0x66000000);
		rect.set(w / 2f - dp(34), dp(9), w / 2f + dp(34), dp(14));
		c.drawRoundRect(rect, dp(3), dp(3), paint);
		if (!brandText.isEmpty()) {
			if (brandFont == null) {
				try {
					brandFont = android.graphics.Typeface.createFromAsset(getContext().getAssets(), "Pacifico-Regular.ttf");
				} catch (Exception e) {
					brandFont = android.graphics.Typeface.DEFAULT_BOLD;
				}
			}
			paint.setColor(ink);
			paint.setTextAlign(Paint.Align.CENTER);
			paint.setTypeface(brandFont);
			paint.setTextSize(dp(17));
			c.drawText(brandText, w / 2f, dp(35), paint);
			paint.setTypeface(null);
		}
	}
}
