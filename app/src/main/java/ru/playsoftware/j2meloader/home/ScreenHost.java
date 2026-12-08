package ru.playsoftware.j2meloader.home;

/** A screen that can show Nokia-style menus inside the phone display instead of Android popups. */
public interface ScreenHost {
	void screenMenu(String title, String[] items, int selected, java.util.function.IntConsumer onPick);

	/** Left soft key of the list just shown becomes an action on the highlighted row (e.g. Options). */
	default void screenLeftAction(String label, java.util.function.IntConsumer act) {
	}

	default void screenIcons(int... ids) {
	}

	void screenConfirm(String title, String message, Runnable onYes);

	/** Text entry inside the phone screen (number keys type with multi-tap, # deletes). False if this host cannot. */
	default boolean screenInput(String title, String init, boolean multiline, java.util.function.Consumer<String> ok) {
		return false;
	}

	void screenMessage(String title, String message);

	default void screenToast(String text) {
	}

	/** Shows a short notice inside the phone screen; false if this host cannot. */
	default boolean toast(CharSequence text) {
		return false;
	}
}
