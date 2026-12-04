package ru.playsoftware.j2meloader.home;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import ru.playsoftware.j2meloader.util.NthTheme;

/** Themes as one standalone app: apply, delete (Options), download more, import. */
final class ThemesApp extends MoreApps.ListApp {
	private List<String> ids = new ArrayList<>();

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
		final int n = ids.size();
		if (sel == n + 1) {
			host.downloadThemes(this::rebuild);
		} else if (sel == n + 2) {
			host.importThemes();
		} else if (NthTheme.select(getContext(), sel == 0 ? null : ids.get(sel - 1))) {
			host.themeApplied();
			rebuild();
		} else {
			host.toast("Could not load that theme");
		}
	}
}
