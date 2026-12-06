package ru.playsoftware.j2meloader.home;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * The upper part of a phone body: steel-grey plastic tinted with the active theme (the same tint as the keypad
 * picture, so bezel and keys look like one phone), a silver rim, speaker grille, camera and a glass-framed screen.
 */
final class BezelArt {
	private BezelArt() {
	}

	private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
	private static final Path PATH = new Path();
	private static final RectF R = new RectF();

	private static float dp(View v, float x) {
		return x * v.getResources().getDisplayMetrics().density;
	}

	/** Portrait bezel. The screen window is (sl, st, sr, sb). */
	static void portrait(View v, Canvas c, float w, float h, float sl, float st, float sr, float sb, String brand,
						 int brandInk, android.graphics.Typeface brandFont) {
		float x0 = w * 0.0156f, x1 = w * 0.984f, rad = w * 0.09f, top = dp(v, 2);
		PATH.reset();
		PATH.addRoundRect(x0, top, x1, h + rad, rad, rad, Path.Direction.CW);
		c.save();
		c.clipPath(PATH);
		// opaque plastic, tinted like the keypad picture
		P.setStyle(Paint.Style.FILL);
		P.setShader(null);
		P.setColorFilter(Chassis.themeFilter());
		P.setColor(0xFF3A3E44);
		c.drawRect(0, 0, w, h + rad, P);
		P.setShader(new LinearGradient(0, 0, 0, h, 0xFF454A51, 0xFF272A2F, Shader.TileMode.CLAMP));
		c.drawRect(0, 0, w, h + rad, P);
		P.setShader(null);
		P.setColorFilter(null);
		// a hint of the theme picture, so the theme is really "on" the phone (kept low so it stays solid)
		c.save();
		c.clipRect(0, 0, w, h);
		P.setAlpha(255);
		BodyFill.paintTexture(v, c, 0.28f);
		c.restore();
		// light from above, shade at the chin, side shading for volume
		P.setShader(new LinearGradient(0, top, 0, h, new int[]{0x33FFFFFF, 0x0AFFFFFF, 0x00000000, 0x33000000},
				new float[]{0f, 0.25f, 0.55f, 1f}, Shader.TileMode.CLAMP));
		c.drawRect(0, 0, w, h + rad, P);
		P.setShader(new LinearGradient(x0, 0, x0 + w * 0.07f, 0, 0x44000000, 0x00000000, Shader.TileMode.CLAMP));
		c.drawRect(x0, 0, x0 + w * 0.07f, h + rad, P);
		P.setShader(new LinearGradient(x1 - w * 0.07f, 0, x1, 0, 0x00000000, 0x44000000, Shader.TileMode.CLAMP));
		c.drawRect(x1 - w * 0.07f, 0, x1, h + rad, P);
		P.setShader(null);
		// glossy streak across the faceplate
		float gh = st - dp(v, 3);
		c.save();
		c.clipRect(x0, top, x1, gh);
		PATH.reset();
		PATH.moveTo(w * 0.10f, gh);
		PATH.lineTo(w * 0.36f, top);
		PATH.lineTo(w * 0.50f, top);
		PATH.lineTo(w * 0.24f, gh);
		PATH.close();
		P.setColor(0x1CFFFFFF);
		c.drawPath(PATH, P);
		c.restore();
		c.restore();
		// silver rim (outer light edge + inner dark line)
		PATH.reset();
		PATH.addRoundRect(x0, top, x1, h + rad, rad, rad, Path.Direction.CW);
		P.setStyle(Paint.Style.STROKE);
		P.setStrokeWidth(dp(v, 2.4f));
		P.setShader(new LinearGradient(0, top, 0, h, new int[]{0xFFD6DAE0, 0xFF8C929A, 0xFFB8BDC4},
				new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
		c.drawPath(PATH, P);
		P.setShader(null);
		P.setStrokeWidth(dp(v, 1f));
		P.setColor(0x88000000);
		R.set(x0 + dp(v, 2.4f), top + dp(v, 2.4f), x1 - dp(v, 2.4f), h + rad);
		c.drawRoundRect(R, rad - dp(v, 2.4f), rad - dp(v, 2.4f), P);
		P.setStyle(Paint.Style.FILL);
		// earpiece grille
		float cx = w / 2f, ey = dp(v, 15);
		R.set(cx - dp(v, 36), ey - dp(v, 3.5f), cx + dp(v, 36), ey + dp(v, 3.5f));
		P.setColor(0xFF0F1114);
		c.drawRoundRect(R, dp(v, 4), dp(v, 4), P);
		P.setColor(0x33FFFFFF);
		for (int i = 0; i < 11; i++) c.drawCircle(cx - dp(v, 30) + i * dp(v, 6), ey, dp(v, 0.9f), P);
		R.inset(-dp(v, 0.8f), -dp(v, 0.8f));
		P.setStyle(Paint.Style.STROKE);
		P.setStrokeWidth(dp(v, 0.8f));
		P.setColor(0x55FFFFFF);
		c.drawRoundRect(R, dp(v, 5), dp(v, 5), P);
		P.setStyle(Paint.Style.FILL);
		// front camera and sensor
		float camX = cx + dp(v, 54), camY = ey;
		P.setColor(0xFF0A0B0D);
		c.drawCircle(camX, camY, dp(v, 5), P);
		P.setShader(new RadialGradient(camX - dp(v, 1), camY - dp(v, 1), dp(v, 4), 0xFF3C4F80, 0xFF0B0D14, Shader.TileMode.CLAMP));
		c.drawCircle(camX, camY, dp(v, 3.2f), P);
		P.setShader(null);
		P.setColor(0xAAFFFFFF);
		c.drawCircle(camX - dp(v, 1.1f), camY - dp(v, 1.1f), dp(v, 0.8f), P);
		P.setColor(0xFF15171A);
		c.drawCircle(cx - dp(v, 54), ey, dp(v, 2f), P);
		if (brand != null && !brand.isEmpty() && st > dp(v, 38)) {
			P.setColor(brandInk);
			P.setTextAlign(Paint.Align.CENTER);
			P.setTypeface(brandFont);
			P.setTextSize(dp(v, 17));
			c.drawText(brand, cx, dp(v, 35), P);
			P.setTypeface(null);
			P.setTextAlign(Paint.Align.LEFT);
		}
		screenWindow(v, c, sl, st, sr, sb, dp(v, 6));
	}

	/** Landscape bezel: the same tinted plastic as portrait, a slim frame around the glass so the keys sit right next to it. */
	static void landscape(View v, Canvas c, float w, float h, float sl, float st, float sr, float sb) {
		P.setStyle(Paint.Style.FILL);
		P.setShader(null);
		P.setColorFilter(Chassis.themeFilter());
		P.setShader(new LinearGradient(0, 0, 0, h, 0xFF454A51, 0xFF272A2F, Shader.TileMode.CLAMP));
		c.drawRect(0, 0, w, h, P);
		P.setShader(null);
		P.setColorFilter(null);
		c.save();
		c.clipRect(0, 0, w, h);
		BodyFill.paintTexture(v, c, 0.28f);
		c.restore();
		P.setShader(new LinearGradient(0, 0, 0, h, new int[]{0x33FFFFFF, 0x00000000, 0x33000000},
				new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
		c.drawRect(0, 0, w, h, P);
		P.setShader(null);
		// earpiece grille on the left rim, like a phone turned on its side
		float ey = h / 2f, ex = dp(v, 3.5f);
		if (sl > dp(v, 6)) {
			R.set(ex - dp(v, 1.5f), ey - dp(v, 24), ex + dp(v, 1.5f), ey + dp(v, 24));
			P.setColor(0xFF0F1114);
			c.drawRoundRect(R, dp(v, 2), dp(v, 2), P);
		}
		screenWindow(v, c, sl, st, sr, sb, dp(v, 5));
	}

	/** Black glass window with a thin rim and an inner shadow. */
	static void screenWindow(View v, Canvas c, float l, float t, float r, float b, float rad) {
		R.set(l - dp(v, 3), t - dp(v, 3), r + dp(v, 3), b + dp(v, 3));
		P.setStyle(Paint.Style.FILL);
		P.setShader(null);
		P.setColor(0xFF000000);
		c.drawRoundRect(R, rad, rad, P);
		P.setStyle(Paint.Style.STROKE);
		P.setStrokeWidth(dp(v, 1.2f));
		P.setShader(new LinearGradient(0, R.top, 0, R.bottom, 0xFFB6BBC2, 0xFF6E747C, Shader.TileMode.CLAMP));
		c.drawRoundRect(R, rad, rad, P);
		P.setShader(null);
		R.inset(dp(v, 1.2f), dp(v, 1.2f));
		P.setStrokeWidth(dp(v, 2f));
		P.setColor(0x66000000);
		c.drawRoundRect(R, rad, rad, P);
		P.setStyle(Paint.Style.FILL);
	}
}
