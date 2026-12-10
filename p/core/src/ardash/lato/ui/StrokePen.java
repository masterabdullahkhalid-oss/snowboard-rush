/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

/**
 * Smooth round-capped strokes, dots, soft light and live text in the game's {@code Lettering}, all drawn from two
 * generated textures. It is sharp at any resolution and needs no font or image file. Shared by the whole process,
 * because the game screen is rebuilt on every restart.
 */
public final class StrokePen {

	private static StrokePen instance;

	private final Texture dot;   // anti-aliased white disc: strokes, caps and dots
	private final Texture glow;  // soft radial falloff: shade and light
	private final float[] quad = new float[20];

	public static StrokePen get() {
		if (instance == null)
			instance = new StrokePen();
		return instance;
	}

	/** Free the textures; call once when the application closes. */
	public static void disposeShared() {
		if (instance != null) {
			instance.dot.dispose();
			instance.glow.dispose();
			instance = null;
		}
	}

	private StrokePen() {
		dot = createDot(128);
		glow = createGlow(128);
	}

	// --- shapes ----------------------------------------------------------------------

	public void dot(Batch batch, float x, float y, float diameter, Color c) {
		batch.setColor(c);
		batch.draw(dot, x - diameter * 0.5f, y - diameter * 0.5f, diameter, diameter);
	}

	/** Soft ellipse of light or shade centred on x/y. */
	public void glow(Batch batch, float x, float y, float width, float height, Color c) {
		batch.setColor(c);
		batch.draw(glow, x - width * 0.5f, y - height * 0.5f, width, height);
	}

	/** A straight round-capped stroke. */
	public void line(Batch batch, float x1, float y1, float x2, float y2, float width, Color c) {
		final float col = c.toFloatBits();
		line(batch, x1, y1, x2, y2, width, col, col);
	}

	private void line(Batch batch, float x1, float y1, float x2, float y2, float width, float from, float to) {
		float dx = x2 - x1, dy = y2 - y1;
		final float len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < 0.001f)
			return;
		dx *= width * 0.5f / len;
		dy *= width * 0.5f / len;
		piece(batch, x1, y1, x2, y2, -dy, dx, -dy, dx, 0.5f, 0.5f, from, to);          // body
		piece(batch, x1 - dx, y1 - dy, x1, y1, -dy, dx, -dy, dx, 0f, 0.5f, from, from); // start cap
		piece(batch, x2, y2, x2 + dx, y2 + dy, -dy, dx, -dy, dx, 0.5f, 1f, to, to);     // end cap
	}

	/** A slice of ground: filled from the line x1/y1 - x2/y2 down by {@code depth}, fading between colours. */
	public void ground(Batch batch, float x1, float y1, float x2, float y2, float depth, Color top, Color bottom) {
		final float t = top.toFloatBits(), b = bottom.toFloatBits();
		put(0, x1, y1 - depth, b, 0.5f, 0.5f);
		put(5, x1, y1, t, 0.5f, 0.5f);
		put(10, x2, y2, t, 0.5f, 0.5f);
		put(15, x2, y2 - depth, b, 0.5f, 0.5f);
		batch.draw(dot, quad, 0, 20);
	}

	/** A filled rectangle with rounded corners, without overlapping parts (safe for translucent colours). */
	public void roundRect(Batch batch, float x, float y, float w, float h, float radius, Color c) {
		final float col = c.toFloatBits();
		final float r = Math.min(radius, Math.min(w, h) * 0.5f);
		rect(batch, x + r, y, w - 2f * r, h, col);
		rect(batch, x, y + r, r, h - 2f * r, col);
		rect(batch, x + w - r, y + r, r, h - 2f * r, col);
		batch.setColor(c);
		batch.draw(dot, x, y, r, r, 0f, 1f, 0.5f, 0.5f);                 // four quarter discs
		batch.draw(dot, x + w - r, y, r, r, 0.5f, 1f, 1f, 0.5f);
		batch.draw(dot, x, y + h - r, r, r, 0f, 0.5f, 0.5f, 0f);
		batch.draw(dot, x + w - r, y + h - r, r, r, 0.5f, 0.5f, 1f, 0f);
	}

	/** {@link #roundRect} shaded from {@code top} down to {@code bottom}. */
	public void panel(Batch batch, float x, float y, float w, float h, float radius, Color top, Color bottom) {
		final float r = Math.max(0f, Math.min(radius, Math.min(w, h) * 0.5f));
		final float low = shade(bottom, top, h > 0f ? r / h : 0f), high = shade(bottom, top, h > 0f ? 1f - r / h : 1f);
		final float foot = bottom.toFloatBits(), head = top.toFloatBits();
		span(batch, x + r, y, w - 2f * r, h, 0.5f, 0.5f, 0.5f, 0.5f, foot, head);
		if (r <= 0f)
			return;
		span(batch, x, y + r, r, h - 2f * r, 0.5f, 0.5f, 0.5f, 0.5f, low, high);
		span(batch, x + w - r, y + r, r, h - 2f * r, 0.5f, 0.5f, 0.5f, 0.5f, low, high);
		span(batch, x, y, r, r, 0f, 1f, 0.5f, 0.5f, foot, low);
		span(batch, x + w - r, y, r, r, 0.5f, 1f, 1f, 0.5f, foot, low);
		span(batch, x, y + h - r, r, r, 0f, 0.5f, 0.5f, 0f, high, head);
		span(batch, x + w - r, y + h - r, r, r, 0.5f, 0.5f, 1f, 0f, high, head);
	}

	/** An upright quad with one colour along its foot and one along its head. */
	private void span(Batch batch, float x, float y, float w, float h, float u1, float v1, float u2, float v2,
			float foot, float head) {
		put(0, x, y, foot, u1, v1);
		put(5, x, y + h, head, u1, v2);
		put(10, x + w, y + h, head, u2, v2);
		put(15, x + w, y, foot, u2, v1);
		batch.draw(dot, quad, 0, 20);
	}

	private void rect(Batch batch, float x, float y, float w, float h, float color) {
		put(0, x, y, color, 0.5f, 0.5f);
		put(5, x, y + h, color, 0.5f, 0.5f);
		put(10, x + w, y + h, color, 0.5f, 0.5f);
		put(15, x + w, y, color, 0.5f, 0.5f);
		batch.draw(dot, quad, 0, 20);
	}

	/** A filled triangle (hard edges; keep it small or outline it). */
	public void triangle(Batch batch, float x1, float y1, float x2, float y2, float x3, float y3, Color c) {
		final float col = c.toFloatBits();
		put(0, x1, y1, col, 0.5f, 0.5f);
		put(5, x2, y2, col, 0.5f, 0.5f);
		put(10, x3, y3, col, 0.5f, 0.5f);
		put(15, x3, y3, col, 0.5f, 0.5f);
		batch.draw(dot, quad, 0, 20);
	}

	/**
	 * One slice of a ribbon: from point 1 to point 2, widened by the given half-width vectors. Slices that
	 * share their end vectors join without gaps or overlaps.
	 */
	public void slice(Batch batch, float x1, float y1, float x2, float y2, float w1x, float w1y, float w2x,
			float w2y, Color from, Color to) {
		final float a = from.toFloatBits(), b = to.toFloatBits();
		put(0, x1 - w1x, y1 - w1y, a, 0.5f, 1f);
		put(5, x1 + w1x, y1 + w1y, a, 0.5f, 0f);
		put(10, x2 + w2x, y2 + w2y, b, 0.5f, 0f);
		put(15, x2 - w2x, y2 - w2y, b, 0.5f, 1f);
		batch.draw(dot, quad, 0, 20);
	}

	/** Quad from point 1 to point 2 taking u1..u2 of the disc. */
	private void piece(Batch batch, float x1, float y1, float x2, float y2, float w1x, float w1y, float w2x,
			float w2y, float u1, float u2, float from, float to) {
		put(0, x1 - w1x, y1 - w1y, from, u1, 1f);
		put(5, x1 + w1x, y1 + w1y, from, u1, 0f);
		put(10, x2 + w2x, y2 + w2y, to, u2, 0f);
		put(15, x2 - w2x, y2 - w2y, to, u2, 1f);
		batch.draw(dot, quad, 0, 20);
	}

	private void put(int i, float x, float y, float color, float u, float v) {
		quad[i] = x;
		quad[i + 1] = y;
		quad[i + 2] = color;
		quad[i + 3] = u;
		quad[i + 4] = v;
	}

	// --- text in the game's lettering ------------------------------------------------

	private static final float GAP = 0.26f;

	/** Width of {@code text} at cap height {@code h}. */
	public float width(CharSequence text, float h) {
		float w = 0f;
		for (int i = 0; i < text.length(); i++)
			w += (Lettering.of(text.charAt(i)).width * Lettering.SQUEEZE + (i > 0 ? GAP : 0f)) * h;
		return w + Lettering.SLANT * h;
	}

	/** Draw {@code text} with its baseline-left corner at x/y. */
	public void text(Batch batch, CharSequence text, float x, float y, float h, float stroke, Color c) {
		text(batch, text, x, y, h, stroke, c, c);
	}

	/** Like {@link #text(Batch, CharSequence, float, float, float, float, Color)}, shaded from top to bottom. */
	public void text(Batch batch, CharSequence text, float x, float y, float h, float stroke, Color top,
			Color bottom) {
		for (int i = 0; i < text.length(); i++) {
			final Lettering.Glyph glyph = Lettering.of(text.charAt(i));
			for (float[] s : glyph.strokes)
				for (int k = 0; k + 3 < s.length; k += 2)
					line(batch, x + (s[k] * Lettering.SQUEEZE + s[k + 1] * Lettering.SLANT) * h, y + s[k + 1] * h,
							x + (s[k + 2] * Lettering.SQUEEZE + s[k + 3] * Lettering.SLANT) * h, y + s[k + 3] * h,
							stroke, shade(bottom, top, s[k + 1]), shade(bottom, top, s[k + 3]));
			x += (glyph.width * Lettering.SQUEEZE + GAP) * h;
		}
	}

	private static float shade(Color bottom, Color top, float t) {
		final float k = MathUtils.clamp(t, 0f, 1f);
		return Color.toFloatBits(bottom.r + (top.r - bottom.r) * k, bottom.g + (top.g - bottom.g) * k,
				bottom.b + (top.b - bottom.b) * k, bottom.a + (top.a - bottom.a) * k);
	}

	// --- textures --------------------------------------------------------------------

	private static Texture createDot(int size) {
		final Pixmap p = new Pixmap(size, size, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		final float r = size * 0.5f;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				final float dx = x + 0.5f - r, dy = y + 0.5f - r;
				// a few source pixels of fade, so the edge stays smooth when drawn small
				final float cover = MathUtils.clamp((r - (float) Math.sqrt(dx * dx + dy * dy)) / 4f, 0f, 1f);
				p.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, cover));
			}
		}
		return upload(p);
	}

	private static Texture createGlow(int size) {
		final Pixmap p = new Pixmap(size, size, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		final float r = size * 0.5f;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				final float dx = x + 0.5f - r, dy = y + 0.5f - r;
				final float t = MathUtils.clamp(1f - (float) Math.sqrt(dx * dx + dy * dy) / r, 0f, 1f);
				p.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, t * t * (3f - 2f * t)));
			}
		}
		return upload(p);
	}

	private static Texture upload(Pixmap p) {
		final Texture t = new Texture(p, true); // mip maps keep thin strokes smooth
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		p.dispose();
		return t;
	}
}
