package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;

/**
 * Game info (year, genre, description, cover, screenshot) from the offline database in the app, kept up to date from the
 * j2me-metadata-db repo (see BASES).
 * Stored once per game under files/game_meta and shown on the Game tools game page.
 */
public final class GameMeta {
	private static volatile boolean running;
	private static final Handler UI = new Handler(Looper.getMainLooper());

	private GameMeta() {
	}

	private static File dir(Context c) {
		File d = new File(c.getApplicationContext().getFilesDir(), "game_meta");
		//noinspection ResultOfMethodCallIgnored
		d.mkdirs();
		return d;
	}

	/** Version of the database in use (the downloaded one, else the one bundled with the app). */
	private static String dbVer(Context c) {
		String v = PreferenceManager.getDefaultSharedPreferences(c).getString("meta_db_ver", "");
		return v.isEmpty() ? "bundled" : v;
	}

	/** True when a game's info should be looked up again: none yet, an old-style entry, a missing cover, or a newer database. */
	public static boolean stale(Context c, String game) {
		JSONObject h = get(c, game);
		if (h == null || !h.optBoolean("local")) return true;
		if (!h.optString("cp").isEmpty() && !cover(c, game).isFile()) return true;
		return !dbVer(c).equals(h.optString("dbv"));
	}

	/** Quietly refreshes every stale game in the background (no messages). */
	public static void autoRefresh(final Context ctx, final List<String[]> games, final java.util.function.Consumer<String> warn) {
		if (running) return;
		running = true;
		new Thread(() -> {
			try {
				want(games);
				syncRemote(ctx.getApplicationContext());
				want(games);
				for (String[] g : games) {
					if (stale(ctx.getApplicationContext(), g[0])) fetchNow(ctx, g[0], g[1]);
				}
			} catch (Throwable ignored) {
			} finally {
				running = false;
			}
			final String prob = problem(ctx.getApplicationContext());
			if (prob != null && warn != null) UI.post(() -> warn.accept(prob));
		}, "meta-auto").start();
	}

	public static File cover(Context c, String game) {
		return new File(dir(c), game + ".jpg");
	}

	public static JSONObject get(Context c, String game) {
		File f = new File(dir(c), game + ".json");
		if (!f.isFile()) return null;
		try (InputStream in = new java.io.FileInputStream(f)) {
			byte[] b = new byte[(int) f.length()];
			int n = in.read(b);
			return new JSONObject(new String(b, 0, Math.max(0, n), "UTF-8"));
		} catch (Exception e) {
			return null;
		}
	}


	// ---- offline database (assets/metadata.json.gz, keyed by first 16 hex of the jar SHA-1) ----
	private static java.lang.ref.WeakReference<JSONObject> dbRef;

	public static String sha16(File f) {
		try (InputStream in = new java.io.FileInputStream(f)) {
			java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
			byte[] b = new byte[8192];
			int n;
			while ((n = in.read(b)) > 0) md.update(b, 0, n);
			StringBuilder sb = new StringBuilder();
			for (byte x : md.digest()) sb.append(String.format("%02x", x));
			return sb.substring(0, 16);
		} catch (Exception e) {
			return null;
		}
	}

	private static synchronized JSONObject loadDb(Context c) {
		JSONObject cached = dbRef == null ? null : dbRef.get();
		if (cached != null) return cached;
		File f = new File(c.getApplicationContext().getFilesDir(), "metadata.json.gz");
		try {
			long upd = 0;
			try {
				upd = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
			} catch (Exception ignored) {
			}
			if (!f.isFile() || f.lastModified() < upd) {
				File part = new File(f.getPath() + ".part");
				try (InputStream in = c.getApplicationContext().getAssets().open("metadata.json.gz");
					 FileOutputStream out = new FileOutputStream(part)) {
					byte[] b = new byte[16384];
					int n;
					while ((n = in.read(b)) > 0) out.write(b, 0, n);
				}
				if (!part.renameTo(f)) throw new java.io.IOException("rename");
				PreferenceManager.getDefaultSharedPreferences(c).edit().remove("meta_db_ver").apply();
			}
			JSONObject h = readSlice(f);
			if (h != null) {
				dbRef = new java.lang.ref.WeakReference<>(h);
				loadedH = new java.util.HashSet<>(wantH);
				loadedT = new java.util.HashSet<>(wantT);
			}
			return h;
		} catch (Throwable e) {
			PreferenceManager.getDefaultSharedPreferences(c).edit().putString("meta_err", String.valueOf(e)).apply();
			return null;
		}
	}

	/**
	 * The full database has hundreds of thousands of entries (about 19 MB of text); loading it whole runs a phone
	 * out of memory. So it is read as a stream and only the useful entries are kept: ones with a cover or
	 * screenshot, and the ones that match an installed game by jar hash or by title.
	 */
	private static JSONObject readSlice(File f) throws Exception {
		JSONObject keep = new JSONObject();
		try (android.util.JsonReader r = new android.util.JsonReader(new java.io.InputStreamReader(
				new java.util.zip.GZIPInputStream(new java.io.BufferedInputStream(new java.io.FileInputStream(f), 65536)), "UTF-8"))) {
			r.beginObject();
			while (r.hasNext()) {
				if (!"h".equals(r.nextName())) {
					r.skipValue();
					continue;
				}
				r.beginObject();
				while (r.hasNext()) {
					String key = r.nextName();
					String t = "", y = "", p = "", rs = "", c = "", sp = "";
					r.beginObject();
					while (r.hasNext()) {
						String n = r.nextName();
						if (r.peek() != android.util.JsonToken.STRING) {
							r.skipValue();
							continue;
						}
						String v = r.nextString();
						switch (n) {
							case "t": t = v; break;
							case "y": y = v; break;
							case "p": p = v; break;
							case "r": rs = v; break;
							case "c": c = v; break;
							case "s": sp = v; break;
							default: break;
						}
					}
					r.endObject();
					if (!(!c.isEmpty() || !sp.isEmpty() || wantH.contains(key) || (!t.isEmpty() && wantT.contains(norm(t))))) continue;
					JSONObject o = new JSONObject();
					o.put("t", t);
					o.put("y", y);
					o.put("p", p);
					o.put("r", rs);
					o.put("c", c);
					o.put("s", sp);
					keep.put(key, o);
				}
				r.endObject();
			}
		}
		return keep;
	}

	private static final java.util.Set<String> wantH = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
	private static final java.util.Set<String> wantT = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
	private static java.util.Set<String> loadedH = new java.util.HashSet<>(), loadedT = new java.util.HashSet<>();

	/** Tells the loader which installed games to keep entries for; the database is re-read only if something new is wanted. */
	public static synchronized void want(List<String[]> games) {
		boolean grew = false;
		for (String[] g : games) {
			String hh = readHash(g[0]);
			if (hh != null && wantH.add(hh) && !loadedH.contains(hh)) grew = true;
			String nt = g[1] == null ? "" : norm(g[1]);
			if (!nt.isEmpty() && wantT.add(nt) && !loadedT.contains(nt)) grew = true;
		}
		if (grew) {
			dbRef = null;
			titleIdx = null;
		}
	}

	/** Why the game info database is not usable, or null when it is fine. */
	public static String problem(Context c) {
		android.content.SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(c);
		JSONObject db = loadDb(c.getApplicationContext());
		if (db == null) return "The database could not be read (" + sp.getString("meta_err", "unknown") + ")";
		String st = sp.getString("meta_sync", "");
		if (!st.isEmpty() && !st.equals("ok")) return st;
		return null;
	}

	/** Manual update: forces a fresh download of the database, then looks every game up again. */
	public static void forceUpdate(final Context ctx, final List<String[]> games, final MiniApps.Host host) {
		host.toast("Updating game info…");
		new Thread(() -> {
			Context c = ctx.getApplicationContext();
			synced = false;
			PreferenceManager.getDefaultSharedPreferences(c).edit().remove("meta_db_ver").apply();
			dbRef = null;
			titleIdx = null;
			want(games);
			syncRemote(c);
			dbRef = null;
			titleIdx = null;
			want(games);
			int ok = 0;
			for (String[] g : games) {
				if (fetchNow(ctx, g[0], g[1])) ok++;
			}
			final String prob = problem(c);
			final String msg = prob != null ? "Game info did NOT update:\n" + prob
					: "Game info updated (" + dbVer(c) + "). " + ok + " of " + games.size() + " games found.";
			UI.post(() -> MiniApps.message(c, "Game info", msg));
		}, "meta-force").start();
	}

	/** Remembers the jar hash next to the installed game so it can be looked up later. */
	public static void saveHash(File appDir, String hash) {
		if (hash == null) return;
		try (FileOutputStream o = new FileOutputStream(new File(appDir, "sha1.txt"))) {
			o.write(hash.getBytes("UTF-8"));
		} catch (Exception ignored) {
		}
	}

	public static String readHash(String game) {
		try {
			File f = new File(ru.playsoftware.j2meloader.config.Config.getAppDir(), game + "/sha1.txt");
			if (!f.isFile()) return null;
			try (InputStream in = new java.io.FileInputStream(f)) {
				byte[] b = new byte[64];
				int n = in.read(b);
				return n > 0 ? new String(b, 0, n, "UTF-8").trim() : null;
			}
		} catch (Throwable e) {
			return null;
		}
	}

	private static java.lang.ref.SoftReference<java.util.Map<String, JSONObject>> titleIdx;

	private static final java.util.regex.Pattern P_PAREN = java.util.regex.Pattern.compile("\\(.*?\\)|\\[.*?\\]"),
			P_SIZE = java.util.regex.Pattern.compile("\\b\\d{2,4}x\\d{2,4}\\b"),
			P_NON = java.util.regex.Pattern.compile("[^a-z0-9]+"),
			P_ART = java.util.regex.Pattern.compile("^(the|a) ");

	private static String norm(String t) {
		String x = t.toLowerCase(java.util.Locale.ROOT);
		x = P_PAREN.matcher(x).replaceAll(" ");
		x = P_SIZE.matcher(x).replaceAll(" ");
		x = P_NON.matcher(x).replaceAll(" ").trim();
		return P_ART.matcher(x).replaceFirst("");
	}

	/** Title lookup that ignores case, punctuation, sizes like (240x320) and a leading "the"; falls back to a prefix match. */
	private static synchronized JSONObject byTitle(JSONObject h, String title) {
		java.util.Map<String, JSONObject> idx = titleIdx == null ? null : titleIdx.get();
		if (idx == null) {
			idx = new java.util.HashMap<>();
			java.util.Iterator<String> it = h.keys();
			while (it.hasNext()) {
				JSONObject x = h.optJSONObject(it.next());
				if (x == null) continue;
				String n = norm(x.optString("t"));
				if (n.isEmpty()) continue;
				JSONObject old = idx.get(n);
				// prefer an entry that has a cover
				if (old == null || (old.optString("c").isEmpty() && !x.optString("c").isEmpty())) idx.put(n, x);
			}
			titleIdx = new java.lang.ref.SoftReference<>(idx);
		}
		String q = norm(title);
		if (q.isEmpty()) return null;
		JSONObject hit = idx.get(q);
		if (hit != null) return hit;
		if (q.length() < 5) return null;
		String best = null;
		for (String k : idx.keySet()) {
			if ((k.startsWith(q + " ") || q.startsWith(k + " ")) && Math.min(k.length(), q.length()) >= 5
					&& (best == null || Math.abs(k.length() - q.length()) < Math.abs(best.length() - q.length()))) best = k;
		}
		return best == null ? null : idx.get(best);
	}

	/** Offline lookup by jar hash, then by exact title. Returns true when something was stored. */
	public static boolean applyLocal(Context ctx, String game, String title) {
		Context c = ctx.getApplicationContext();
		want(java.util.Collections.singletonList(new String[]{game, title}));
		JSONObject h = loadDb(c);
		if (h == null) return false;
		JSONObject e = null;
		String hash = readHash(game);
		if (hash != null) e = h.optJSONObject(hash);
		if (e == null && title != null && !title.isEmpty()) e = byTitle(h, title);
		if (e == null || e.optString("t").isEmpty()) return false;
		try {
			JSONObject out = new JSONObject();
			out.put("title", e.optString("t"));
			out.put("year", e.optString("y"));
			out.put("genres", "");
			String pub = e.optString("p");
			out.put("publisher", pub);
			out.put("description", pub.isEmpty() ? "" : "Publisher: " + pub);
			String r = e.optString("r");
			if (!r.isEmpty()) out.put("description", out.optString("description") + (out.optString("description").isEmpty() ? "" : "\n") + "Screen " + r);
			out.put("local", true);
			out.put("dbv", dbVer(c));
			out.put("res", r);
			out.put("cp", e.optString("c"));
			out.put("sp", e.optString("s"));
			write(c, game, out);
			// Known-good screen size from the database: only for the exact same file (hash match), only as a
			// starting value, and never over a size the player already picked.
			if (hash != null && e == h.optJSONObject(hash)) {
				java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{2,4})\\s*[x\u00D7]\\s*(\\d{2,4})").matcher(r);
				if (m.find() && PreferenceManager.getDefaultSharedPreferences(c)
						.getString(ru.playsoftware.j2meloader.config.PhoneProfiles.PREF_RES_PREFIX + game, null) == null) {
					ru.playsoftware.j2meloader.config.PhoneProfiles.setGameResolution(c, game,
							Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
				}
			}
			return true;
		} catch (Exception ex) {
			return false;
		}
	}


	/** Where the metadata repo is served from: GitHub Pages first, then the raw branch (always current). */
	private static final String[] BASES = {
			"https://raw.githubusercontent.com/Kihra09/j2me-metadata-db/main",
			"https://kihra09.github.io/j2me-metadata-db"};

	/** Plain-text report of what works: each source, the database in use, and how many installed games have info. Blocking. */
	public static String diagnose(Context ctx, List<String[]> games) {
		Context c = ctx.getApplicationContext();
		StringBuilder sb = new StringBuilder();
		for (String b : bases(c)) {
			String host = b.replace("https://", "");
			try {
				java.net.HttpURLConnection h = (java.net.HttpURLConnection) new URL(b + "/version.json").openConnection();
				h.setConnectTimeout(8000);
				h.setReadTimeout(8000);
				h.setRequestProperty("User-Agent", "ArigatoMe");
				sb.append(host.length() > 34 ? host.substring(0, 34) : host).append(": HTTP ").append(h.getResponseCode()).append('\n');
			} catch (Exception e) {
				sb.append(host.length() > 34 ? host.substring(0, 34) : host).append(": ").append(e.getClass().getSimpleName())
						.append(' ').append(String.valueOf(e.getMessage())).append('\n');
			}
		}
		want(games);
		JSONObject db = loadDb(c);
		sb.append("Database: ").append(db == null ? "NOT LOADED" : db.length() + " entries kept").append(" (").append(dbVer(c)).append(")\n");
		int hashed = 0, info = 0, covers = 0;
		for (String[] g : games) {
			if (readHash(g[0]) != null) hashed++;
			JSONObject m = get(c, g[0]);
			if (m != null && m.optBoolean("local")) info++;
			if (cover(c, g[0]).isFile()) covers++;
		}
		sb.append("Installed: ").append(games.size()).append(", with file hash: ").append(hashed)
				.append(", with info: ").append(info).append(", with cover: ").append(covers);
		return sb.toString();
	}

	private static String[] bases(Context c) {
		String b = PreferenceManager.getDefaultSharedPreferences(c).getString("meta_base", "");
		if (b.isEmpty() || b.contains("kihra09.github.io") || b.contains("ArigatoMe")) return BASES;
		return new String[]{b.endsWith("/") ? b.substring(0, b.length() - 1) : b, BASES[0], BASES[1]};
	}

	/** Downloads path from the first base that has it. */
	private static boolean saveFromBases(Context c, String path, File to) {
		for (String b : bases(c)) {
			saveImage(b + path, to);
			if (to.isFile() && to.length() > 0) return true;
		}
		return false;
	}

	/** Cover and screenshot of an installed game, fetched in the background (the offline entry names the files). */
	public static void fetchImagesAsync(final Context ctx, final String game) {
		final Context c = ctx.getApplicationContext();
		new Thread(() -> {
			try {
				fetchLocalImages(c, game);
			} catch (Throwable ignored) {
			}
		}, "meta-images").start();
	}

	private static boolean synced;

	/** Once per run: pulls a newer metadata.json.gz from the GitHub Pages repo when version.json changed. */
	private static synchronized void syncRemote(Context c) {
		if (synced) return;
		synced = true;
		try {
			String v = "";
			for (String b : bases(c)) {
				try {
					java.net.HttpURLConnection h = (java.net.HttpURLConnection) new URL(b + "/version.json").openConnection();
					h.setConnectTimeout(8000);
					h.setReadTimeout(8000);
					if (h.getResponseCode() != 200) continue;
					StringBuilder sb = new StringBuilder();
					try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(h.getInputStream(), "UTF-8"))) {
						String ln;
						while ((ln = r.readLine()) != null) sb.append(ln);
					}
					v = new JSONObject(sb.toString()).optString("version", "");
					if (!v.isEmpty()) break;
				} catch (Exception ignored) {
				}
			}
			android.content.SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(c);
			if (v.isEmpty()) {
				sp.edit().putString("meta_sync", "Could not reach the database server (no internet or GitHub blocked).").apply();
				return;
			}
			if (v.equals(sp.getString("meta_db_ver", ""))) {
				sp.edit().putString("meta_sync", "ok").apply();
				return;
			}
			File tmp = new File(c.getFilesDir(), "metadata.tmp");
			saveFromBases(c, "/metadata.json.gz", tmp);
			boolean valid = false;
			if (tmp.length() > 100000) {
				try (java.util.zip.GZIPInputStream gz = new java.util.zip.GZIPInputStream(new java.io.FileInputStream(tmp))) {
					byte[] head = new byte[8];
					valid = gz.read(head) == 8 && head[0] == '{';
				} catch (Exception ignored) {
				}
			}
			if (valid && tmp.renameTo(new File(c.getFilesDir(), "metadata.json.gz"))) {
				sp.edit().putString("meta_db_ver", v).putString("meta_sync", "ok").apply();
				dbRef = null;
				titleIdx = null;
			} else {
				sp.edit().putString("meta_sync", "The database download failed or was incomplete.").apply();
				//noinspection ResultOfMethodCallIgnored
				tmp.delete();
			}
		} catch (Throwable ignored) {
		}
	}

	/** Downloads the cover and screenshot named in the offline entry from the GitHub Pages repo. */
	private static boolean fetchLocalImages(Context c, String game) {
		JSONObject m = get(c, game);
		if (m == null || !m.optBoolean("local")) return false;
		boolean any = false;
		String cp = m.optString("cp"), sp = m.optString("sp");
		if (!cp.isEmpty()) {
			File f = cover(c, game);
			if (!f.isFile()) saveFromBases(c, "/covers/" + cp, f);
			any |= f.isFile();
		}
		if (!sp.isEmpty()) {
			File f = new File(dir(c), game + "_s1.jpg");
			if (!f.isFile()) saveFromBases(c, "/screenshots/" + sp, f);
			any |= f.isFile();
		}
		return any;
	}

	/** Up to three screenshots of a game, saved next to its info. */
	public static List<File> shots(Context c, String game) {
		List<File> l = new java.util.ArrayList<>();
		for (int i = 1; i <= 3; i++) {
			File f = new File(dir(c), game + "_s" + i + ".jpg");
			if (f.isFile()) l.add(f);
		}
		return l;
	}

	private static void saveImage(String url, File to) {
		File part = new File(to.getPath() + ".part");
		try {
			java.net.HttpURLConnection h = (java.net.HttpURLConnection) new URL(url).openConnection();
			h.setConnectTimeout(10000);
			h.setReadTimeout(15000);
			h.setRequestProperty("User-Agent", "ArigatoMe");
			if (h.getResponseCode() != 200) throw new java.io.IOException("http " + h.getResponseCode());
			long want = h.getContentLengthLong();
			long got = 0;
			try (InputStream in = h.getInputStream(); FileOutputStream f = new FileOutputStream(part)) {
				byte[] b = new byte[8192];
				int n;
				while ((n = in.read(b)) > 0) {
					f.write(b, 0, n);
					got += n;
				}
			}
			if (want > 0 && got != want && h.getContentEncoding() == null) throw new java.io.IOException("short read");
			if (!part.renameTo(to)) throw new java.io.IOException("rename");
		} catch (Exception e) {
			//noinspection ResultOfMethodCallIgnored
			part.delete();
		}
	}

	/** Looks one game up and stores the result. Blocking: call from a thread. Returns true when something was saved. */
	public static boolean fetchNow(Context ctx, String game, String title) {
		Context c = ctx.getApplicationContext();
		syncRemote(c);
		boolean local = applyLocal(c, game, title);
		if (local) fetchLocalImages(c, game);
		return local;
	}

	private static void write(Context c, String game, JSONObject o) throws Exception {
		try (FileOutputStream f = new FileOutputStream(new File(dir(c), game + ".json"))) {
			f.write(o.toString().getBytes("UTF-8"));
		}
	}

	public static void fetch(final Context ctx, final String game, final String title, final MiniApps.Host host, final Runnable done) {
		host.toast("Looking up…");
		new Thread(() -> {
			final boolean ok = fetchNow(ctx, game, title);
			UI.post(() -> {
				host.toast(ok ? "Info saved" : "Not found");
				if (done != null) done.run();
			});
		}, "meta-one").start();
	}

	/** Every game that has no info yet. */
	public static void fetchAll(final Context ctx, final List<String[]> games, final MiniApps.Host host) {
		if (running) {
			host.toast("Already running");
			return;
		}
		running = true;
		host.toast("Fetching info in the background…");
		new Thread(() -> {
			int ok = 0, total = 0;
			want(games);
			JSONObject keepDb = loadDb(ctx.getApplicationContext());
			try {
				for (String[] g : games) {
					if (!stale(ctx.getApplicationContext(), g[0])) continue;
					total++;
					if (fetchNow(ctx, g[0], g[1])) ok++;
				}
				if (keepDb == null) ok += 0;
			} finally {
				running = false;
			}
			final String msg = "Game info: " + ok + " of " + total + " found";
			UI.post(() -> host.toast(msg));
		}, "meta-all").start();
	}
}
