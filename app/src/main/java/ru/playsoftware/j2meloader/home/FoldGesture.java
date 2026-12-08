package ru.playsoftware.j2meloader.home;

import android.view.MotionEvent;
import android.view.View;

/**
 * Fullscreen swipe, the same on the home screen and in games: swipe up from the bottom edge to fold the keypad
 * (fullscreen), swipe down from the bottom edge to bring it back.
 */
public final class FoldGesture {
	public interface Host {
		boolean folded();

		void setFolded(boolean folded);
	}

	private final View root;
	private final Host host;
	private final float zone, need;
	private float x0, y0;
	private boolean cand, taken;

	public FoldGesture(View root, Host host) {
		this.root = root;
		this.host = host;
		float d = root.getResources().getDisplayMetrics().density;
		zone = 80 * d;
		need = 40 * d;
	}

	/** Call first in dispatchTouchEvent. Returns true when the swipe is ours; cancelChildren cancels the touch already given to views. */
	public boolean onTouch(MotionEvent ev, Runnable cancelChildren) {
		switch (ev.getActionMasked()) {
			case MotionEvent.ACTION_DOWN: {
				int[] r = new int[2];
				root.getLocationOnScreen(r);
				float bottom = r[1] + root.getHeight();
				x0 = ev.getRawX();
				y0 = ev.getRawY();
				taken = false;
				cand = y0 >= bottom - zone && y0 <= bottom;
				break;
			}
			case MotionEvent.ACTION_MOVE:
				if (cand && !taken && ev.getPointerCount() == 1) {
					float dy = ev.getRawY() - y0, dx = Math.abs(ev.getRawX() - x0);
					boolean f = host.folded();
					if ((!f && -dy > need && -dy > dx * 1.2f) || (f && dy > need && dy > dx * 1.2f)) {
						taken = true;
						cand = false;
						cancelChildren.run();
						host.setFolded(!f);
					}
				}
				break;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				cand = false;
				if (taken) {
					taken = false;
					return true;
				}
				break;
			default:
				break;
		}
		return taken;
	}
}
