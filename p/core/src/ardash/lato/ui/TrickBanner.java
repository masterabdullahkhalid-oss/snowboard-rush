/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * The celebration at the right edge of the sky: a compact slanted ribbon with the name of what just
 * happened, the points under it and a combo badge. It slides in from the side so that it never covers the
 * rider or the way ahead. Its colour climbs with the combo.
 */
public class TrickBanner extends Actor {

	private static final float LIFE = 1.7f, ENTER = 0.22f, LEAVE = 0.35f;
	private static final Color INK = new Color(0.05f, 0.09f, 0.18f, 1f);

	private final StrokePen pen = StrokePen.get();
	private final Color tone = new Color(), c = new Color(), c2 = new Color(), c3 = new Color();
	private final float size;        // 1 for tricks, smaller for plain messages
	private final boolean plain;     // reduce-motion: no zoom, rise or sparks

	private String title = "", points = "";
	private int multiplier;
	private float age = LIFE;
	private float rightX, centerY, unit;

	public TrickBanner(float size, boolean reducedMotion) {
		this.size = size;
		this.plain = reducedMotion;
		setTouchable(Touchable.disabled);
	}

	/** Where the lettering ends on the right, its centre line, and the screen height it scales with. */
	public void layout(float right, float y, float screenHeight) {
		rightX = right;
		centerY = y;
		unit = screenHeight / 100f;
	}

	/** A landed trick. */
	public void trick(String name, int earned, int combo) {
		show(name, "+" + earned, combo);
	}

	/** Any other news. */
	public void message(String text) {
		show(text, "", 1);
	}

	private void show(String name, String earned, int combo) {
		title = name.toUpperCase();
		points = earned;
		multiplier = combo;
		age = 0f;
		tone.set(comboColor(combo));
	}

	/** Ice for a single trick, then gold, orange and coral as the chain grows. */
	public static Color comboColor(int combo) {
		if (combo >= 5)
			return new Color(1f, 0.42f, 0.52f, 1f);
		if (combo >= 3)
			return new Color(1f, 0.60f, 0.24f, 1f);
		if (combo == 2)
			return new Color(1f, 0.82f, 0.28f, 1f);
		return new Color(0.42f, 0.88f, 1f, 1f);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (age < LIFE)
			age += delta;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (age >= LIFE)
			return;
		final float old = batch.getPackedColor();
		final float in = MathUtils.clamp(age / ENTER, 0f, 1f);
		final float out = MathUtils.clamp((age - (LIFE - LEAVE)) / LEAVE, 0f, 1f);
		final float a = parentAlpha * in * (1f - out);
		final float slide = plain ? 0f : unit * 26f * (1f - Interpolation.swingOut.apply(in));
		final float rise = plain ? 0f : unit * 3f * out * out;
		final float cy = centerY + rise;

		float h = unit * 5.6f * size;
		final float widest = unit * 62f * size;
		if (pen.width(title, h) > widest)
			h *= widest / pen.width(title, h);
		final float textWidth = pen.width(title, h);
		final float right = rightX + slide;
		final float cx = right - textWidth * 0.5f;

		ribbon(batch, right - textWidth, right + h, cy, h * 1.9f, a);
		if (!plain)
			sparks(batch, cx, cy, textWidth, h, a);

		outlined(batch, title, right - textWidth, cy - h * 0.5f, h, a);

		if (points.length() > 0) {
			final float ph = h * 0.66f;
			outlined(batch, points, right - pen.width(points, ph), cy - h * 1.05f - ph, ph, a);
		}
		if (multiplier > 1)
			badge(batch, right - textWidth - h * 1.15f, cy, h * 0.62f, a);
		batch.setPackedColor(old);
	}

	/** Dark glass behind the words: it melts in from the left and runs off the screen's edge. */
	private void ribbon(Batch batch, float left, float edgeOfScreen, float cy, float height, float a) {
		final float half = height * 0.5f, lean = half * Lettering.SLANT;
		final float from = left - height * 2.1f, solid = left - height * 0.2f, to = edgeOfScreen + lean;
		c.set(INK.r, INK.g, INK.b, 0.55f * a);
		c2.set(INK.r, INK.g, INK.b, 0f);
		pen.slice(batch, from, cy, solid, cy, lean, half, lean, half, c2, c);
		pen.slice(batch, solid, cy, to, cy, lean, half, lean, half, c, c);
		c.set(tone.r, tone.g, tone.b, a);
		c2.set(tone.r, tone.g, tone.b, 0f);
		final float edge = height * 0.03f;
		for (int side = -1; side <= 1; side += 2) {
			final float y = cy + side * half, dx = side * lean;
			pen.slice(batch, from + dx, y, solid + dx, y, 0f, edge, 0f, edge, c2, c);
			pen.slice(batch, solid + dx, y, to + dx, y, 0f, edge, 0f, edge, c, c);
		}
	}

	private void sparks(Batch batch, float cx, float cy, float textWidth, float h, float a) {
		final float t = age / 0.6f;
		if (t >= 1f)
			return;
		final float reach = Interpolation.pow2Out.apply(t);
		for (int i = 0; i < 18; i++) {
			final float angle = i * 20f + 7f;
			final float far = 0.75f + 0.25f * ((i * 7) % 5) / 4f;
			final float x = cx + MathUtils.cosDeg(angle) * (textWidth * 0.55f + h * 1.4f * reach) * far;
			final float y = cy + MathUtils.sinDeg(angle) * (h * 0.7f + h * 1.6f * reach) * far;
			c.set(tone.r, tone.g, tone.b, (1f - t) * a);
			pen.glow(batch, x, y, h * 0.7f, h * 0.7f, c);
			pen.dot(batch, x, y, h * 0.16f * (1f - t), c.set(1f, 1f, 1f, (1f - t) * a));
		}
	}

	/** Lettering with a deep outline and drop shadow, white shading into the combo colour. */
	private void outlined(Batch batch, String text, float x, float y, float h, float a) {
		final float stroke = h * 0.16f;
		pen.text(batch, text, x + h * 0.06f, y - h * 0.10f, h, stroke * 1.9f, c.set(INK.r, INK.g, INK.b, 0.45f * a));
		pen.text(batch, text, x, y, h, stroke * 1.8f, c.set(INK.r, INK.g, INK.b, a));
		c2.set(1f, 1f, 1f, a);
		c3.set(tone.r, tone.g, tone.b, a);
		pen.text(batch, text, x, y, h, stroke, c2, c3);
	}

	private void badge(Batch batch, float x, float y, float r, float a) {
		final float beat = plain ? 1f : 1f + 0.08f * MathUtils.sin(age * 14f);
		final float d = r * 2f * beat;
		pen.glow(batch, x, y, d * 2.1f, d * 2.1f, c.set(tone.r, tone.g, tone.b, 0.6f * a));
		pen.dot(batch, x, y, d, c.set(tone.r, tone.g, tone.b, a));
		pen.dot(batch, x, y, d * 0.82f, c.set(INK.r, INK.g, INK.b, a));
		final String text = "x" + multiplier;
		final float h = r * 0.74f;
		pen.text(batch, text, x - pen.width(text, h) * 0.5f, y - h * 0.5f, h, h * 0.19f, c.set(1f, 1f, 1f, a));
	}
}
