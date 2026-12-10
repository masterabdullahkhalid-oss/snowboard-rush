/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * The trick score under the coin counter: a star and the number rolling up. While a combo is alive it
 * shows the multiplier and a bar of the time left to land the next trick.
 */
public class ScoreChip extends Actor {

	private static final Color INK = new Color(0.05f, 0.09f, 0.18f, 1f);

	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color(), tone = new Color();
	private final StringBuilder text = new StringBuilder();
	private float shown, pop, time;
	private int target, multiplier = 1;
	private float timeLeft;       // of the combo window, 0..1
	private float screenH;

	public ScoreChip() {
		setTouchable(Touchable.disabled);
	}

	/** Left edge and vertical middle of the row. */
	public void layout(float x, float y, float screenHeight) {
		setPosition(x, y);
		screenH = screenHeight;
	}

	/** The live values, once per frame. */
	public void set(int score, int combo, float comboTimeLeft) {
		if (score > target || combo > multiplier)
			pop = 1f;
		if (score < target)
			shown = score; // a new run
		target = score;
		multiplier = combo;
		timeLeft = comboTimeLeft;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		time += delta;
		pop = Math.max(0f, pop - delta * 3f);
		shown += (target - shown) * Math.min(1f, delta * 7f);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (target <= 0)
			return;
		final float a = parentAlpha;
		final float old = batch.getPackedColor();
		final float h = screenH * 0.030f;
		final float x = getX(), y = getY();
		final boolean live = multiplier > 1 && timeLeft > 0f;
		tone.set(TrickBanner.comboColor(live ? multiplier : 1));

		text.setLength(0);
		text.append(Math.abs(target - shown) < 1f ? target : (int) shown);
		// the same dark capsule as the coin counter above it
		final float capH = h * 1.75f, capW = h * 2.75f + pen.width(text, h);
		final float capX = x + h * 0.7f - capH * 0.5f;
		final float rim = Math.max(1.5f, h * 0.07f);
		pen.roundRect(batch, capX - rim, y - capH * 0.5f - rim, capW + rim * 2f, capH + rim * 2f, capH * 0.5f + rim,
				c.set(tone.r, tone.g, tone.b, 0.5f * a));
		pen.roundRect(batch, capX, y - capH * 0.5f, capW, capH, capH * 0.5f, c.set(0.07f, 0.11f, 0.23f, 0.86f * a));

		final float r = h * (0.72f + 0.25f * pop);
		pen.glow(batch, x + h * 0.7f, y, r * 3.4f, r * 3.4f, c.set(tone.r, tone.g, tone.b, (0.35f + 0.5f * pop) * a));
		star(batch, x + h * 0.7f, y - h * 0.02f, r * 1.16f, c.set(INK.r, INK.g, INK.b, 0.7f * a));
		star(batch, x + h * 0.7f, y, r, c.set(tone.r, tone.g, tone.b, a));

		final float nh = h * (1f + 0.18f * pop);
		final float tx = x + h * 1.8f;
		pen.text(batch, text, tx + nh * 0.07f, y - nh * 0.58f, nh, nh * 0.2f, c.set(INK.r, INK.g, INK.b, 0.65f * a));
		pen.text(batch, text, tx, y - nh * 0.5f, nh, nh * 0.17f, c.set(1f, 1f, 1f, a));

		if (live) {
			final String combo = "x" + multiplier;
			final float ch = h * 0.82f;
			final float bx = x + h * 0.15f, by = y - h * 1.95f;
			pen.text(batch, combo, bx + ch * 0.07f, by - ch * 0.58f, ch, ch * 0.22f,
					c.set(INK.r, INK.g, INK.b, 0.65f * a));
			pen.text(batch, combo, bx, by - ch * 0.5f, ch, ch * 0.19f, c.set(tone.r, tone.g, tone.b, a));
			// time left to keep the chain; flickers when it is about to break
			final float barX = bx + pen.width(combo, ch) + h * 0.35f, barW = h * 3f, barH = h * 0.24f;
			final float flicker = timeLeft < 0.3f ? 0.55f + 0.45f * MathUtils.sin(time * 18f) : 1f;
			pen.roundRect(batch, barX, by - barH * 0.5f, barW, barH, barH * 0.5f, c.set(INK.r, INK.g, INK.b, 0.5f * a));
			pen.roundRect(batch, barX, by - barH * 0.5f, Math.max(barH, barW * timeLeft), barH, barH * 0.5f,
					c.set(tone.r, tone.g, tone.b, flicker * a));
		}
		batch.setPackedColor(old);
	}

	private void star(Batch batch, float cx, float cy, float r, Color color) {
		for (int i = 0; i < 5; i++) {
			final float tip = 90f + i * 72f;
			final float tx = cx + r * MathUtils.cosDeg(tip), ty = cy + r * MathUtils.sinDeg(tip);
			final float inner = r * 0.46f;
			final float lx = cx + inner * MathUtils.cosDeg(tip + 36f), ly = cy + inner * MathUtils.sinDeg(tip + 36f);
			final float rx = cx + inner * MathUtils.cosDeg(tip - 36f), ry = cy + inner * MathUtils.sinDeg(tip - 36f);
			pen.triangle(batch, cx, cy, lx, ly, tx, ty, color);
			pen.triangle(batch, cx, cy, tx, ty, rx, ry, color);
		}
	}
}
