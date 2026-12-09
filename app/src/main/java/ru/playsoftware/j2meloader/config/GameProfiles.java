package ru.playsoftware.j2meloader.config;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Named copies of a game's settings and key layout, usable from the in-phone game tools. */
public final class GameProfiles {
	private GameProfiles() {
	}

	private static File gameConfigDir(String gameKey) {
		return new File(Config.getConfigsDir(), gameKey);
	}

	public static List<String> names() {
		List<Profile> l = ProfilesManager.getProfiles();
		Collections.sort(l);
		List<String> out = new ArrayList<>();
		for (Profile p : l) out.add(p.getName());
		return out;
	}

	/** Saves the game's settings and key layout under a name; returns false on error. */
	public static boolean save(String gameKey, String name) {
		String n = name.trim().replaceAll("[/\\\\:*?\"<>|]", "");
		if (n.isEmpty()) return false;
		try {
			ProfilesManager.save(new Profile(n), gameConfigDir(gameKey).getPath(), true, true);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	/** Copies a saved profile over the game's settings and key layout; the game must restart to use it. */
	public static boolean load(String gameKey, String name) {
		try {
			for (Profile p : ProfilesManager.getProfiles()) {
				if (p.getName().equals(name)) {
					ProfilesManager.load(p, gameConfigDir(gameKey).getPath(), p.hasConfig() || p.hasOldConfig(), p.hasKeyLayout());
					return true;
				}
			}
		} catch (Exception ignored) {
		}
		return false;
	}
}
