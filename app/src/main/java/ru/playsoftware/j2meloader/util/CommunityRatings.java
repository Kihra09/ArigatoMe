package ru.playsoftware.j2meloader.util;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Community compatibility ratings: compat/ratings.json in the ArigatoMe repo, built by the "Compat ratings" GitHub
 * Action from issues labeled "compat". Cached for a day; {"<jar hash>": {"w": works, "g": glitches, "b": broken}}.
 */
public final class CommunityRatings {
	private static final String URL = "https://raw.githubusercontent.com/Kihra09/ArigatoMe/master/compat/ratings.json";
	private static final long DAY = 24L * 3600 * 1000;
	private static boolean asked;

	private CommunityRatings() {
	}

	private static File cache(Context c) {
		return new File(c.getFilesDir(), "compat_ratings.json");
	}

	/** Refreshes the cache in the background, at most once a day. */
	public static synchronized void refresh(Context ctx) {
		final Context c = ctx.getApplicationContext();
		final File f = cache(c);
		if (asked || (f.isFile() && System.currentTimeMillis() - f.lastModified() < DAY)) return;
		asked = true;
		new Thread(() -> {
			File tmp = new File(f.getPath() + ".tmp");
			try {
				HttpURLConnection h = (HttpURLConnection) new URL(URL).openConnection();
				h.setConnectTimeout(8000);
				h.setReadTimeout(10000);
				h.setRequestProperty("User-Agent", "ArigatoMe");
				if (h.getResponseCode() != 200) return;
				try (InputStream in = h.getInputStream(); FileOutputStream out = new FileOutputStream(tmp)) {
					byte[] b = new byte[8192];
					int n;
					while ((n = in.read(b)) > 0) out.write(b, 0, n);
				}
				new JSONObject(readAll(tmp));
				if (!tmp.renameTo(f)) tmp.delete();
			} catch (Throwable ignored) {
				tmp.delete();
			}
		}, "compat-ratings").start();
	}

	private static String readAll(File f) throws Exception {
		try (InputStream in = new FileInputStream(f)) {
			ByteArrayOutputStream o = new ByteArrayOutputStream();
			byte[] b = new byte[8192];
			int n;
			while ((n = in.read(b)) > 0) o.write(b, 0, n);
			return o.toString("UTF-8");
		}
	}

	/** "Community: 3 works, 1 glitches, 0 broken" or "" when nobody reported this jar yet. */
	public static String summary(Context c, String hash) {
		if (hash == null) return "";
		try {
			File f = cache(c);
			if (!f.isFile()) return "";
			JSONObject e = new JSONObject(readAll(f)).optJSONObject(hash);
			if (e == null) return "";
			return "Community: " + e.optInt("w") + " works, " + e.optInt("g") + " glitches, " + e.optInt("b") + " broken";
		} catch (Throwable t) {
			return "";
		}
	}
}
