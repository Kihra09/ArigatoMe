package ru.playsoftware.j2meloader.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ru.playsoftware.j2meloader.util.Fonts;

/** A small arcade on every phone: Blob Dash, Snek and Pop 2048, with levels, a daily challenge and badges. */
final class ArcadeApp extends MiniApps.App {
	static final int BG = 0xFF1A1030, BG2 = 0xFF2B1A55, PINK = 0xFFFF5FB0, LAV = 0xFFB9A2FF, CYAN = 0xFF5EEAF2,
			YEL = 0xFFFFE066, INK = 0xFFFFFFFF, DIM = 0xFFB7A9DA;

	private final ScrollView sv;
	private final LinearLayout box;
	private GameView game;
	private String page = "menu";

	ArcadeApp(Context c, MiniApps.Host h) {
		super(c, h);
		setBackgroundColor(BG);
		sv = new ScrollView(c);
		box = new LinearLayout(c);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding(Fonts.f(14), Fonts.f(10), Fonts.f(14), Fonts.f(14));
		sv.addView(box, new LayoutParams(-1, -2));
		addView(sv, new LayoutParams(-1, -1));
		for (String m : Progress.update(c)) host.toast(m);
		menu();
	}

	// ------------------------------------------------------------ helpers
	private TextView label(String t, float size, int color, boolean bold) {
		TextView v = tv(t, size, bold);
		v.setTextColor(color);
		return v;
	}

	/** Title with a pink and a cyan ghost, like a glitching stream overlay. */
	private View glitchTitle(String text) {
		final String t = text;
		View v = new View(getContext()) {
			@Override
			protected void onDraw(Canvas cv) {
				Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
				p.setTypeface(Fonts.bold(getContext()));
				p.setTextSize(Fonts.t(30));
				float y = getHeight() * 0.75f, d = Fonts.f(2);
				p.setColor(CYAN);
				cv.drawText(t, d, y, p);
				p.setColor(PINK);
				cv.drawText(t, -d + Fonts.f(2), y, p);
				p.setColor(INK);
				cv.drawText(t, Fonts.f(2), y, p);
			}
		};
		v.setLayoutParams(new LinearLayout.LayoutParams(-1, Fonts.f(44)));
		return v;
	}

	private View card(int fill) {
		LinearLayout l = new LinearLayout(getContext());
		l.setOrientation(LinearLayout.VERTICAL);
		android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
		g.setColor(fill);
		g.setCornerRadius(Fonts.f(14));
		l.setBackground(g);
		l.setPadding(Fonts.f(12), Fonts.f(10), Fonts.f(12), Fonts.f(10));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
		lp.topMargin = Fonts.f(8);
		l.setLayoutParams(lp);
		return l;
	}

	private View levelBar(long xp) {
		final float frac = Progress.levelFraction(xp);
		View v = new View(getContext()) {
			@Override
			protected void onDraw(Canvas cv) {
				Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
				RectF r = new RectF(0, 0, getWidth(), getHeight());
				p.setColor(0x44FFFFFF);
				cv.drawRoundRect(r, getHeight() / 2f, getHeight() / 2f, p);
				p.setShader(new LinearGradient(0, 0, getWidth(), 0, PINK, YEL, Shader.TileMode.CLAMP));
				cv.drawRoundRect(new RectF(0, 0, Math.max(getHeight(), getWidth() * frac), getHeight()),
						getHeight() / 2f, getHeight() / 2f, p);
			}
		};
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Fonts.f(10));
		lp.topMargin = Fonts.f(4);
		v.setLayoutParams(lp);
		return v;
	}

	private TextView pill(String t, final Runnable r) {
		TextView v = label(t, 1f, 0xFF2B1A55, true);
		v.setGravity(android.view.Gravity.CENTER);
		android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
		g.setColor(PINK);
		g.setCornerRadius(Fonts.f(20));
		v.setBackground(g);
		v.setMinHeight(Fonts.f(40));
		v.setPadding(Fonts.f(12), Fonts.f(6), Fonts.f(12), Fonts.f(6));
		v.setOnClickListener(x -> r.run());
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
		lp.topMargin = Fonts.f(8);
		v.setLayoutParams(lp);
		return v;
	}

	// ------------------------------------------------------------ pages
	private void menu() {
		page = "menu";
		game = null;
		box.removeAllViews();
		sv.setVisibility(VISIBLE);
		Context c = getContext();
		box.addView(glitchTitle("FREE GAMES"));
		long xp = Progress.xp(c);
		int lv = Progress.level(xp);
		View head = card(BG2);
		((LinearLayout) head).addView(label("♥ Level " + lv + "   " + xp + " XP", 1f, YEL, true));
		((LinearLayout) head).addView(levelBar(xp));
		TextView next = label((Progress.xpFor(lv + 1) - xp) + " XP to level " + (lv + 1)
				+ "   ·   " + Progress.unlockedCount(c) + " of " + Progress.ACHS.length + " badges", 0.7f, DIM, false);
		((LinearLayout) head).addView(next);
		box.addView(head);
		View ch = card(BG2);
		boolean done = Progress.challengeDone(c);
		((LinearLayout) ch).addView(label((done ? "✓ " : "★ ") + "Daily challenge", 0.8f, done ? CYAN : PINK, true));
		((LinearLayout) ch).addView(label(Progress.challengeText(c) + (done ? "  (done!)" : "  (+40 XP)"), 0.9f, INK, false));
		box.addView(ch);
		box.addView(pill("🐰 Blob Dash   best " + Progress.best(c, "runner") + " m", () -> start(new RunnerView(c))));
		box.addView(pill("🐍 Snek   best " + Progress.best(c, "snake"), () -> start(new SnakeView(c))));
		box.addView(pill("✨ Pop 2048   best " + Progress.best(c, "t2048"), () -> start(new PopView(c))));
		box.addView(pill("🎵 Beat Stream   best " + Progress.best(c, "beat"), () -> start(new BeatView(c))));
		box.addView(pill("🏃 Stream Run   best " + Progress.best(c, "strun") + " m", () -> start(new StreamRunView(c))));
		box.addView(pill("🏎 Neon Racer   best " + Progress.best(c, "racer") + " pts", () -> start(new RacerView(c))));
		box.addView(pill("🏅 Badges", this::badges));
		TextView tip = label("Swipe or use the keys: 2 up, 8 down, 4 left, 6 right, 5 jump or OK. Beat Stream: tap the top or bottom half, or press 2 / 8.", 0.65f, DIM, false);
		tip.setPadding(0, Fonts.f(10), 0, 0);
		box.addView(tip);
	}

	private void badges() {
		page = "badges";
		box.removeAllViews();
		Context c = getContext();
		box.addView(glitchTitle("BADGES"));
		for (Progress.Ach a : Progress.ACHS) {
			boolean got = Progress.unlocked(c, a.id);
			View k = card(BG2);
			((LinearLayout) k).addView(label((got ? "★ " : "☆ ") + a.name, 0.95f, got ? YEL : DIM, true));
			((LinearLayout) k).addView(label(a.desc, 0.75f, got ? INK : DIM, false));
			box.addView(k);
		}
		sv.scrollTo(0, 0);
	}

	private void start(GameView g) {
		page = "game";
		game = g;
		sv.setVisibility(GONE);
		addView(g, new LayoutParams(-1, -1));
		g.begin(new Runnable() {
			@Override
			public void run() {
				close();
			}
		}, msgs -> {
			for (String m : msgs) host.toast(m);
		});
	}

	private void close() {
		if (game != null) {
			game.stopLoop();
			removeView(game);
			game = null;
		}
		menu();
	}

	@Override
	public boolean onBack() {
		if (game != null || !"menu".equals(page)) {
			close();
			return true;
		}
		return false;
	}

	@Override
	public void onMove(int dRow, int dCol) {
		if (game != null) game.key(dCol, dRow);
		else sv.smoothScrollBy(0, dRow * Fonts.f(60));
	}

	@Override
	public void onOk() {
		if (game != null) game.tap();
	}

	@Override
	public void onNumber(int n) {
		if (game == null) return;
		if (n == 2) game.key(0, -1);
		else if (n == 8) game.key(0, 1);
		else if (n == 4) game.key(-1, 0);
		else if (n == 6) game.key(1, 0);
		else if (n == 5) game.tap();
	}

	@Override
	public void onClose() {
		if (game != null) game.stopLoop();
	}

	// ------------------------------------------------------------ games
	abstract static class GameView extends View {
		interface Msgs {
			void say(List<String> m);
		}

		final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		final Random rnd = new Random();
		final Handler ui = new Handler(Looper.getMainLooper());
		private Runnable exit;
		private Msgs msgs;
		private boolean running;
		private long last;
		private float dx, dy;
		boolean over;
		float t;
		final String id, title;

		GameView(Context c, String id, String title) {
			super(c);
			this.id = id;
			this.title = title;
			p.setTypeface(Fonts.bold(c));
		}

		void begin(Runnable exit, Msgs msgs) {
			this.exit = exit;
			this.msgs = msgs;
			reset();
			running = true;
			last = System.nanoTime();
			postOnAnimation(this::frame);
		}

		void stopLoop() {
			running = false;
		}

		private void frame() {
			if (!running) return;
			long now = System.nanoTime();
			float d = Math.min(0.05f, (now - last) / 1e9f);
			last = now;
			t += d;
			if (getWidth() > 0 && !over) step(d);
			invalidate();
			postOnAnimation(this::frame);
		}

		/** Records the result; shows new badges and the challenge. */
		void finish(int score) {
			over = true;
			Progress.score(getContext(), id, score);
			List<String> news = Progress.update(getContext());
			if (!news.isEmpty() && msgs != null) msgs.say(news);
		}

		abstract void reset();

		abstract void step(float dt);

		abstract void key(int dx, int dy);

		abstract void tap();

		void leave() {
			if (exit != null) exit.run();
		}

		@Override
		public boolean onTouchEvent(MotionEvent e) {
			if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
				dx = e.getX();
				dy = e.getY();
				return true;
			}
			if (e.getActionMasked() == MotionEvent.ACTION_UP) {
				float mx = e.getX() - dx, my = e.getY() - dy, min = Fonts.f(28);
				if (Math.abs(mx) < min && Math.abs(my) < min) {
					if (e.getY() < Fonts.f(34) && e.getX() > getWidth() - Fonts.f(60)) leave();
					else tapAt(e.getX(), e.getY());
				} else if (Math.abs(mx) > Math.abs(my)) {
					key(mx > 0 ? 1 : -1, 0);
				} else {
					key(0, my > 0 ? 1 : -1);
				}
				return true;
			}
			return true;
		}

		void tapAt(float x, float y) {
			tap();
		}

		// shared drawing
		void backdrop(Canvas cv) {
			int w = getWidth(), h = getHeight();
			p.setShader(new LinearGradient(0, 0, 0, h, 0xFF2B1A55, 0xFF140A28, Shader.TileMode.CLAMP));
			cv.drawRect(0, 0, w, h, p);
			p.setShader(null);
			// pixel stars
			p.setColor(0x66FFFFFF);
			for (int i = 0; i < 24; i++) {
				float x = (i * 97 % 100) / 100f * w, y = (i * 53 % 100) / 100f * h * 0.7f;
				float s = Fonts.f(2) + (i % 3);
				if (((int) (t * 2) + i) % 5 != 0) cv.drawRect(x, y, x + s, y + s, p);
			}
		}

		void scan(Canvas cv) {
			p.setColor(0x14000000);
			for (int y = 0; y < getHeight(); y += Fonts.f(4)) cv.drawRect(0, y, getWidth(), y + Fonts.f(1), p);
		}

		void glitchText(Canvas cv, String s, float x, float y, float size, boolean center) {
			p.setTextSize(size);
			p.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
			float d = Fonts.f(2);
			p.setColor(CYAN);
			cv.drawText(s, x + d, y, p);
			p.setColor(PINK);
			cv.drawText(s, x - d, y, p);
			p.setColor(INK);
			cv.drawText(s, x, y, p);
			p.setTextAlign(Paint.Align.LEFT);
		}

		void topBar(Canvas cv, String left) {
			p.setColor(0x88000000);
			cv.drawRect(0, 0, getWidth(), Fonts.f(30), p);
			p.setTextSize(Fonts.t(14));
			p.setColor(YEL);
			cv.drawText(left, Fonts.f(10), Fonts.f(21), p);
			p.setColor(INK);
			p.setTextAlign(Paint.Align.RIGHT);
			cv.drawText("✕ back", getWidth() - Fonts.f(10), Fonts.f(21), p);
			p.setTextAlign(Paint.Align.LEFT);
		}

		void overlay(Canvas cv, String big, String small) {
			p.setColor(0xAA140A28);
			cv.drawRect(0, 0, getWidth(), getHeight(), p);
			glitchText(cv, big, getWidth() / 2f, getHeight() * 0.42f, Fonts.f(30), true);
			p.setColor(INK);
			p.setTextSize(Fonts.t(15));
			p.setTextAlign(Paint.Align.CENTER);
			cv.drawText(small, getWidth() / 2f, getHeight() * 0.42f + Fonts.f(34), p);
			p.setColor(YEL);
			cv.drawText("tap or press 5 to play again", getWidth() / 2f, getHeight() * 0.42f + Fonts.f(60), p);
			p.setTextAlign(Paint.Align.LEFT);
		}
	}

	// ------------------------------------------------------------ Blob Dash
	static final class RunnerView extends GameView {
		private float py, vy, dist, speed, nextObs, nextHeart;
		private int hearts, jumps;
		private float squash;
		private final List<float[]> obs = new ArrayList<>(), pick = new ArrayList<>();
		private int score;
		private boolean record;
		private static final String[] CHAT = {"so cute!!", "go go go", "kyaa~", "don't trip!", "wow", "jump!!", "1000 watching", "nice run"};

		RunnerView(Context c) {
			super(c, "runner", "Blob Dash");
		}

		@Override
		void reset() {
			py = 0;
			vy = 0;
			dist = 0;
			speed = 1f;
			nextObs = 1.2f;
			nextHeart = 0.8f;
			hearts = 0;
			jumps = 0;
			score = 0;
			over = false;
			record = false;
			obs.clear();
			pick.clear();
		}

		private float unit() {
			return getHeight() * 0.09f;
		}

		@Override
		void step(float dt) {
			float u = unit();
			float v = u * 7f * speed; // world speed in px/s
			dist += v * dt;
			speed = 1f + dist / (u * 260f);
			if (speed > 2.4f) speed = 2.4f;
			vy -= u * 38f * dt;
			py += vy * dt;
			if (py <= 0) {
				py = 0;
				vy = 0;
				jumps = 0;
			}
			squash = Math.max(0, squash - dt * 4f);
			nextObs -= dt;
			nextHeart -= dt;
			int w = getWidth();
			if (nextObs <= 0) {
				float hh = u * (0.8f + rnd.nextFloat() * 0.9f);
				obs.add(new float[]{w + u, u * 0.9f, hh});
				nextObs = (1.0f + rnd.nextFloat() * 1.1f) / speed + 0.35f;
			}
			if (nextHeart <= 0) {
				pick.add(new float[]{w + u, u * (1.4f + rnd.nextFloat() * 2.2f)});
				nextHeart = 0.9f + rnd.nextFloat() * 1.4f;
			}
			float px = w * 0.2f, r = u * 0.55f;
			for (int i = obs.size() - 1; i >= 0; i--) {
				float[] o = obs.get(i);
				o[0] -= v * dt;
				if (o[0] < -u * 2) {
					obs.remove(i);
					continue;
				}
				// block box vs the blob's circle (a little forgiving)
				if (px + r * 0.7f > o[0] && px - r * 0.7f < o[0] + o[1] && py < o[2] - r * 0.25f) {
					score = (int) (dist / (u * 0.5f)) + hearts * 5;
					record = Progress.score(getContext(), id, score);
					finish(score);
					return;
				}
			}
			for (int i = pick.size() - 1; i >= 0; i--) {
				float[] k = pick.get(i);
				k[0] -= v * dt;
				if (k[0] < -u) {
					pick.remove(i);
					continue;
				}
				if (Math.abs(k[0] - px) < r + u * 0.3f && Math.abs(k[1] - (py + r)) < r + u * 0.4f) {
					pick.remove(i);
					hearts++;
				}
			}
		}

		@Override
		void key(int dx, int dy) {
			if (dy < 0) tap();
		}

		@Override
		void tap() {
			if (over) {
				reset();
				return;
			}
			if (jumps < 2) {
				vy = unit() * (jumps == 0 ? 15.5f : 13f);
				jumps++;
				squash = 1f;
			}
		}

		@Override
		protected void onDraw(Canvas cv) {
			int w = getWidth(), h = getHeight();
			float u = unit(), ground = h * 0.8f;
			backdrop(cv);
			// far hills
			p.setColor(0x33B9A2FF);
			for (int i = 0; i < 6; i++) {
				float x = ((i * w / 4f) - (dist * 0.15f) % (w * 1.5f)) ;
				if (x < -w) x += w * 1.5f;
				cv.drawCircle(x, ground + u, u * 3f, p);
			}
			// ground
			p.setColor(0xFF2B1A55);
			cv.drawRect(0, ground, w, h, p);
			p.setColor(CYAN);
			cv.drawRect(0, ground, w, ground + Fonts.f(3), p);
			p.setColor(0x44FF5FB0);
			float dash = u * 1.5f, off = (dist % dash);
			for (float x = -off; x < w; x += dash) cv.drawRect(x, ground + u * 0.6f, x + dash * 0.5f, ground + u * 0.7f, p);
			// glitch blocks
			for (float[] o : obs) {
				float l = o[0], r = o[0] + o[1], b = ground, tp = ground - o[2];
				p.setColor(CYAN);
				cv.drawRoundRect(new RectF(l + Fonts.f(2), tp, r + Fonts.f(2), b), Fonts.f(4), Fonts.f(4), p);
				p.setColor(PINK);
				cv.drawRoundRect(new RectF(l - Fonts.f(2), tp, r - Fonts.f(2), b), Fonts.f(4), Fonts.f(4), p);
				p.setColor(0xFF2B1A55);
				cv.drawRoundRect(new RectF(l, tp + Fonts.f(2), r, b), Fonts.f(4), Fonts.f(4), p);
				p.setColor(LAV);
				p.setTextSize(u * 0.6f);
				p.setTextAlign(Paint.Align.CENTER);
				cv.drawText("!", (l + r) / 2f, tp + u * 0.7f, p);
				p.setTextAlign(Paint.Align.LEFT);
			}
			// hearts
			for (float[] k : pick) {
				p.setColor(PINK);
				p.setTextSize(u * 0.9f);
				p.setTextAlign(Paint.Align.CENTER);
				cv.drawText("♥", k[0], ground - k[1], p);
				p.setTextAlign(Paint.Align.LEFT);
			}
			// the blob
			float px = w * 0.2f, r = u * 0.55f, cy = ground - py - r;
			float sx = 1f + 0.25f * squash, sy = 1f - 0.2f * squash;
			cv.save();
			cv.scale(sx, sy, px, ground - py);
			p.setColor(LAV);
			cv.drawCircle(px, cy, r, p);
			p.setColor(0x33000000);
			cv.drawCircle(px, cy + r * 0.3f, r * 0.7f, p);
			p.setColor(LAV);
			cv.drawCircle(px, cy, r * 0.95f, p);
			p.setColor(0xFF2B1A55);
			cv.drawCircle(px - r * 0.35f, cy - r * 0.1f, r * 0.13f, p);
			cv.drawCircle(px + r * 0.35f, cy - r * 0.1f, r * 0.13f, p);
			p.setColor(0x99FF5FB0);
			cv.drawCircle(px - r * 0.6f, cy + r * 0.2f, r * 0.17f, p);
			cv.drawCircle(px + r * 0.6f, cy + r * 0.2f, r * 0.17f, p);
			p.setColor(PINK);
			p.setTextSize(r * 0.9f);
			p.setTextAlign(Paint.Align.CENTER);
			cv.drawText("♥", px, cy - r * 1.05f, p);
			p.setTextAlign(Paint.Align.LEFT);
			cv.restore();
			// fake stream chat
			p.setTextSize(Fonts.t(12));
			for (int i = 0; i < 3; i++) {
				int idx = ((int) (t / 2.5f) + i) % CHAT.length;
				float age = (t / 2.5f) % 1f;
				int a = (int) (255 * (i == 2 ? 1 - age : i == 0 ? age : 1) * 0.8f);
				p.setColor((a << 24) | 0x5EEAF2);
				cv.drawText("♥ " + CHAT[idx], w - Fonts.f(120), Fonts.f(52) + i * Fonts.f(16), p);
			}
			scan(cv);
			int shown = (int) (dist / (u * 0.5f));
			topBar(cv, "Blob Dash   " + shown + " m   ♥ " + hearts);
			if (over) overlay(cv, record ? "NEW BEST!" : "OH NO!", score + " m   best " + Progress.best(getContext(), id));
		}
	}

	// ------------------------------------------------------------ Snek
	static final class SnakeView extends GameView {
		private static final int COLS = 12;
		private int rows = 14, dirX, dirY, nextX, nextY, score;
		private final ArrayList<int[]> body = new ArrayList<>();
		private int fx, fy, sx = -1, sy = -1;
		private float tick, starLeft;
		private boolean record;

		SnakeView(Context c) {
			super(c, "snake", "Snek");
		}

		private float cell() {
			return Math.min(getWidth() / (float) COLS, (getHeight() - Fonts.f(34)) / (float) rows);
		}

		@Override
		void reset() {
			body.clear();
			body.add(new int[]{5, 7});
			body.add(new int[]{4, 7});
			body.add(new int[]{3, 7});
			dirX = 1;
			dirY = 0;
			nextX = 1;
			nextY = 0;
			score = 0;
			over = false;
			record = false;
			sx = sy = -1;
			starLeft = 0;
			food();
		}

		private void food() {
			for (int tries = 0; tries < 200; tries++) {
				fx = rnd.nextInt(COLS);
				fy = rnd.nextInt(rows);
				boolean hit = false;
				for (int[] b : body) if (b[0] == fx && b[1] == fy) hit = true;
				if (!hit) return;
			}
		}

		@Override
		void step(float dt) {
			if (getHeight() > 0) {
				int r = (int) ((getHeight() - Fonts.f(34)) / (getWidth() / (float) COLS));
				if (r != rows && r >= 8) {
					rows = r;
					if (body.get(0)[1] >= rows) reset();
				}
			}
			if (starLeft > 0) {
				starLeft -= dt;
				if (starLeft <= 0) sx = sy = -1;
			}
			tick += dt;
			float every = Math.max(0.08f, 0.2f - score * 0.003f);
			if (tick < every) return;
			tick = 0;
			dirX = nextX;
			dirY = nextY;
			int[] head = body.get(0);
			int nx = (head[0] + dirX + COLS) % COLS, ny = (head[1] + dirY + rows) % rows;
			for (int i = 0; i < body.size() - 1; i++) {
				int[] b = body.get(i);
				if (b[0] == nx && b[1] == ny) {
					record = Progress.score(getContext(), id, score);
					finish(score);
					return;
				}
			}
			body.add(0, new int[]{nx, ny});
			boolean ate = false;
			if (nx == fx && ny == fy) {
				score++;
				ate = true;
				food();
				if (score % 5 == 0 && sx < 0) {
					do {
						sx = rnd.nextInt(COLS);
						sy = rnd.nextInt(rows);
					} while (sx == fx && sy == fy);
					starLeft = 6f;
				}
			} else if (nx == sx && ny == sy) {
				score += 3;
				ate = true;
				sx = sy = -1;
			}
			if (!ate) body.remove(body.size() - 1);
		}

		@Override
		void key(int dx, int dy) {
			if (over) return;
			if (dx != 0 && dirX == 0) {
				nextX = dx;
				nextY = 0;
			} else if (dy != 0 && dirY == 0) {
				nextX = 0;
				nextY = dy;
			}
		}

		@Override
		void tap() {
			if (over) reset();
		}

		@Override
		protected void onDraw(Canvas cv) {
			int w = getWidth(), h = getHeight();
			backdrop(cv);
			float cs = cell(), ox = (w - cs * COLS) / 2f, oy = Fonts.f(34);
			// board
			p.setColor(0x33FFFFFF);
			cv.drawRoundRect(new RectF(ox, oy, ox + cs * COLS, oy + cs * rows), Fonts.f(8), Fonts.f(8), p);
			p.setColor(0x14FFFFFF);
			for (int x = 0; x < COLS; x++) for (int y = 0; y < rows; y++) {
				if ((x + y) % 2 == 0) cv.drawRect(ox + x * cs, oy + y * cs, ox + (x + 1) * cs, oy + (y + 1) * cs, p);
			}
			// food and star
			float pulse = 1f + 0.12f * (float) Math.sin(t * 6);
			p.setColor(PINK);
			p.setTextSize(cs * 0.95f * pulse);
			p.setTextAlign(Paint.Align.CENTER);
			cv.drawText("♥", ox + (fx + 0.5f) * cs, oy + (fy + 0.8f) * cs, p);
			if (sx >= 0) {
				p.setColor(YEL);
				cv.drawText("★", ox + (sx + 0.5f) * cs, oy + (sy + 0.8f) * cs, p);
			}
			p.setTextAlign(Paint.Align.LEFT);
			// body, lavender to cyan
			int n = body.size();
			for (int i = n - 1; i >= 0; i--) {
				int[] b = body.get(i);
				float f = n <= 1 ? 0 : i / (float) (n - 1);
				p.setColor(mix(LAV, CYAN, f));
				float rr = cs * (i == 0 ? 0.5f : 0.44f);
				cv.drawCircle(ox + (b[0] + 0.5f) * cs, oy + (b[1] + 0.5f) * cs, rr, p);
			}
			int[] hd = body.get(0);
			float hx = ox + (hd[0] + 0.5f) * cs, hy = oy + (hd[1] + 0.5f) * cs;
			p.setColor(0xFF2B1A55);
			cv.drawCircle(hx - cs * 0.17f + dirX * cs * 0.08f, hy - cs * 0.08f + dirY * cs * 0.08f, cs * 0.07f, p);
			cv.drawCircle(hx + cs * 0.17f + dirX * cs * 0.08f, hy - cs * 0.08f + dirY * cs * 0.08f, cs * 0.07f, p);
			p.setColor(0x99FF5FB0);
			cv.drawCircle(hx - cs * 0.3f, hy + cs * 0.12f, cs * 0.08f, p);
			cv.drawCircle(hx + cs * 0.3f, hy + cs * 0.12f, cs * 0.08f, p);
			scan(cv);
			topBar(cv, "Snek   ♥ " + score + "   best " + Progress.best(getContext(), id));
			if (over) overlay(cv, record ? "NEW BEST!" : "BONK!", score + " hearts   best " + Progress.best(getContext(), id));
		}
	}

	static int mix(int a, int b, float f) {
		int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
		int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
		int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	// ------------------------------------------------------------ Pop 2048
	static final class PopView extends GameView {
		private final int[][] g = new int[4][4];
		private int score, bestTile;
		private boolean record;

		PopView(Context c) {
			super(c, "t2048", "Pop 2048");
		}

		@Override
		void reset() {
			for (int[] r : g) java.util.Arrays.fill(r, 0);
			score = 0;
			bestTile = 0;
			over = false;
			record = false;
			add();
			add();
		}

		private void add() {
			List<int[]> free = new ArrayList<>();
			for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) if (g[y][x] == 0) free.add(new int[]{x, y});
			if (free.isEmpty()) return;
			int[] c = free.get(rnd.nextInt(free.size()));
			g[c[1]][c[0]] = rnd.nextInt(10) == 0 ? 4 : 2;
		}

		@Override
		void step(float dt) {
		}

		/** Slides one line towards index 0; returns true when something changed. */
		private boolean slide(int[] line) {
			int[] out = new int[4];
			int n = 0;
			boolean merged = false;
			for (int v : line) {
				if (v == 0) continue;
				if (n > 0 && out[n - 1] == v && !merged) {
					out[n - 1] = v * 2;
					score += v * 2;
					merged = true;
				} else {
					out[n++] = v;
					merged = false;
				}
			}
			boolean ch = false;
			for (int i = 0; i < 4; i++) {
				if (line[i] != out[i]) ch = true;
				line[i] = out[i];
			}
			return ch;
		}

		@Override
		void key(int dx, int dy) {
			if (over) return;
			boolean moved = false;
			for (int i = 0; i < 4; i++) {
				int[] line = new int[4];
				for (int k = 0; k < 4; k++) {
					int idx = (dx > 0 || dy > 0) ? 3 - k : k;
					line[k] = dx != 0 ? g[i][idx] : g[idx][i];
				}
				if (slide(line)) moved = true;
				for (int k = 0; k < 4; k++) {
					int idx = (dx > 0 || dy > 0) ? 3 - k : k;
					if (dx != 0) g[i][idx] = line[k];
					else g[idx][i] = line[k];
				}
			}
			if (!moved) return;
			add();
			for (int[] r : g) for (int v : r) bestTile = Math.max(bestTile, v);
			if (!canMove()) {
				record = Progress.score(getContext(), id, bestTile);
				finish(bestTile);
			}
			invalidate();
		}

		private boolean canMove() {
			for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
				if (g[y][x] == 0) return true;
				if (x < 3 && g[y][x] == g[y][x + 1]) return true;
				if (y < 3 && g[y][x] == g[y + 1][x]) return true;
			}
			return false;
		}

		@Override
		void tap() {
			if (over) reset();
		}

		private int tileColor(int v) {
			switch (v) {
				case 2: return LAV;
				case 4: return CYAN;
				case 8: return PINK;
				case 16: return YEL;
				case 32: return mix(PINK, YEL, 0.5f);
				case 64: return mix(CYAN, LAV, 0.5f);
				default: return mix(PINK, LAV, 0.4f + Math.min(0.5f, v / 4096f));
			}
		}

		@Override
		protected void onDraw(Canvas cv) {
			int w = getWidth(), h = getHeight();
			backdrop(cv);
			float side = Math.min(w - Fonts.f(24), h - Fonts.f(90));
			float ox = (w - side) / 2f, oy = Fonts.f(48), gap = side * 0.03f, cs = (side - gap * 5) / 4f;
			p.setColor(0x44FFFFFF);
			cv.drawRoundRect(new RectF(ox, oy, ox + side, oy + side), Fonts.f(12), Fonts.f(12), p);
			for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
				float l = ox + gap + x * (cs + gap), tp = oy + gap + y * (cs + gap);
				RectF r = new RectF(l, tp, l + cs, tp + cs);
				int v = g[y][x];
				p.setColor(v == 0 ? 0x22FFFFFF : tileColor(v));
				cv.drawRoundRect(r, Fonts.f(10), Fonts.f(10), p);
				if (v != 0) {
					p.setColor(0xFF2B1A55);
					String s = String.valueOf(v);
					p.setTextSize(cs * (s.length() <= 2 ? 0.5f : s.length() == 3 ? 0.4f : 0.3f));
					p.setTextAlign(Paint.Align.CENTER);
					cv.drawText(s, r.centerX(), r.centerY() + p.getTextSize() * 0.35f, p);
					p.setTextAlign(Paint.Align.LEFT);
				}
			}
			p.setColor(DIM);
			p.setTextSize(Fonts.t(13));
			p.setTextAlign(Paint.Align.CENTER);
			cv.drawText("swipe to slide and join the same numbers", w / 2f, oy + side + Fonts.f(24), p);
			p.setTextAlign(Paint.Align.LEFT);
			scan(cv);
			topBar(cv, "Pop 2048   score " + score + "   best " + Progress.best(getContext(), id));
			if (over) overlay(cv, record ? "NEW BEST!" : "NO MOVES!", "biggest " + bestTile + "   best " + Progress.best(getContext(), id));
		}
	}

	// ------------------------------------------------------------ Beat Stream (endless rhythm)
	static final class BeatView extends GameView {
		private static final float TRAVEL = 1.6f;
		private final List<float[]> notes = new ArrayList<>(); // {time left until the hit line, lane 0 ground / 1 air}
		private float hp, beatClock, bpmT, flash, pulse;
		private int combo, maxCombo, score, perfects, lastLane;
		private String judge = "";
		private float judgeAge = 9f, bounce;
		private boolean record;
		private static final String[] CHAT = {"on beat!!", "so good", "PERFECT", "my ears <3", "don't miss", "kyaa~", "send hearts", "she's live!"};

		BeatView(Context c) {
			super(c, "beat", "Beat Stream");
		}

		@Override
		void reset() {
			notes.clear();
			hp = 100f;
			combo = 0;
			maxCombo = 0;
			score = 0;
			perfects = 0;
			beatClock = 0.8f;
			bpmT = 0f;
			over = false;
			record = false;
			judge = "";
			judgeAge = 9f;
			lastLane = 0;
		}

		private float bpm() {
			return 108f + Math.min(62f, bpmT * 0.9f);
		}

		@Override
		void step(float dt) {
			bpmT += dt;
			pulse = (pulse + dt * bpm() / 60f) % 1f;
			flash = Math.max(0f, flash - dt * 3f);
			judgeAge += dt;
			bounce = Math.max(0f, bounce - dt * 5f);
			beatClock -= dt;
			float eighth = 60f / bpm() / 2f;
			while (beatClock <= 0f) {
				beatClock += eighth;
				if (rnd.nextFloat() < 0.58f) {
					int lane = rnd.nextFloat() < 0.6f ? lastLane : 1 - lastLane;
					lastLane = lane;
					notes.add(new float[]{TRAVEL, lane});
				}
			}
			for (int i = notes.size() - 1; i >= 0; i--) {
				float[] n = notes.get(i);
				n[0] -= dt;
				if (n[0] < -0.13f) {
					notes.remove(i);
					combo = 0;
					hp -= 9f;
					judge = "MISS";
					judgeAge = 0f;
					flash = 1f;
				}
			}
			if (hp <= 0f) {
				hp = 0f;
				record = Progress.score(getContext(), id, score);
				finish(score);
			}
		}

		private void hit(int lane) {
			bounce = 1f;
			float[] best = null;
			for (float[] n : notes) {
				if ((int) n[1] == lane && Math.abs(n[0]) <= 0.13f && (best == null || Math.abs(n[0]) < Math.abs(best[0]))) best = n;
			}
			if (best == null) return;
			notes.remove(best);
			boolean perfect = Math.abs(best[0]) < 0.06f;
			combo++;
			maxCombo = Math.max(maxCombo, combo);
			if (perfect) {
				perfects++;
				hp = Math.min(100f, hp + 2f);
			}
			score += (perfect ? 300 : 100) + Math.min(combo, 50) * 5;
			judge = perfect ? "PERFECT" : "GOOD";
			judgeAge = 0f;
		}

		@Override
		void key(int dx, int dy) {
			if (over) return;
			if (dy < 0 || dx > 0) hit(1);
			else hit(0);
		}

		@Override
		void tap() {
			if (over) reset();
			else hit(0);
		}

		@Override
		void tapAt(float x, float y) {
			if (over) {
				reset();
			}
		}

		@Override
		public boolean onTouchEvent(android.view.MotionEvent e) {
			if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && !over) {
				if (e.getY() < Fonts.f(34) && e.getX() > getWidth() - Fonts.f(60)) {
					leave();
					return true;
				}
				hit(e.getY() < getHeight() * 0.54f ? 1 : 0);
				return true;
			}
			if (over) return super.onTouchEvent(e);
			return true;
		}

		@Override
		protected void onDraw(Canvas cv) {
			int w = getWidth(), h = getHeight();
			float hitX = w * 0.26f, speed = (w - hitX) / TRAVEL;
			float airY = h * 0.36f, gndY = h * 0.68f, r = Math.min(w, h) * 0.075f;
			backdrop(cv);
			// lanes
			p.setColor(0x22FFFFFF);
			cv.drawRect(0, airY - r * 0.2f, w, airY + r * 0.2f, p);
			cv.drawRect(0, gndY - r * 0.2f, w, gndY + r * 0.2f, p);
			// beat pulse rings on the hit line
			float ring = r * (1f + 0.45f * (1f - pulse));
			p.setStyle(Paint.Style.STROKE);
			p.setStrokeWidth(Fonts.f(3));
			p.setColor(0x88FFFFFF);
			cv.drawCircle(hitX, airY, ring, p);
			cv.drawCircle(hitX, gndY, ring, p);
			p.setColor(CYAN);
			cv.drawCircle(hitX, airY, r, p);
			p.setColor(PINK);
			cv.drawCircle(hitX, gndY, r, p);
			p.setStyle(Paint.Style.FILL);
			// notes
			p.setTextAlign(Paint.Align.CENTER);
			for (float[] n : notes) {
				float x = hitX + n[0] * speed;
				boolean air = (int) n[1] == 1;
				float y = air ? airY : gndY;
				p.setColor(air ? CYAN : PINK);
				p.setTextSize(r * 1.7f);
				cv.drawText(air ? "✦" : "♥", x, y + r * 0.6f, p);
			}
			// the streamer blob
			float bx = w * 0.09f, by = (h * 0.52f) - bounce * r * 0.6f, br = r * 1.1f;
			p.setColor(LAV);
			cv.drawCircle(bx, by, br, p);
			p.setColor(0xFF2B1A55);
			cv.drawCircle(bx - br * 0.35f, by - br * 0.1f, br * 0.13f, p);
			cv.drawCircle(bx + br * 0.35f, by - br * 0.1f, br * 0.13f, p);
			p.setColor(PINK);
			p.setTextSize(br * 0.9f);
			cv.drawText("♥", bx, by - br * 1.05f, p);
			p.setTextAlign(Paint.Align.LEFT);
			// judgement and combo
			if (judgeAge < 0.6f) {
				p.setColor("MISS".equals(judge) ? 0xFFFF5F5F : "PERFECT".equals(judge) ? YEL : CYAN);
				p.setTextSize(Fonts.t(18));
				p.setTextAlign(Paint.Align.CENTER);
				cv.drawText(judge, hitX, h * 0.52f, p);
				p.setTextAlign(Paint.Align.LEFT);
			}
			if (combo >= 3) {
				p.setColor(INK);
				p.setTextSize(Fonts.t(24));
				p.setTextAlign(Paint.Align.CENTER);
				cv.drawText(combo + " combo", w * 0.62f, h * 0.2f, p);
				p.setTextAlign(Paint.Align.LEFT);
			}
			// mental bar (hp)
			p.setColor(0x44FFFFFF);
			cv.drawRoundRect(new RectF(Fonts.f(10), h - Fonts.f(22), w * 0.45f, h - Fonts.f(10)), Fonts.f(6), Fonts.f(6), p);
			p.setColor(hp > 35f ? CYAN : PINK);
			cv.drawRoundRect(new RectF(Fonts.f(10), h - Fonts.f(22), Fonts.f(10) + (w * 0.45f - Fonts.f(10)) * hp / 100f, h - Fonts.f(10)), Fonts.f(6), Fonts.f(6), p);
			p.setColor(INK);
			p.setTextSize(Fonts.t(11));
			cv.drawText("mental", w * 0.46f + Fonts.f(4), h - Fonts.f(11), p);
			// fake chat
			p.setTextSize(Fonts.t(12));
			for (int i = 0; i < 3; i++) {
				int idx = ((int) (bpmT / 2.5f) + i) % CHAT.length;
				float age = (bpmT / 2.5f) % 1f;
				int a = (int) (255 * (i == 2 ? 1 - age : i == 0 ? age : 1) * 0.8f);
				p.setColor((a << 24) | 0x5EEAF2);
				cv.drawText("♥ " + CHAT[idx], w - Fonts.f(120), h - Fonts.f(70) + i * Fonts.f(16), p);
			}
			if (flash > 0f) {
				p.setColor(((int) (flash * 70) << 24) | 0xFF3030);
				cv.drawRect(0, 0, w, h, p);
			}
			scan(cv);
			topBar(cv, "Beat Stream   " + score + "   " + (int) bpm() + " bpm");
			if (over) overlay(cv, record ? "NEW BEST!" : "STREAM ENDED", score + " pts   max combo " + maxCombo + "   best " + Progress.best(getContext(), id));
		}
	}

	// ------------------------------------------------------------ Stream Run (endless 3-lane runner)
	static final class StreamRunView extends GameView {
		private static final float FAR = 1.5f;
		// obstacle: {distance (1.5 far .. 0 at the player), lane, kind 0 block / 1 low hurdle / 2 high bar, heart flag}
		private final List<float[]> obs = new ArrayList<>(), hearts = new ArrayList<>();
		private int lane = 1, hearts_n;
		private float laneX = 1f, jy, vy, slide, dist, speed, nextObs, nextHeart, shake;
		private int score;
		private boolean record;

		StreamRunView(Context c) {
			super(c, "strun", "Stream Run");
		}

		@Override
		void reset() {
			obs.clear();
			hearts.clear();
			lane = 1;
			laneX = 1f;
			jy = 0f;
			vy = 0f;
			slide = 0f;
			dist = 0f;
			speed = 0.75f;
			nextObs = 1.2f;
			nextHeart = 0.6f;
			hearts_n = 0;
			score = 0;
			over = false;
			record = false;
			shake = 0f;
		}

		@Override
		void step(float dt) {
			dist += speed * dt * 14f;
			speed = Math.min(2.0f, 0.75f + dist / 900f);
			laneX += (lane - laneX) * Math.min(1f, dt * 14f);
			vy -= 5.2f * dt;
			jy += vy * dt;
			if (jy <= 0f) {
				jy = 0f;
				vy = 0f;
			}
			slide = Math.max(0f, slide - dt);
			shake = Math.max(0f, shake - dt * 3f);
			nextObs -= dt;
			nextHeart -= dt;
			if (nextObs <= 0f) {
				int kind = rnd.nextInt(3);
				obs.add(new float[]{FAR, rnd.nextInt(3), kind});
				if (rnd.nextFloat() < 0.35f) obs.add(new float[]{FAR, rnd.nextInt(3), rnd.nextInt(3)});
				nextObs = (0.9f + rnd.nextFloat() * 0.8f) / Math.max(1f, speed * 0.9f);
			}
			if (nextHeart <= 0f) {
				hearts.add(new float[]{FAR, rnd.nextInt(3)});
				nextHeart = 0.7f + rnd.nextFloat() * 1.2f;
			}
			for (int i = obs.size() - 1; i >= 0; i--) {
				float[] o = obs.get(i);
				o[0] -= speed * dt;
				if (o[0] < -0.12f) {
					obs.remove(i);
					continue;
				}
				if (o[0] < 0.06f && o[0] > -0.04f && (int) o[1] == lane) {
					int k = (int) o[2];
					boolean safe = k == 1 ? jy > 0.3f : k == 2 && slide > 0f;
					if (!safe) {
						score = (int) dist + hearts_n * 5;
						record = Progress.score(getContext(), id, score);
						shake = 1f;
						finish(score);
						return;
					}
				}
			}
			for (int i = hearts.size() - 1; i >= 0; i--) {
				float[] k = hearts.get(i);
				k[0] -= speed * dt;
				if (k[0] < -0.12f) {
					hearts.remove(i);
				} else if (k[0] < 0.07f && k[0] > -0.04f && (int) k[1] == lane) {
					hearts.remove(i);
					hearts_n++;
				}
			}
		}

		@Override
		void key(int dx, int dy) {
			if (over) return;
			if (dx < 0) lane = Math.max(0, lane - 1);
			else if (dx > 0) lane = Math.min(2, lane + 1);
			else if (dy < 0) {
				if (jy <= 0.01f) {
					vy = 2.7f;
					slide = 0f;
				}
			} else if (dy > 0) {
				slide = 0.7f;
				if (jy > 0f) vy = -4f;
			}
		}

		@Override
		void tap() {
			if (over) reset();
			else key(0, -1);
		}

		@Override
		void tapAt(float x, float y) {
			tap();
		}

		private float sc(float d) {
			return 1f / (1f + 3f * Math.max(d, -0.1f));
		}

		@Override
		protected void onDraw(Canvas cv) {
			int w = getWidth(), h = getHeight();
			float hor = h * 0.3f, gnd = h * 0.86f, cx = w / 2f, laneW = w * 0.3f;
			cv.save();
			if (shake > 0f) cv.translate((rnd.nextFloat() - 0.5f) * shake * Fonts.f(10), 0f);
			backdrop(cv);
			// road
			android.graphics.Path road = new android.graphics.Path();
			float s0 = sc(FAR), yFar = hor + (gnd - hor) * s0;
			road.moveTo(cx - laneW * 1.5f * s0, yFar);
			road.lineTo(cx + laneW * 1.5f * s0, yFar);
			road.lineTo(cx + laneW * 1.5f, gnd);
			road.lineTo(cx - laneW * 1.5f, gnd);
			road.close();
			p.setColor(0xFF2B1A55);
			cv.drawPath(road, p);
			// moving stripes
			p.setColor(0x55FF5FB0);
			for (int i = 0; i < 10; i++) {
				float d = FAR - ((i * 0.15f + (dist * 0.02f)) % FAR);
				float s1 = sc(d), s2 = sc(d - 0.07f);
				float y1 = hor + (gnd - hor) * s1, y2 = hor + (gnd - hor) * s2;
				for (int l = 1; l <= 2; l++) {
					float xa = cx + (l - 1.5f) * laneW * s1, xb = cx + (l - 1.5f) * laneW * s2;
					cv.drawRect(Math.min(xa, xb) - Fonts.f(1), y1, Math.max(xa, xb) + Fonts.f(1), y2, p);
				}
			}
			p.setColor(CYAN);
			cv.drawLine(cx - laneW * 1.5f * s0, yFar, cx - laneW * 1.5f, gnd, p);
			cv.drawLine(cx + laneW * 1.5f * s0, yFar, cx + laneW * 1.5f, gnd, p);
			// far to near
			List<float[]> all = new ArrayList<>();
			for (float[] o : obs) all.add(new float[]{o[0], o[1], o[2], 0f});
			for (float[] k : hearts) all.add(new float[]{k[0], k[1], 0f, 1f});
			java.util.Collections.sort(all, (a, b) -> Float.compare(b[0], a[0]));
			for (float[] o : all) {
				float s = sc(o[0]), y = hor + (gnd - hor) * s, x = cx + (o[1] - 1f) * laneW * s, u = laneW * s;
				if (o[3] > 0f) {
					p.setColor(PINK);
					p.setTextSize(u * 0.7f);
					p.setTextAlign(Paint.Align.CENTER);
					cv.drawText("♥", x, y - u * 0.5f, p);
					p.setTextAlign(Paint.Align.LEFT);
					continue;
				}
				int k = (int) o[2];
				RectF b = k == 0 ? new RectF(x - u * 0.4f, y - u * 0.9f, x + u * 0.4f, y)
						: k == 1 ? new RectF(x - u * 0.45f, y - u * 0.25f, x + u * 0.45f, y)
						: new RectF(x - u * 0.45f, y - u * 1.25f, x + u * 0.45f, y - u * 0.8f);
				p.setColor(k == 2 ? CYAN : PINK);
				cv.drawRoundRect(new RectF(b.left + Fonts.f(2), b.top, b.right + Fonts.f(2), b.bottom), Fonts.f(3), Fonts.f(3), p);
				p.setColor(k == 2 ? 0xFF1B6F78 : 0xFFB02D78);
				cv.drawRoundRect(b, Fonts.f(3), Fonts.f(3), p);
				if (k == 2) {
					p.setColor(0x66FFFFFF);
					cv.drawRect(x - u * 0.04f, y - u * 0.8f, x + u * 0.04f, y, p);
				}
			}
			// the blob
			float s = 1f, py = gnd, px = cx + (laneX - 1f) * laneW, u = laneW;
			float r = u * 0.28f * (slide > 0f ? 0.8f : 1f);
			float cyb = py - jy * u * 0.7f - (slide > 0f ? r * 0.8f : r * 1.1f);
			p.setColor(0x44000000);
			cv.drawOval(new RectF(px - r, py - r * 0.25f, px + r, py + r * 0.25f), p);
			p.setColor(LAV);
			cv.drawOval(new RectF(px - r, cyb - r * (slide > 0f ? 0.6f : 1f), px + r, cyb + r * (slide > 0f ? 0.6f : 1f)), p);
			p.setColor(0xFF2B1A55);
			cv.drawCircle(px - r * 0.35f, cyb - r * 0.1f, r * 0.13f, p);
			cv.drawCircle(px + r * 0.35f, cyb - r * 0.1f, r * 0.13f, p);
			cv.restore();
			scan(cv);
			topBar(cv, "Stream Run   " + (int) dist + " m   ♥ " + hearts_n);
			if (over) overlay(cv, record ? "NEW BEST!" : "TRIPPED!", score + " m   best " + Progress.best(getContext(), id));
		}
	}

	/** Low-poly 3D endless racer: real perspective projection of flat-shaded polygons. */
	static final class RacerView extends GameView {
		private static final float LANE = 3.2f, CAM_BACK = 8f, CAM_H = 3.4f, DRAW = 130f;
		// traffic: {x, z (world), speed, color idx, passed flag}; tips: {x, z}
		private final List<float[]> cars = new ArrayList<>(), tips = new ArrayList<>();
		private static final int[] PAINT = {0xFFFF5FB0, 0xFF5FE6F0, 0xFFFFD84A, 0xFFB69CFF, 0xFF7CE38B};
		private int lane = 1, score, combo;
		private float px = LANE, dist, speed, nextCar, nextTip, nitro, boost, shake, bonus;
		private boolean record;
		private final android.graphics.Path path = new android.graphics.Path();
		private float cxs, hy, foc;

		RacerView(Context c) {
			super(c, "racer", "Neon Racer");
		}

		@Override
		void reset() {
			cars.clear();
			tips.clear();
			lane = 1;
			px = LANE;
			dist = 0f;
			speed = 32f;
			nextCar = 0.5f;
			nextTip = 1f;
			nitro = 0.3f;
			boost = 0f;
			shake = 0f;
			bonus = 0f;
			score = 0;
			combo = 0;
			over = false;
			record = false;
		}

		private float curve() {
			return 2.2f * (float) Math.sin(dist * 0.0035f);
		}

		private float off(float z) {
			return curve() * z * z * 0.0007f;
		}

		@Override
		void step(float dt) {
			boolean boosting = boost > 0f && nitro > 0f;
			if (boosting) {
				nitro = Math.max(0f, nitro - dt * 0.35f);
				boost -= dt;
			}
			float target = Math.min(90f, 32f + dist / 40f) * (boosting ? 1.55f : 1f);
			speed += (target - speed) * Math.min(1f, dt * 2f);
			dist += speed * dt;
			px += (lane * LANE - px) * Math.min(1f, dt * 10f);
			shake = Math.max(0f, shake - dt * 3f);
			bonus = Math.max(0f, bonus - dt);
			nextCar -= dt;
			nextTip -= dt;
			if (nextCar <= 0f) {
				cars.add(new float[]{rnd.nextInt(3) * LANE, dist + DRAW, 14f + rnd.nextFloat() * 10f, rnd.nextInt(PAINT.length), 0f});
				if (rnd.nextFloat() < 0.4f) cars.add(new float[]{rnd.nextInt(3) * LANE, dist + DRAW + 6f, 14f + rnd.nextFloat() * 10f, rnd.nextInt(PAINT.length), 0f});
				nextCar = Math.max(0.35f, (1.1f - speed / 120f) * (0.6f + rnd.nextFloat() * 0.8f));
			}
			if (nextTip <= 0f) {
				tips.add(new float[]{rnd.nextInt(3) * LANE, dist + DRAW});
				nextTip = 1f + rnd.nextFloat() * 1.5f;
			}
			for (int i = cars.size() - 1; i >= 0; i--) {
				float[] c = cars.get(i);
				c[1] += c[2] * dt;
				float dz = c[1] - dist;
				if (dz < -CAM_BACK) {
					cars.remove(i);
					continue;
				}
				float dx = Math.abs(c[0] - px);
				if (Math.abs(dz) < 4.2f && dx < 2.0f) {
					shake = 1f;
					score = (int) (dist / 6f) + combo;
					record = Progress.score(getContext(), id, score);
					finish(score);
					return;
				}
				if (c[4] == 0f && dz < 0f) {
					c[4] = 1f;
					if (dx < LANE * 1.1f) {
						combo += 5;
						bonus = 0.8f;
						nitro = Math.min(1f, nitro + 0.08f);
					}
				}
			}
			for (int i = tips.size() - 1; i >= 0; i--) {
				float[] k = tips.get(i);
				float dz = k[1] - dist;
				if (dz < -CAM_BACK) tips.remove(i);
				else if (Math.abs(dz) < 3.5f && Math.abs(k[0] - px) < 2f) {
					tips.remove(i);
					nitro = Math.min(1f, nitro + 0.25f);
					combo += 3;
				}
			}
		}

		@Override
		void key(int dx, int dy) {
			if (over) return;
			if (dx < 0) lane = Math.max(0, lane - 1);
			else if (dx > 0) lane = Math.min(2, lane + 1);
			else if (dy < 0 && nitro > 0.05f) boost = 1.2f;
		}

		@Override
		void tap() {
			if (over) reset();
			else if (nitro > 0.05f) boost = 1.2f;
		}

		/** Projects world (x, y, depth z from the camera) to the screen; false when behind the camera. */
		private boolean proj(float x, float y, float z, float[] o) {
			if (z < 0.8f) return false;
			float cam = px * 0.85f;
			o[0] = cxs + foc * (x + off(z) - cam) / z;
			o[1] = hy + foc * (CAM_H - y) / z;
			return true;
		}

		private void quad(Canvas cv, float[][] v, int col) {
			path.rewind();
			path.moveTo(v[0][0], v[0][1]);
			for (int i = 1; i < v.length; i++) path.lineTo(v[i][0], v[i][1]);
			path.close();
			p.setColor(col);
			cv.drawPath(path, p);
		}

		private static int shade(int c, float k) {
			int r = (int) (((c >> 16) & 255) * k), g = (int) (((c >> 8) & 255) * k), b = (int) ((c & 255) * k);
			return 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
		}

		/** A flat-shaded box seen from the camera: top, rear and the side that faces it. */
		private void box(Canvas cv, float x, float z, float w, float h, float l, float y0, int col) {
			float[][] c = new float[8][2];
			float[] o = new float[2];
			float[] xs = {x - w / 2, x + w / 2}, ys = {y0, y0 + h}, zs = {z - l / 2, z + l / 2};
			for (int i = 0; i < 8; i++) {
				if (!proj(xs[i & 1], ys[(i >> 1) & 1], zs[(i >> 2) & 1], o)) return;
				c[i][0] = o[0];
				c[i][1] = o[1];
			}
			// index: bit0 x, bit1 y, bit2 z (0 near, 1 far)
			quad(cv, new float[][]{c[0], c[1], c[3], c[2]}, shade(col, 0.78f)); // rear
			boolean left = (x + off(z) - px * 0.85f) > 0;
			if (left) quad(cv, new float[][]{c[0], c[2], c[6], c[4]}, shade(col, 0.55f));
			else quad(cv, new float[][]{c[1], c[3], c[7], c[5]}, shade(col, 0.55f));
			quad(cv, new float[][]{c[2], c[3], c[7], c[6]}, shade(col, 1.0f)); // top
		}

		private void car(Canvas cv, float x, float z, int col, boolean hero) {
			box(cv, x, z, 2.0f, 0.7f, 4.0f, 0.35f, col);
			box(cv, x, z - 0.2f, 1.6f, 0.6f, 2.0f, 1.05f, shade(col, 0.9f));
			// glass band and lights on the rear face
			float[] a = new float[2], b = new float[2];
			if (proj(x - 0.7f, 1.4f, z - 1.22f, a) && proj(x + 0.7f, 1.05f, z - 1.22f, b)) {
				p.setColor(0xFF1B1030);
				cv.drawRect(a[0], a[1], b[0], b[1], p);
			}
			if (proj(x - 0.95f, 0.85f, z - 2.01f, a) && proj(x - 0.5f, 0.6f, z - 2.01f, b)) {
				p.setColor(hero ? 0xFFFFD84A : 0xFFFF3B5C);
				cv.drawRect(a[0], a[1], b[0], b[1], p);
				if (proj(x + 0.5f, 0.85f, z - 2.01f, a) && proj(x + 0.95f, 0.6f, z - 2.01f, b)) cv.drawRect(a[0], a[1], b[0], b[1], p);
			}
		}

		private void tree(Canvas cv, float x, float z, int col) {
			float[] a = new float[2], b = new float[2], c = new float[2], d = new float[2];
			if (!proj(x - 1.6f, 0f, z, a) || !proj(x + 1.6f, 0f, z, b) || !proj(x, 5.5f, z, c) || !proj(x, 0f, z - 1.4f, d)) return;
			quad(cv, new float[][]{a, d, c}, shade(col, 0.6f));
			quad(cv, new float[][]{d, b, c}, shade(col, 1f));
		}

		@Override
		protected void onDraw(Canvas cv) {
			int w = getWidth(), h = getHeight();
			cxs = w / 2f;
			hy = h * 0.36f;
			foc = w * 0.95f;
			cv.save();
			if (shake > 0f) cv.translate((rnd.nextFloat() - 0.5f) * shake * Fonts.f(10), 0f);
			backdrop(cv);
			// low-poly mountains on the horizon
			p.setColor(0xFF3A2470);
			path.rewind();
			path.moveTo(0, hy);
			for (int i = 0; i <= 8; i++) path.lineTo(i * w / 8f, hy - ((i * 37) % 5 + 1) * h * 0.02f * (i % 2 == 0 ? 1.5f : 0.6f));
			path.lineTo(w, hy);
			path.close();
			cv.drawPath(path, p);
			p.setColor(0xFF1B0F38);
			cv.drawRect(0, hy, w, h, p);
			float[] o = new float[2];
			float half = LANE * 1.5f + 0.7f;
			float step = 5f, base = (float) Math.floor(dist / step) * step - dist;
			// road strips far to near
			for (float z = DRAW + CAM_BACK; z > 1.5f; z -= step) {
				float z0 = z + base, z1 = z0 - step;
				if (z1 < 1f) continue;
				int idx = (int) Math.floor((dist + z0 - CAM_BACK) / step);
				float[] p1 = new float[2], p2 = new float[2], p3 = new float[2], p4 = new float[2];
				if (!proj(-half, 0f, z0, p1) || !proj(half, 0f, z0, p2) || !proj(half, 0f, z1, p3) || !proj(-half, 0f, z1, p4)) continue;
				quad(cv, new float[][]{p1, p2, p3, p4}, (idx & 1) == 0 ? 0xFF3A2A66 : 0xFF33245C);
				// kerbs
				float[] k1 = new float[2], k2 = new float[2], k3 = new float[2], k4 = new float[2];
				int kc = (idx & 1) == 0 ? 0xFFFF5FB0 : 0xFFEDE6FF;
				if (proj(-half - 0.8f, 0f, z0, k1) && proj(-half, 0f, z0, k2) && proj(-half, 0f, z1, k3) && proj(-half - 0.8f, 0f, z1, k4))
					quad(cv, new float[][]{k1, k2, k3, k4}, kc);
				if (proj(half, 0f, z0, k1) && proj(half + 0.8f, 0f, z0, k2) && proj(half + 0.8f, 0f, z1, k3) && proj(half, 0f, z1, k4))
					quad(cv, new float[][]{k1, k2, k3, k4}, kc);
				// lane dashes
				if ((idx & 1) == 0) {
					for (int l = 1; l <= 2; l++) {
						float lx = -LANE * 0.5f + (l - 1) * LANE + LANE * 0.5f;
						float ln = (l - 1.5f) * LANE + LANE;
						float xx = ln - LANE * 0.5f;
						if (proj(xx - 0.08f, 0f, z0, k1) && proj(xx + 0.08f, 0f, z0, k2) && proj(xx + 0.08f, 0f, z1, k3) && proj(xx - 0.08f, 0f, z1, k4))
							quad(cv, new float[][]{k1, k2, k3, k4}, 0xAAEDE6FF);
					}
				}
			}
			// scenery and traffic, far to near
			List<float[]> all = new ArrayList<>();
			float first = (float) Math.floor((dist + 1f) / 14f) * 14f;
			for (float zz = first + 14f * 9f; zz > dist - CAM_BACK; zz -= 14f) {
				int k = (int) (zz / 14f);
				all.add(new float[]{zz - dist + CAM_BACK, (k & 1) == 0 ? -half - 4f - (k % 3) : half + 4f + (k % 3), 0f, k % 4});
			}
			for (float[] c : cars) all.add(new float[]{c[1] - dist + CAM_BACK, c[0], 1f, c[3]});
			for (float[] k : tips) all.add(new float[]{k[1] - dist + CAM_BACK, k[0], 2f, 0f});
			java.util.Collections.sort(all, (a, b) -> Float.compare(b[0], a[0]));
			boolean heroDone = false;
			for (float[] e : all) {
				if (!heroDone && e[0] < CAM_BACK) {
					heroDone = true;
					car(cv, px, CAM_BACK, LAV, true);
				}
				if (e[0] > DRAW + CAM_BACK) continue;
				if (e[2] == 0f) tree(cv, e[1], e[0], e[3] < 2 ? 0xFF4C3A9E : 0xFF2E8F8A);
				else if (e[2] == 1f) car(cv, e[1], e[0], PAINT[(int) e[3]], false);
				else if (proj(e[1], 1.4f, e[0], o)) {
					float r = foc * 0.7f / e[0];
					p.setColor(PINK);
					p.setTextSize(r * 2f);
					p.setTextAlign(Paint.Align.CENTER);
					cv.drawText("♥", o[0], o[1] + r * 0.6f, p);
					p.setTextAlign(Paint.Align.LEFT);
				}
			}
			if (!heroDone) car(cv, px, CAM_BACK, LAV, true);
			// speed streaks while boosting
			if (boost > 0f && nitro > 0f) {
				p.setColor(0x33FFFFFF);
				for (int i = 0; i < 14; i++) {
					float sx = (i * 73 % 100) / 100f * w, sy = hy + ((i * 41 + (int) (t * 900)) % 100) / 100f * (h - hy);
					cv.drawRect(sx, sy, sx + Fonts.f(2), sy + Fonts.f(26), p);
				}
			}
			cv.restore();
			scan(cv);
			// nitro meter
			float mw = w * 0.4f, mx = (w - mw) / 2f, my = h - Fonts.f(22);
			p.setColor(0x88000000);
			cv.drawRect(mx - 2, my - 2, mx + mw + 2, my + Fonts.f(10) + 2, p);
			p.setColor(boost > 0f ? YEL : CYAN);
			cv.drawRect(mx, my, mx + mw * nitro, my + Fonts.f(10), p);
			p.setTextSize(Fonts.t(11));
			p.setColor(INK);
			p.setTextAlign(Paint.Align.CENTER);
			cv.drawText("tap = nitro", w / 2f, my - Fonts.f(4), p);
			if (bonus > 0f) {
				p.setColor(YEL);
				p.setTextSize(Fonts.t(18));
				cv.drawText("CLOSE CALL +5", w / 2f, h * 0.22f, p);
			}
			p.setTextAlign(Paint.Align.LEFT);
			topBar(cv, "Neon Racer   " + (int) (dist / 6f) + " m   " + (int) speed * 3 + " km/h");
			if (over) overlay(cv, record ? "NEW BEST!" : "CRASHED!", score + " pts   best " + Progress.best(getContext(), id));
		}
	}
}
