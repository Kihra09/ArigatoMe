package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import ru.playsoftware.j2meloader.util.Fonts;
import ru.playsoftware.j2meloader.util.ScreenBounds;

/** Small built-in phone apps that live inside the virtual screen: calculator, alarm, stopwatch, recorder,
 * contacts + messages, memo and calendar. */
public final class MiniApps {
	private MiniApps() {
	}

	/** URL the browser opens when it starts (set by Bookmarks, Chat, Facebook). */
	public static String pendingUrl;
	/** Settings sub-page to open straight away. */
	public static String pendingPage;
	/** Set before the screen restarts so the same Settings page comes back afterwards. */
	public static String reopenPage;

	public interface Host {
		void pick(String title, String[] items, IntConsumer cb);

		void confirm(String title, String message, Runnable yes);

		void toast(String text);

		void withAudioPermission(Runnable granted);

		void withLocationPermission(Runnable granted);

		/** Opens another built-in app by menu id. */
		default void openApp(int id) {
		}

		/** Starts the game that was played last. */
		default void continueLastGame() {
		}

		/** Starts one game by its folder name. */
		default void launchGame(String key) {
		}

		/** Installs every game found in the Received files folder. */
		default void importGames() {
		}

		default void renameGame(String key) {
		}

		default void importThemes() {
		}

		default void downloadThemes(Runnable done) {
		}

		/** A theme was applied or removed: restyle the phone. */
		default void themeApplied() {
		}

		default void deleteGame(String key) {
		}

		/** Lets the player pick a picture or GIF; the callback gets its Uri. */
		default void pickImage(java.util.function.Consumer<android.net.Uri> cb) {
		}

		/** Redraws wallpaper, menu and home screen after the look changed. */
		default void applyLook() {
		}

		/** Every installed game as {folder name, title}. */
		default java.util.List<String[]> games() {
			return new java.util.ArrayList<>();
		}
	}

	public static abstract class App extends FrameLayout {
		protected final Host host;
		protected final SharedPreferences sp;

		App(Context c, Host h) {
			super(c);
			host = h;
			sp = PreferenceManager.getDefaultSharedPreferences(c);
			setBackgroundColor(Brand.panel());
		}

		/** Label for the left soft key, or null for none. */
		public String optionsLabel() {
			return null;
		}

		public void onOptions() {
		}

		public void onNumber(int n) {
		}

		public void onOk() {
		}

		public void onMove(int dRow, int dCol) {
		}

		/** * (dir -1) and # (dir 1). */
		public void onTab(int dir) {
		}

		public void onClose() {
		}

		/** Back key: return true when handled inside the app (otherwise the app closes). */
		public boolean onBack() {
			return false;
		}

		protected TextView tv(String text, float factor, boolean bold) {
			TextView t = new TextView(getContext());
			t.setText(text);
			t.setTextColor(Brand.fg());
			t.setTypeface(bold ? Fonts.bold(getContext()) : Fonts.regular(getContext()));
			Fonts.apply(t, factor);
			return t;
		}

		protected TextView btn(String text, Runnable r) {
			TextView t = tv(text, 1f, true);
			t.setGravity(Gravity.CENTER);
			t.setTextColor(0xFFFFFFFF);
			GradientDrawable g = new GradientDrawable();
			g.setColor(Brand.cur().title);
			g.setCornerRadius(Ui.radius());
			t.setBackground(g);
			t.setMinHeight(Ui.touch());
			t.setPadding(Ui.m(), Ui.l(), Ui.m(), Ui.l());
			t.setOnClickListener(v -> r.run());
			return t;
		}

		protected LinearLayout.LayoutParams weight(float w) {
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, w);
			lp.setMargins(Ui.s(), Ui.s(), Ui.s(), Ui.s());
			return lp;
		}

		protected LinearLayout column() {
			LinearLayout l = new LinearLayout(getContext());
			l.setOrientation(LinearLayout.VERTICAL);
			l.setPadding(Ui.l(), Ui.l(), Ui.l(), Ui.l());
			return l;
		}

		protected LinearLayout row() {
			LinearLayout l = new LinearLayout(getContext());
			l.setOrientation(LinearLayout.HORIZONTAL);
			return l;
		}
	}

	/** A short message page inside the phone screen (falls back to a toast). */
	public static void message(Context c, String title, String text) {
		Context host = c;
		while (host instanceof android.content.ContextWrapper && !(host instanceof ScreenHost)) {
			host = ((android.content.ContextWrapper) host).getBaseContext();
		}
		if (host instanceof ScreenHost) ((ScreenHost) host).screenMessage(title, text);
		else android.widget.Toast.makeText(c, text, android.widget.Toast.LENGTH_LONG).show();
	}

	public static void input(Context c, String title, String init, boolean multiline, Consumer<String> ok) {
		Context host = c;
		while (host instanceof android.content.ContextWrapper && !(host instanceof ScreenHost)) {
			host = ((android.content.ContextWrapper) host).getBaseContext();
		}
		if (host instanceof ScreenHost && ((ScreenHost) host).screenInput(title, init, multiline, ok)) return;
		final EditText e = new EditText(c);
		e.setText(init);
		if (multiline) {
			e.setMinLines(4);
			e.setGravity(Gravity.TOP);
		} else {
			e.setSingleLine(true);
		}
		AlertDialog d = new AlertDialog.Builder(c).setTitle(title).setView(e)
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton(android.R.string.ok, (dd, w) -> ok.accept(e.getText().toString().trim()))
				.create();
		ScreenBounds.showContained(d);
	}

	public static App create(int id, Context c, Host h) {
		switch (id) {
			case MenuGridView.MAPS: return new OviMapsApp(c, h);
			case MenuGridView.SETTINGS: return new SettingsApp(c, h);
			case MenuGridView.THEMES: return new ThemesApp(c, h);
			case MenuGridView.ARCADE: return new ArcadeApp(c, h);
			default: return MoreApps.create(id, c, h);
		}
	}







}
