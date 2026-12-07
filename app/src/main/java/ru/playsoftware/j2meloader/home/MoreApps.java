package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/** To-do list, timer, converter, world clock, log, equalizer and the internet browser. */
public final class MoreApps {
	private MoreApps() {
	}

	public static MiniApps.App create(int id, Context c, MiniApps.Host h) {
		switch (id) {
			case MenuGridView.INTERNET: return new BrowserApp(c, h);
			case MenuGridView.RADIO: return new RadioApp(c, h);
			default: return NewApps.create(id, c, h);
		}
	}

	// ---------------------------------------------------------------- list base
	abstract static class ListApp extends MiniApps.App {
		protected final LinearLayout box;
		private final ScrollView sv;
		protected int sel;
		protected final List<TextView> rows = new ArrayList<>();

		ListApp(Context c, MiniApps.Host h) {
			super(c, h);
			sv = new ScrollView(c);
			box = column();
			sv.addView(box, new LayoutParams(-1, -2));
			addView(sv, new LayoutParams(-1, -1));
		}

		protected void setRows(List<String> lines) {
			box.removeAllViews();
			rows.clear();
			for (int i = 0; i < lines.size(); i++) {
				final int idx = i;
				TextView t = tv(lines.get(i), 1f, false);
				t.setMinHeight(Ui.touch());
				t.setGravity(android.view.Gravity.CENTER_VERTICAL);
				t.setPadding(Ui.l(), Ui.m(), Ui.l(), Ui.m());
				t.setOnClickListener(v -> {
					sel = idx;
					highlight();
					onOk();
				});
				rows.add(t);
				box.addView(t, new LinearLayout.LayoutParams(-1, -2));
			}
			if (sel >= rows.size()) sel = Math.max(0, rows.size() - 1);
			highlight();
		}

		protected void highlight() {
			for (int i = 0; i < rows.size(); i++) {
				TextView t = rows.get(i);
				boolean on = i == sel;
				t.setBackgroundColor(on ? Brand.cur().title : 0);
				t.setTextColor(on ? 0xFFFFFFFF : Brand.fg());
			}
			if (sel >= 0 && sel < rows.size()) {
				final TextView t = rows.get(sel);
				sv.post(() -> sv.smoothScrollTo(0, Math.max(0, t.getTop() - sv.getHeight() / 3)));
			}
		}

		@Override
		public void onMove(int dRow, int dCol) {
			int d = dRow != 0 ? dRow : dCol;
			if (rows.isEmpty() || d == 0) return;
			sel = Math.max(0, Math.min(rows.size() - 1, sel + d));
			highlight();
		}

		@Override
		public String optionsLabel() {
			return "Options";
		}
	}






	// ---------------------------------------------------------------- Equalizer
	public static final class EqApp extends ListApp {
		static final String[] NAMES = {"Normal", "Bass boost", "Rock", "Pop", "Jazz", "Classical", "Treble boost", "Vocal"};
		private static final float[][] CURVE = {
				{0, 0, 0, 0, 0}, {1, .6f, 0, 0, 0}, {.7f, .3f, -.2f, .4f, .7f}, {-.2f, .3f, .6f, .3f, -.2f},
				{.5f, .2f, -.3f, .2f, .5f}, {.5f, .3f, -.2f, .3f, .6f}, {0, 0, 0, .6f, 1}, {-.3f, 0, .7f, .5f, -.1f}};
		private static android.media.audiofx.Equalizer eq;

		EqApp(Context c, MiniApps.Host h) {
			super(c, h);
			sel = sp.getInt("eq_preset", 0);
			build();
		}

		private void build() {
			int cur = sp.getInt("eq_preset", 0);
			List<String> l = new ArrayList<>();
			for (int i = 0; i < NAMES.length; i++) l.add((i == cur ? "✓ " : "   ") + NAMES[i]);
			setRows(l);
		}

		@Override
		public void onOk() {
			sp.edit().putInt("eq_preset", sel).apply();
			build();
			host.toast(NAMES[sel] + " (applies to the music player)");
		}

		@Override
		public String optionsLabel() {
			return null;
		}

		/** Called by the music player when playback starts. */
		public static synchronized void attach(Context c, int session) {
			release();
			try {
				eq = new android.media.audiofx.Equalizer(0, session);
				int preset = androidx.preference.PreferenceManager.getDefaultSharedPreferences(c).getInt("eq_preset", 0);
				short bands = eq.getNumberOfBands();
				short[] r = eq.getBandLevelRange();
				float[] cv = CURVE[Math.max(0, Math.min(CURVE.length - 1, preset))];
				for (short b = 0; b < bands; b++) {
					float rel = cv[Math.min(4, b * 5 / Math.max(1, bands))];
					int lvl = (int) (r[0] + (rel + 1f) / 2f * (r[1] - r[0]));
					eq.setBandLevel(b, (short) Math.max(r[0], Math.min(r[1], lvl)));
				}
				eq.setEnabled(true);
			} catch (Throwable t) {
				eq = null;
			}
		}

		public static synchronized void release() {
			try {
				if (eq != null) eq.release();
			} catch (Throwable ignored) {
			}
			eq = null;
		}
	}

}
