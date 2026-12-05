package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ru.playsoftware.j2meloader.util.Theme;

import java.util.ArrayList;
import java.util.List;

import ru.playsoftware.j2meloader.util.NthTheme;

/** Themes as one standalone app: apply, delete (Options), download more, import. */
final class ThemesApp extends MoreApps.ListApp {
	private List<String> ids = new ArrayList<>();
	private final Map<String, Bitmap> thumbs = new HashMap<>();
	private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
	private View preview;
	private String previewId;
	private boolean dead;
	private final java.util.Set<String> inFlight = new java.util.HashSet<>();

	ThemesApp(Context c, MiniApps.Host h) {
		super(c, h);
		rebuild();
	}

	private static String pretty(String id) {
		return id.replace('_', ' ');
	}

	void rebuild() {
		ids = NthTheme.all(getContext());
		String active = NthTheme.activeId(getContext());
		List<String> lines = new ArrayList<>();
		lines.add((active == null ? "✓ " : "     ") + "Default");
		for (String id : ids) lines.add((id.equals(active) ? "✓ " : "     ") + pretty(id));
		lines.add("⬇  Download more themes...");
		lines.add("📂  Import themes (.nth / .zip)...");
		setRows(lines);
		icons();
	}

	private static final int TW = 72, TH = 96;

	/** Little picture of how a theme looks (title bar, list, selected row, soft keys). */
	static void mock(Canvas c, Theme t, float w, float h) {
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		Brand b = Brand.cur();
		int title = t != null ? t.title() : b.title, hi = t != null ? t.hi() : b.hi;
		int bg = t != null ? t.bg() : b.darkBg;
		int fg = t != null ? t.fg() : 0xFFFFFFFF, selFg = t != null ? t.selFg() : 0xFFFFFFFF;
		int titleFg = t != null ? t.titleFg() : 0xFFFFFFFF;
		if (t == null || !t.fill(c, t.menuBg(), 0, 0, w, h)) {
			p.setColor(bg);
			c.drawRect(0, 0, w, h, p);
		}
		float bar = h * 0.11f;
		if (t == null || !t.stretch(c, t.statusBar, 0, 0, w, bar)) {
			p.setColor(title);
			c.drawRect(0, 0, w, bar, p);
		}
		p.setTextSize(bar * 0.62f);
		p.setColor(titleFg);
		c.drawText("Games", w * 0.06f, bar * 0.72f, p);
		String[] names = {"Asphalt", "Bounce", "Gun Fever", "Snake", "Space"};
		float rh = h * 0.13f, y = bar + h * 0.02f;
		for (int i = 0; i < names.length; i++) {
			float top = y + i * rh;
			if (i == 1) {
				if (t == null || !t.stretch(c, t.listSel, 0, top, w, top + rh)) {
					p.setColor(hi);
					c.drawRect(0, top, w, top + rh, p);
				}
			}
			p.setColor(i == 1 ? selFg : fg);
			c.drawText(names[i], w * 0.08f, top + rh * 0.68f, p);
		}
		float sb = h * 0.1f;
		if (t == null || !t.stretch(c, t.softArea, 0, h - sb, w, h)) {
			p.setColor(title);
			c.drawRect(0, h - sb, w, h, p);
		}
		p.setColor(titleFg);
		p.setTextSize(sb * 0.55f);
		c.drawText("Select", w * 0.06f, h - sb * 0.3f, p);
		p.setTextAlign(Paint.Align.RIGHT);
		c.drawText("Back", w * 0.94f, h - sb * 0.3f, p);
	}

	private Bitmap thumb(Theme t) {
		Bitmap bm = Bitmap.createBitmap(TW * 2, TH * 2, Bitmap.Config.ARGB_8888);
		mock(new Canvas(bm), t, TW * 2, TH * 2);
		return bm;
	}

	private void setIcon(int row, Bitmap bm) {
		if (row < 0 || row >= rows.size() || bm == null) return;
		TextView t = rows.get(row);
		BitmapDrawable d = new BitmapDrawable(getResources(), bm);
		int h = Ui.touch() + Ui.m(), w = h * 3 / 4;
		d.setBounds(0, 0, w, h);
		t.setCompoundDrawables(d, null, null, null);
		t.setCompoundDrawablePadding(Ui.m());
	}

	private void icons() {
		setIcon(0, thumb(null));
		for (int i = 0; i < ids.size(); i++) {
			final String id = ids.get(i);
			Bitmap have = thumbs.get(id);
			if (have != null) {
				setIcon(i + 1, have);
				continue;
			}
			if (!inFlight.add(id)) continue;
			POOL.execute(() -> {
				if (dead) return;
				Bitmap bm = null;
				try {
					Theme t = NthTheme.prepare(getContext(), id);
					if (t != null) bm = thumb(t);
				} catch (Throwable ignored) {
				}
				final Bitmap fin = bm;
				post(() -> {
					inFlight.remove(id);
					if (dead || fin == null) return;
					thumbs.put(id, fin);
					int at = ids.indexOf(id);
					if (at >= 0) setIcon(at + 1, fin);
				});
			});
		}
	}

	@Override
	public void onClose() {
		dead = true;
		super.onClose();
	}

	/** Full-size picture of the theme with Apply / Back, so it can be judged before applying it. */
	private void showPreview(final String id) {
		closePreview();
		previewId = id;
		final Theme t = id == null ? null : NthTheme.prepare(getContext(), id);
		LinearLayout col = new LinearLayout(getContext());
		col.setOrientation(LinearLayout.VERTICAL);
		col.setBackgroundColor(Brand.panel());
		col.setClickable(true);
		col.setPadding(Ui.l(), Ui.m(), Ui.l(), Ui.m());
		TextView name = tv(id == null ? "Default" : pretty(id), 1f, true);
		name.setGravity(Gravity.CENTER);
		col.addView(name, new LinearLayout.LayoutParams(-1, -2));
		View mock = new View(getContext()) {
			@Override
			protected void onDraw(Canvas c) {
				float w = getWidth(), h = getHeight();
				float tw = Math.min(w, h * 0.75f), th = tw / 0.75f;
				c.save();
				c.translate((w - tw) / 2f, (h - th) / 2f);
				c.clipRect(0, 0, tw, th);
				mock(c, t, tw, th);
				c.restore();
			}
		};
		col.addView(mock, new LinearLayout.LayoutParams(-1, 0, 1f));
		LinearLayout btns = new LinearLayout(getContext());
		btns.setGravity(Gravity.CENTER);
		TextView apply = tv("Apply", 1f, true);
		TextView back = tv("Back", 1f, false);
		for (TextView b : new TextView[]{apply, back}) {
			b.setGravity(Gravity.CENTER);
			b.setMinHeight(Ui.touch());
			b.setPadding(Ui.l() * 2, Ui.m(), Ui.l() * 2, Ui.m());
			btns.addView(b);
		}
		apply.setOnClickListener(v -> applyPreview());
		back.setOnClickListener(v -> closePreview());
		col.addView(btns, new LinearLayout.LayoutParams(-1, -2));
		preview = col;
		addView(col, new LayoutParams(-1, -1));
	}

	private void closePreview() {
		if (preview != null) removeView(preview);
		preview = null;
	}

	private void applyPreview() {
		String id = previewId;
		closePreview();
		if (NthTheme.select(getContext(), id)) {
			host.themeApplied();
			rebuild();
		} else {
			host.toast("Could not load that theme");
		}
	}

	@Override
	public void onMove(int dRow, int dCol) {
		if (preview == null) super.onMove(dRow, dCol);
	}

	@Override
	public void onNumber(int n) {
		if (preview != null) {
			if (n == 5) applyPreview();
			else if (n == 0) closePreview();
		}
	}

	@Override
	public void onTab(int dir) {
	}

	@Override
	public boolean onBack() {
		if (preview != null) {
			closePreview();
			return true;
		}
		return false;
	}

	@Override
	public void onWindowFocusChanged(boolean hasWindowFocus) {
		super.onWindowFocusChanged(hasWindowFocus);
		if (hasWindowFocus) rebuild();
	}

	@Override
	public String optionsLabel() {
		return "Delete";
	}

	@Override
	public void onOptions() {
		if (preview != null) return;
		if (sel < 1 || sel > ids.size()) {
			host.toast("Pick an imported theme to delete");
			return;
		}
		final String id = ids.get(sel - 1);
		if (NthTheme.builtIn(getContext()).contains(id)) {
			host.toast("Built-in themes can't be deleted");
			return;
		}
		host.confirm("Delete theme", "Delete " + pretty(id) + "?", () -> {
			NthTheme.delete(getContext(), id);
			host.themeApplied();
			rebuild();
		});
	}

	@Override
	public void onOk() {
		if (preview != null) {
			applyPreview();
			return;
		}
		final int n = ids.size();
		if (sel == n + 1) {
			host.downloadThemes(this::rebuild);
		} else if (sel == n + 2) {
			host.importThemes();
		} else {
			showPreview(sel == 0 ? null : ids.get(sel - 1));
		}
	}
}
