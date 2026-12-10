package javax.microedition.lcdui;

import android.graphics.Bitmap;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import javax.microedition.shell.AppClassLoader;
import javax.microedition.shell.MicroActivity;

/**
 * Save states like PPSSPP: freeze the game at a frame boundary, copy every static field reachable from the
 * game's classes (a heap snapshot) plus its saved data, and later restore both.
 * Not a VM snapshot: thread stacks, timers and audio players are not saved. When the direct restore fails the
 * recorded key presses are replayed instead.
 */
public final class StateHook {
	private static final String TAG = "StateHook";
	private static volatile boolean freeze;
	private static int parked;
	private static volatile boolean replaying;
	private static volatile long freezeAt;
	private static final java.util.concurrent.atomic.AtomicBoolean busy = new java.util.concurrent.atomic.AtomicBoolean();
	private static final Object gate = new Object();
	private static final List<long[]> keyLog = new ArrayList<>();
	private static volatile long t0 = SystemClock.uptimeMillis();

	private StateHook() {
	}

	/** Called once per rendered frame; the game thread waits here while a snapshot is taken. */
	public static void frameGate() {
		if (freeze && Looper.myLooper() != Looper.getMainLooper()) {
			synchronized (gate) {
				parked++;
				gate.notifyAll();
				try {
					while (freeze) {
						try {
							gate.wait(1000L);
						} catch (InterruptedException ignored) {
						}
						// safety: never keep the game frozen for more than 20 seconds
						if (!menuPause && SystemClock.uptimeMillis() - freezeAt > 20000L) freeze = false;
					}
				} finally {
					parked--;
				}
			}
		}
	}

	private static boolean freezeNow(long timeoutMs) {
		synchronized (gate) {
			freeze = true;
			freezeAt = SystemClock.uptimeMillis();
			long end = SystemClock.uptimeMillis() + timeoutMs;
			try {
				while (parked == 0) {
					long left = end - SystemClock.uptimeMillis();
					if (left <= 0) return false;
					gate.wait(left);
				}
				gate.wait(40L);
				return true;
			} catch (InterruptedException e) {
				return false;
			}
		}
	}

	/** Pause menu: the game parks at its next frame until {@link #resume()}. */
	private static volatile boolean menuPause;

	public static void pause() {
		synchronized (gate) {
			menuPause = true;
			freeze = true;
		}
	}

	public static void resume() {
		thaw();
	}

	private static void thaw() {
		synchronized (gate) {
			menuPause = false;
			freeze = false;
			gate.notifyAll();
		}
	}

	public static void recordKey(int type, int keyCode) {
		if (replaying) return;
		synchronized (keyLog) {
			if (keyLog.size() < 50000) keyLog.add(new long[]{SystemClock.uptimeMillis() - t0, type, keyCode});
		}
	}

	/** Call when a game starts: the key log begins again. */
	public static void gameStarted() {
		thaw();
		t0 = SystemClock.uptimeMillis();
		synchronized (keyLog) {
			keyLog.clear();
		}
	}

	/** True when this slot holds a real snapshot (older slots only hold the game's saved data). */
	public static boolean hasSnapshot(File slotDir) {
		return new File(slotDir, "state.bin").isFile();
	}

	/** Where the saved data of a slot is kept. */
	public static File dataOf(File slotDir) {
		return hasSnapshot(slotDir) ? new File(slotDir, "data") : slotDir;
	}

	private static List<Class<?>> gameClasses() {
		AppClassLoader l = AppClassLoader.getInstance();
		List<Class<?>> out = new ArrayList<>();
		if (l == null) return out;
		for (String n : l.classNames()) {
			Class<?> c = l.peek(n);
			if (c != null) out.add(c);
		}
		Collections.sort(out, (a, b) -> a.getName().compareTo(b.getName()));
		return out;
	}

	public interface Done {
		void done(boolean ok, String message);
	}

	/** Saves the running game into {@code dir}; {@code done} runs on a background thread. */
	public static void save(final MicroActivity a, final File dir, final File thumb, final Done done) {
		if (!busy.compareAndSet(false, true)) {
			if (done != null) done.done(false, "Already saving or loading");
			return;
		}
		final File tmp = new File(dir.getParentFile(), dir.getName() + ".tmp");
		Thread t = new Thread(null, () -> {
			boolean ok = false;
			String msg;
			boolean atFrame = freezeNow(1500L);
			try {
				deleteTree(tmp);
				tmp.mkdirs();
				StateCodec.Report rep = new StateCodec.Report();
				Object[] extras = {javax.microedition.shell.MidletThread.liveMidlet(), a.getCurrent()};
				byte[] snap = StateCodec.capture(gameClasses(), new StateCodec.DefaultFilter(null), rep, extras);
				write(new File(tmp, "state.bin"), snap);
				new File(tmp, "data").mkdirs();
				copyTree(a.dataDirectory(), new File(tmp, "data"), true);
				writeKeys(new File(tmp, "keys.bin"));
				Properties p = new Properties();
				p.setProperty("time", String.valueOf(System.currentTimeMillis()));
				p.setProperty("bytes", String.valueOf(snap.length));
				p.setProperty("atFrame", String.valueOf(atFrame));
				StringBuilder au = new StringBuilder();
				for (int q : javax.microedition.media.PlayerRegistry.playingSeqs()) au.append(au.length() == 0 ? "" : ",").append(q);
				p.setProperty("audio", au.toString());
				try (OutputStream o = new FileOutputStream(new File(tmp, "meta.properties"))) {
					p.store(o, null);
				}
				// only now replace the old slot, so a failed save never destroys a good one
				deleteTree(dir);
				if (!tmp.renameTo(dir)) throw new IOException("could not finish the slot");
				dir.setLastModified(System.currentTimeMillis());
				ok = true;
				msg = "Saved";
			} catch (Throwable e) {
				Log.e(TAG, "save", e);
				msg = "Could not save: " + e;
				deleteTree(tmp);
			}
			thaw();
			try {
				if (ok) thumbnail(a, thumb);
			} finally {
				busy.set(false);
			}
			if (done != null) done.done(ok, msg);
		}, "StateHook-save", 64L << 20);
		t.start();
	}

	private static void thumbnail(MicroActivity a, final File out) {
		if (out == null) return;
		Displayable d = a.getCurrent();
		if (!(d instanceof Canvas)) return;
		try {
			Bitmap b = ((Canvas) d).getScreenShot().blockingGet();
			try (OutputStream o = new FileOutputStream(out)) {
				Bitmap sm = Bitmap.createScaledBitmap(b, Math.max(1, b.getWidth() / 3), Math.max(1, b.getHeight() / 3), true);
				sm.compress(Bitmap.CompressFormat.PNG, 90, o);
			}
		} catch (Throwable e) {
			Log.w(TAG, "thumbnail", e);
		}
	}

	/** After the game was started again with the slot's data in place: put the saved objects back. */
	public static void restoreAfterStart(final MicroActivity a, final File slotDir, final Done done) {
		if (!busy.compareAndSet(false, true)) {
			if (done != null) done.done(false, "Already saving or loading");
			return;
		}
		if (done != null) done.done(true, "Restoring state\u2026");
		Thread t = new Thread(null, () -> {
			String msg;
			boolean ok = false;
			try {
				byte[] snap = read(new File(slotDir, "state.bin"));
				List<long[]> keys = readKeys(new File(slotDir, "keys.bin"));
				if (!waitFor(a, 20000L)) throw new IOException("the game never showed a screen");
				boolean direct = true;
				try {
					Thread.sleep(700L);
					restoreFrozen(a, snap);
				} catch (Throwable e) {
					Log.e(TAG, "direct restore failed, replaying keys", e);
					direct = false;
				}
				if (!direct) {
					replaying = true;
					long prev = 0;
					for (long[] k : keys) {
						Thread.sleep(Math.min(3000L, Math.max(0L, k[0] - prev)));
						prev = k[0];
						Displayable d = a.getCurrent();
						if (d instanceof Canvas) {
							Canvas c = (Canvas) d;
							int code = (int) k[2];
							if (k[1] == 0) c.postKeyPressed(code);
							else if (k[1] == 1) c.postKeyRepeated(code);
							else c.postKeyReleased(code);
						}
					}
					replaying = false;
					Thread.sleep(1200L);
					restoreFrozen(a, snap);
				}
				Displayable d2 = a.getCurrent();
				if (d2 instanceof Canvas) ((Canvas) d2).repaint();
				ok = true;
				msg = "Loaded";
				resumeAudio(slotDir);
			} catch (Throwable e) {
				Log.e(TAG, "load", e);
				msg = "Could not load: " + e;
			} finally {
				replaying = false;
				thaw();
				busy.set(false);
			}
			if (done != null) done.done(ok, msg);
		}, "StateHook-load", 64L << 20);
		t.start();
	}

	private static void resumeAudio(File slotDir) {
		try {
			Properties p = new Properties();
			try (java.io.InputStream i = new java.io.FileInputStream(new File(slotDir, "meta.properties"))) {
				p.load(i);
			}
			String a = p.getProperty("audio", "");
			String[] parts = a.isEmpty() ? new String[0] : a.split(",");
			int[] seqs = new int[parts.length];
			for (int k = 0; k < seqs.length; k++) seqs[k] = Integer.parseInt(parts[k].trim());
			javax.microedition.media.PlayerRegistry.resume(seqs);
		} catch (Throwable e) {
			Log.w(TAG, "audio resume", e);
			javax.microedition.media.PlayerRegistry.setMuted(false);
		}
	}

	private static void restoreFrozen(MicroActivity a, byte[] snap) throws IOException, IllegalAccessException {
		freezeNow(5000L);
		try {
			Object[] extras = {javax.microedition.shell.MidletThread.liveMidlet(), a.getCurrent()};
			StateCodec.restore(snap, AppClassLoader.getInstance(), new StateCodec.DefaultFilter(null), new StateCodec.Report(), extras);
		} finally {
			thaw();
		}
	}

	private static boolean waitFor(MicroActivity a, long ms) throws InterruptedException {
		long end = SystemClock.uptimeMillis() + ms;
		while (SystemClock.uptimeMillis() < end) {
			if ((a.getCurrent() instanceof Canvas) && a.isVisible()) return true;
			Thread.sleep(50L);
		}
		return false;
	}

	private static void writeKeys(File f) throws IOException {
		List<long[]> copy;
		synchronized (keyLog) {
			copy = new ArrayList<>(keyLog);
		}
		ByteArrayOutputStream b = new ByteArrayOutputStream();
		DataOutputStream o = new DataOutputStream(b);
		o.writeInt(copy.size());
		for (long[] k : copy) {
			o.writeLong(k[0]);
			o.writeByte((int) k[1]);
			o.writeInt((int) k[2]);
		}
		o.flush();
		write(f, b.toByteArray());
	}

	private static List<long[]> readKeys(File f) throws IOException {
		List<long[]> r = new ArrayList<>();
		if (!f.exists()) return r;
		try (DataInputStream in = new DataInputStream(new FileInputStream(f))) {
			int n = in.readInt();
			for (int i = 0; i < n; i++) r.add(new long[]{in.readLong(), in.readByte(), in.readInt()});
		}
		return r;
	}

	private static void write(File f, byte[] data) throws IOException {
		try (OutputStream o = new FileOutputStream(f)) {
			o.write(data);
		}
	}

	private static byte[] read(File f) throws IOException {
		try (InputStream in = new FileInputStream(f)) {
			ByteArrayOutputStream b = new ByteArrayOutputStream();
			byte[] buf = new byte[16384];
			int n;
			while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
			return b.toByteArray();
		}
	}

	private static void copyTree(File from, File to, boolean skipCache) throws IOException {
		if (!from.exists()) return;
		if (from.isDirectory()) {
			if (skipCache && from.getName().equals("cache")) return;
			to.mkdirs();
			File[] kids = from.listFiles();
			if (kids != null) for (File k : kids) copyTree(k, new File(to, k.getName()), skipCache);
			return;
		}
		write(to, read(from));
	}

	private static void deleteTree(File f) {
		File[] kids = f.listFiles();
		if (kids != null) for (File k : kids) deleteTree(k);
		f.delete();
	}
}
