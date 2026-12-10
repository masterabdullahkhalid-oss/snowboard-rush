/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.IntMap;

/**
 * The game's own typeface: rounded, italic racing capitals drawn as strokes. Each glyph is a set of
 * polylines (x, y, x, y, ...) in units of the cap height, baseline at y = 0. Lower case uses the capitals.
 * Used by the live displays ({@link StrokePen}) and baked into bitmap fonts ({@link GameFont}).
 */
final class Lettering {

	/** How far a glyph leans to the right per unit of height, and how much it is narrowed. */
	static final float SLANT = 0.19f, SQUEEZE = 0.92f;

	static final class Glyph {
		final float width;
		final float[][] strokes;

		private Glyph(float width, float[][] strokes) {
			this.width = width;
			this.strokes = strokes;
		}
	}

	private static final IntMap<Glyph> GLYPHS = new IntMap<Glyph>();
	private static final Glyph BLANK = new Glyph(0.28f, new float[0][]);

	static Glyph of(char ch) {
		final Glyph g = GLYPHS.get(Character.toUpperCase(ch));
		return g == null ? BLANK : g;
	}

	/** Every character the typeface has a drawing for, plus the space. */
	static String characters() {
		final StringBuilder b = new StringBuilder(" ");
		for (IntMap.Entry<Glyph> e : GLYPHS.entries())
			b.append((char) e.key);
		return b.toString();
	}

	private static void put(char ch, float width, float[]... strokes) {
		GLYPHS.put(ch, new Glyph(width, strokes));
	}

	private static float[] p(float... points) {
		return points;
	}

	private static float[] dot(float x, float y) {
		return new float[] { x, y, x + 0.012f, y };
	}

	static {
		// digits share one width, so a changing number does not wobble
		final float d = 0.60f;
		put('0', d, join(curve(0.30f, 0.70f, 0.30f, 0.30f, 0f, 180f), curve(0.30f, 0.30f, 0.30f, 0.30f, 180f, 360f),
				p(0.60f, 0.70f)));
		put('1', d, p(0.10f, 0.78f, 0.36f, 1f, 0.36f, 0f));
		put('2', d, join(curve(0.30f, 0.71f, 0.29f, 0.29f, 165f, -38f), p(0.01f, 0f, 0.59f, 0f)));
		put('3', d, curve(0.29f, 0.745f, 0.265f, 0.255f, 150f, -90f), curve(0.29f, 0.245f, 0.30f, 0.245f, 90f, -150f));
		put('4', d, p(0.45f, 0f, 0.45f, 1f, 0f, 0.29f, 0.60f, 0.29f));
		put('5', d, join(p(0.54f, 1f, 0.09f, 1f, 0.05f, 0.54f), curve(0.28f, 0.32f, 0.31f, 0.32f, 134f, -140f)));
		final float[] sixBowl = curve(0.30f, 0.31f, 0.30f, 0.31f, 0f, 360f);
		final float[] sixTail = bezier(0.47f, 1f, 0.04f, 0.74f, 0f, 0.31f);
		put('6', d, sixBowl, sixTail);
		put('7', d, p(0.02f, 1f, 0.59f, 1f, 0.19f, 0f));
		put('8', d, curve(0.30f, 0.76f, 0.245f, 0.24f, 0f, 360f), curve(0.30f, 0.265f, 0.29f, 0.265f, 0f, 360f));
		put('9', d, turned(sixBowl, d), turned(sixTail, d)); // a nine is a six upside down

		put('A', 0.62f, join(p(0f, 0f), curve(0.31f, 0.66f, 0.31f, 0.34f, 180f, 0f), p(0.62f, 0f)),
				p(0f, 0.34f, 0.62f, 0.34f));
		put('B', 0.60f, join(p(0f, 0f, 0f, 1f), curve(0.31f, 0.765f, 0.24f, 0.235f, 90f, -90f), p(0f, 0.53f)),
				join(p(0f, 0.53f), curve(0.32f, 0.265f, 0.28f, 0.265f, 90f, -90f), p(0f, 0f)));
		put('C', 0.58f, curve(0.31f, 0.5f, 0.31f, 0.5f, 42f, 318f));
		put('D', 0.60f, join(p(0f, 0f, 0f, 1f), curve(0.24f, 0.5f, 0.36f, 0.5f, 90f, -90f), p(0f, 0f)));
		put('E', 0.54f, p(0.54f, 1f, 0f, 1f, 0f, 0f, 0.54f, 0f), p(0f, 0.52f, 0.44f, 0.52f));
		put('F', 0.54f, p(0.54f, 1f, 0f, 1f, 0f, 0f), p(0f, 0.52f, 0.44f, 0.52f));
		put('G', 0.62f, join(curve(0.31f, 0.5f, 0.31f, 0.5f, 42f, 360f), p(0.36f, 0.5f)));
		put('H', 0.60f, p(0f, 0f, 0f, 1f), p(0.60f, 0f, 0.60f, 1f), p(0f, 0.50f, 0.60f, 0.50f));
		put('I', 0.06f, p(0.03f, 0f, 0.03f, 1f));
		put('J', 0.50f, join(p(0.50f, 1f), curve(0.26f, 0.27f, 0.24f, 0.27f, 0f, -170f)));
		put('K', 0.60f, p(0f, 0f, 0f, 1f), p(0.58f, 1f, 0f, 0.42f), p(0.20f, 0.62f, 0.60f, 0f));
		put('L', 0.50f, p(0f, 1f, 0f, 0f, 0.50f, 0f));
		put('M', 0.80f, p(0f, 0f, 0f, 1f, 0.40f, 0.40f, 0.80f, 1f, 0.80f, 0f));
		put('N', 0.60f, p(0f, 0f, 0f, 1f, 0.60f, 0f, 0.60f, 1f));
		final float[] oval = join(curve(0.31f, 0.68f, 0.31f, 0.32f, 0f, 180f),
				curve(0.31f, 0.32f, 0.31f, 0.32f, 180f, 360f), p(0.62f, 0.68f));
		put('O', 0.62f, oval);
		put('P', 0.58f, join(p(0f, 0f, 0f, 1f), curve(0.30f, 0.73f, 0.28f, 0.27f, 90f, -90f), p(0f, 0.46f)));
		put('Q', 0.64f, oval, p(0.38f, 0.26f, 0.66f, -0.03f));
		put('R', 0.60f, join(p(0f, 0f, 0f, 1f), curve(0.30f, 0.73f, 0.28f, 0.27f, 90f, -90f), p(0f, 0.46f)),
				p(0.30f, 0.46f, 0.60f, 0f));
		put('S', 0.58f, join(curve(0.30f, 0.745f, 0.28f, 0.255f, 38f, 270f),
				curve(0.29f, 0.245f, 0.29f, 0.245f, 90f, -142f)));
		put('T', 0.60f, p(0f, 1f, 0.60f, 1f), p(0.30f, 1f, 0.30f, 0f));
		put('U', 0.60f, join(p(0f, 1f), curve(0.30f, 0.30f, 0.30f, 0.30f, 180f, 360f), p(0.60f, 1f)));
		put('V', 0.62f, p(0f, 1f, 0.31f, 0f, 0.62f, 1f));
		put('W', 0.88f, p(0f, 1f, 0.20f, 0f, 0.44f, 0.70f, 0.68f, 0f, 0.88f, 1f));
		put('X', 0.58f, p(0f, 0f, 0.58f, 1f), p(0f, 1f, 0.58f, 0f));
		put('Y', 0.62f, p(0f, 1f, 0.31f, 0.50f, 0.62f, 1f), p(0.31f, 0.50f, 0.31f, 0f));
		put('Z', 0.58f, p(0.02f, 1f, 0.56f, 1f, 0f, 0f, 0.58f, 0f));

		put('.', 0.06f, dot(0.02f, 0.01f));
		put(',', 0.08f, p(0.06f, 0.04f, 0.01f, -0.14f));
		put(':', 0.06f, dot(0.02f, 0.66f), dot(0.02f, 0.10f));
		put(';', 0.08f, dot(0.04f, 0.66f), p(0.06f, 0.12f, 0.01f, -0.08f));
		put('!', 0.06f, p(0.03f, 1f, 0.03f, 0.32f), dot(0.02f, 0.01f));
		put('?', 0.52f, join(curve(0.26f, 0.745f, 0.26f, 0.255f, 160f, -90f), p(0.26f, 0.30f)), dot(0.25f, 0.01f));
		put('\'', 0.08f, p(0.07f, 1f, 0.04f, 0.76f));
		put('’', 0.08f, p(0.07f, 1f, 0.04f, 0.76f));
		put('"', 0.24f, p(0.07f, 1f, 0.04f, 0.76f), p(0.23f, 1f, 0.20f, 0.76f));
		put('-', 0.34f, p(0.02f, 0.46f, 0.32f, 0.46f));
		put('–', 0.46f, p(0.02f, 0.46f, 0.44f, 0.46f));
		put('—', 0.66f, p(0.02f, 0.46f, 0.64f, 0.46f));
		put('+', 0.46f, p(0f, 0.46f, 0.46f, 0.46f), p(0.23f, 0.23f, 0.23f, 0.69f));
		put('=', 0.46f, p(0f, 0.60f, 0.46f, 0.60f), p(0f, 0.32f, 0.46f, 0.32f));
		put('_', 0.50f, p(0f, -0.08f, 0.50f, -0.08f));
		put('/', 0.42f, p(0f, -0.05f, 0.42f, 1.05f));
		put('\\', 0.42f, p(0f, 1.05f, 0.42f, -0.05f));
		put('|', 0.06f, p(0.03f, -0.10f, 0.03f, 1.10f));
		put('(', 0.22f, curve(0.24f, 0.5f, 0.22f, 0.60f, 118f, 242f));
		put(')', 0.22f, curve(-0.02f, 0.5f, 0.22f, 0.60f, 62f, -62f));
		put('[', 0.22f, p(0.20f, 1.08f, 0.02f, 1.08f, 0.02f, -0.08f, 0.20f, -0.08f));
		put(']', 0.22f, p(0.02f, 1.08f, 0.20f, 1.08f, 0.20f, -0.08f, 0.02f, -0.08f));
		put('<', 0.40f, p(0.40f, 0.78f, 0f, 0.46f, 0.40f, 0.14f));
		put('>', 0.40f, p(0f, 0.78f, 0.40f, 0.46f, 0f, 0.14f));
		put('%', 0.64f, curve(0.13f, 0.78f, 0.13f, 0.20f, 0f, 360f), curve(0.51f, 0.22f, 0.13f, 0.20f, 0f, 360f),
				p(0.08f, 0f, 0.56f, 1f));
		put('*', 0.40f, p(0.20f, 0.30f, 0.20f, 0.74f), p(0.02f, 0.41f, 0.38f, 0.63f), p(0.02f, 0.63f, 0.38f, 0.41f));
		put('#', 0.58f, p(0.12f, 0f, 0.22f, 1f), p(0.38f, 0f, 0.48f, 1f), p(0f, 0.68f, 0.58f, 0.68f),
				p(0f, 0.32f, 0.56f, 0.32f));
		put('&', 0.62f, p(0.62f, 0f, 0.12f, 0.70f, 0.12f, 0.90f, 0.24f, 1f, 0.38f, 0.90f, 0.38f, 0.74f, 0f, 0.34f,
				0f, 0.12f, 0.16f, 0f, 0.36f, 0f, 0.62f, 0.40f));
		put('·', 0.08f, dot(0.03f, 0.46f));
		put('•', 0.08f, dot(0.03f, 0.46f));
		put('…', 0.52f, dot(0.02f, 0.01f), dot(0.24f, 0.01f), dot(0.46f, 0.01f));
		put('×', 0.40f, p(0.02f, 0.22f, 0.38f, 0.68f), p(0.02f, 0.68f, 0.38f, 0.22f));
	}

	private static float[] curve(float cx, float cy, float rx, float ry, float from, float to) {
		final int n = Math.max(4, (int) (Math.abs(to - from) / 9f));
		final float[] p = new float[(n + 1) * 2];
		for (int i = 0; i <= n; i++) {
			final float a = from + (to - from) * i / n;
			p[i * 2] = cx + rx * square(MathUtils.cosDeg(a));
			p[i * 2 + 1] = cy + ry * square(MathUtils.sinDeg(a));
		}
		return p;
	}

	/** Pulls a circle towards a rounded square: the "squircle" look of the typeface. */
	private static float square(float v) {
		return Math.signum(v) * (float) Math.pow(Math.abs(v), 0.62);
	}

	private static float[] bezier(float x0, float y0, float x1, float y1, float x2, float y2) {
		final int n = 12;
		final float[] p = new float[(n + 1) * 2];
		for (int i = 0; i <= n; i++) {
			final float t = i / (float) n, u = 1f - t;
			p[i * 2] = u * u * x0 + 2f * u * t * x1 + t * t * x2;
			p[i * 2 + 1] = u * u * y0 + 2f * u * t * y1 + t * t * y2;
		}
		return p;
	}

	private static float[] turned(float[] stroke, float width) {
		final float[] out = new float[stroke.length];
		for (int i = 0; i < stroke.length; i += 2) {
			out[i] = width - stroke[i];
			out[i + 1] = 1f - stroke[i + 1];
		}
		return out;
	}

	private static float[] join(float[]... parts) {
		int len = 0;
		for (float[] part : parts)
			len += part.length;
		final float[] out = new float[len];
		int at = 0;
		for (float[] part : parts) {
			System.arraycopy(part, 0, out, at, part.length);
			at += part.length;
		}
		return out;
	}

	private Lettering() {
	}
}
