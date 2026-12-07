package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.content.Intent;
import android.net.TrafficStats;
import android.net.Uri;
import android.os.SystemClock;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Small leaf apps of the Series 40 folders. */
final class NewApps {
	private NewApps() {
	}

	static MiniApps.App create(int id, Context c, MiniApps.Host h) {
		switch (id) {
			case MenuGridView.BOOKMARKS:
				return new Bookmarks(c, h);
			case MenuGridView.GAMEASSIST:
				return new GameApps.Assistant(c, h);
			case MenuGridView.GAMEGALLERY:
				return new GameApps.Gallery(c, h);
			case MenuGridView.PHONES:
				return new PhonesApp(c, h);
			default:
				return new GameApps.Assistant(c, h);
		}
	}

	static void start(Context c, MiniApps.Host h, Intent i) {
		try {
			c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
		} catch (Exception e) {
			h.toast("Not available");
		}
	}

	static void web(MiniApps.Host h, String url) {
		MiniApps.pendingUrl = url;
		h.openApp(MenuGridView.INTERNET);
	}









	static final class Bookmarks extends MoreApps.ListApp {
		private JSONArray marks;

		Bookmarks(Context c, MiniApps.Host h) {
			super(c, h);
			load();
		}

		private void load() {
			try {
				marks = new JSONArray(sp.getString("web_marks", "[]"));
			} catch (Exception e) {
				marks = new JSONArray();
			}
			List<String> l = new ArrayList<>();
			for (int i = 0; i < marks.length(); i++) l.add(marks.optJSONObject(i).optString("t"));
			if (l.isEmpty()) l.add("No bookmarks. Open the browser first.");
			setRows(l);
		}

		@Override
		public void onOk() {
			if (sel < marks.length()) web(host, marks.optJSONObject(sel).optString("u"));
		}

		@Override
		public String optionsLabel() {
			return marks.length() > 0 ? "Options" : null;
		}

		@Override
		public void onOptions() {
			if (sel >= marks.length()) return;
			host.pick("Bookmark", new String[]{"Open", "Delete"}, w -> {
				if (w == 0) {
					onOk();
				} else if (w == 1) {
					JSONArray out = new JSONArray();
					for (int i = 0; i < marks.length(); i++) if (i != sel) out.put(marks.opt(i));
					sp.edit().putString("web_marks", out.toString()).apply();
					sel = 0;
					load();
				}
			});
		}
	}

}
