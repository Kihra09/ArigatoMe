package javax.microedition.media;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Tracks every player a game creates so they can all be stopped when the game exits (the process is no longer killed). */
public final class PlayerRegistry {
	private static final Set<Object> ALL = Collections.newSetFromMap(new WeakHashMap<Object, Boolean>());

	private PlayerRegistry() {
	}

	private static final java.util.Map<Object, Integer> SEQ = new java.util.WeakHashMap<>();
	private static int next;

	static void add(Object p) {
		synchronized (ALL) {
			ALL.add(p);
			SEQ.put(p, next++);
		}
	}

	/** Creation numbers of the players that are playing right now (kept with a save state). */
	public static int[] playingSeqs() {
		java.util.ArrayList<Object> keys = new java.util.ArrayList<>();
		java.util.ArrayList<Integer> ids = new java.util.ArrayList<>();
		synchronized (ALL) {
			for (java.util.Map.Entry<Object, Integer> e : SEQ.entrySet()) {
				keys.add(e.getKey());
				ids.add(e.getValue());
			}
		}
		java.util.ArrayList<Integer> out = new java.util.ArrayList<>();
		for (int i = 0; i < keys.size(); i++) {
			try {
				if (keys.get(i) instanceof Player && ((Player) keys.get(i)).getState() == Player.STARTED) out.add(ids.get(i));
			} catch (Throwable ignored) {
			}
		}
		int[] r = new int[out.size()];
		for (int i = 0; i < r.length; i++) r[i] = out.get(i);
		return r;
	}

	/** After a state was loaded: start the players that were playing when it was saved, and unmute. */
	public static void resume(int[] seqs) {
		setMuted(false);
		java.util.HashSet<Integer> want = new java.util.HashSet<>();
		for (int s : seqs) want.add(s);
		java.util.ArrayList<Object> list = new java.util.ArrayList<>();
		synchronized (ALL) {
			for (java.util.Map.Entry<Object, Integer> e : SEQ.entrySet()) if (want.contains(e.getValue())) list.add(e.getKey());
		}
		for (Object p : list) {
			try {
				if (p instanceof Player && ((Player) p).getState() != Player.STARTED) ((Player) p).start();
			} catch (Throwable ignored) {
			}
		}
	}

	/** Silences (or restores) every sound of this process without stopping the game. */
	public static void setMuted(boolean muted) {
		AndroidPlayer.muted = muted;
		ArrayList<Object> list;
		synchronized (ALL) {
			list = new ArrayList<>(ALL);
		}
		for (Object p : list) if (p instanceof AndroidPlayer) ((AndroidPlayer) p).refreshVolume();
	}

	public static void closeAll() {
		ArrayList<Object> list;
		synchronized (ALL) {
			list = new ArrayList<>(ALL);
			ALL.clear();
			SEQ.clear();
			next = 0;
		}
		for (Object p : list) {
			try {
				if (p instanceof Player) {
					((Player) p).close();
				} else if (p instanceof android.media.MediaPlayer) {
					android.media.MediaPlayer mp = (android.media.MediaPlayer) p;
					try {
						mp.stop();
					} catch (Throwable ignored) {
					}
					mp.release();
				}
			} catch (Throwable ignored) {
			}
		}
	}
}
