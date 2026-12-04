package ru.playsoftware.j2meloader.util;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Opens .zip files and keeps only the files a given place accepts (games, music), counting the rest as skipped. */
public final class ZipSort {
	public static final Set<String> GAMES = new HashSet<>(Arrays.asList("jar", "jad", "kjx"));
	public static final Set<String> MUSIC = new HashSet<>(Arrays.asList("mp3", "wav", "mid", "midi", "ogg", "m4a", "aac", "amr", "flac", "wma"));

	public static final class Result {
		public final List<Uri> files = new ArrayList<>();
		public int fromZips;
		public int skipped;

		public String summary(String noun) {
			return files.size() + " " + noun + " added" + (skipped > 0 ? ", " + skipped + " skipped" : "");
		}
	}

	private ZipSort() {
	}

	private static String ext(String name) {
		int d = name.lastIndexOf('.');
		return d < 0 ? "" : name.substring(d + 1).toLowerCase(Locale.ROOT);
	}

	private static String base(String n) {
		n = n.replace('\\', '/');
		return n.substring(n.lastIndexOf('/') + 1);
	}

	private static String displayName(Context c, Uri u) {
		if ("content".equals(u.getScheme())) {
			try (Cursor q = c.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
				if (q != null && q.moveToFirst()) {
					String s = q.getString(0);
					if (s != null) return s;
				}
			} catch (Throwable ignored) {
			}
		}
		String s = u.getLastPathSegment();
		return s == null ? "" : base(s);
	}

	/** Plain files of an accepted type are kept as they are; zips are opened; everything else is skipped. */
	public static Result expand(Context c, List<Uri> uris, Set<String> allowed, File outDir) {
		Result r = new Result();
		if (uris == null) return r;
		FileUtils.deleteDirectory(outDir);
		//noinspection ResultOfMethodCallIgnored
		outDir.mkdirs();
		ContentResolver cr = c.getContentResolver();
		int n = 0;
		for (Uri u : uris) {
			String name = displayName(c, u);
			String e = ext(name);
			if (!e.equals("zip")) {
				if (allowed.contains(e)) r.files.add(u);
				else r.skipped++;
				continue;
			}
			try (InputStream in = cr.openInputStream(u); ZipInputStream z = new ZipInputStream(in)) {
				ZipEntry ze;
				while ((ze = z.getNextEntry()) != null) {
					if (ze.isDirectory()) continue;
					String bn = base(ze.getName());
					if (bn.isEmpty() || bn.startsWith(".") || !allowed.contains(ext(bn))) {
						r.skipped++;
						continue;
					}
					File out = new File(outDir, (n++) + "_" + bn);
					try (FileOutputStream o = new FileOutputStream(out)) {
						byte[] b = new byte[16384];
						int k;
						while ((k = z.read(b)) > 0) o.write(b, 0, k);
					}
					r.files.add(Uri.fromFile(out));
					r.fromZips++;
				}
			} catch (Throwable t) {
				r.skipped++;
			}
		}
		return r;
	}
}
