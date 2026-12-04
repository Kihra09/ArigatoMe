package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Two page dots drawn with fixed dp sizes so the Games page and the Game assistant look identical. */
public class PageDots extends View {
	private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final float d;
	private int page;

	public PageDots(Context c) {
		this(c, null);
	}

	public PageDots(Context c, AttributeSet a) {
		super(c, a);
		d = c.getResources().getDisplayMetrics().density;
	}

	public PageDots page(int n) {
		page = n;
		invalidate();
		return this;
	}

	@Override
	protected void onMeasure(int w, int h) {
		setMeasuredDimension(Math.round(30 * d), Math.round(14 * d));
	}

	@Override
	protected void onDraw(Canvas c) {
		float r = 3.5f * d, cy = getHeight() / 2f, cx = getWidth() / 2f, gap = 8f * d;
		for (int i = 0; i < 2; i++) {
			float x = cx + (i == 0 ? -gap : gap) / 1f * 0.5f + (i == 0 ? -r : r);
			boolean on = i == page;
			p.setColor(on ? Brand.fg() : Brand.fg2());
			p.setStyle(on ? Paint.Style.FILL : Paint.Style.STROKE);
			p.setStrokeWidth(1.5f * d);
			c.drawCircle(x, cy, on ? r : r - 0.75f * d, p);
		}
	}
}
