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

import ardash.lato.Settings;
import ardash.lato.utils.Missions;

/**
 * (U5) At the start of each run a clean card slides in at the top with today's three goals and how far
 * along each one is, holds for a beat, then fades away — it orients the player each run without cluttering
 * the ride. Self-timed and touch-through; built from {@link Missions#todays()}, styled from {@link Theme}.
 */
public class GoalStrip extends Actor {

	private static final float IN = 0.35f, HOLD = 2.8f, OUT = 0.6f, LIFE = IN + HOLD + OUT;

	private Missions.Mission[] missions;
	private float t = -1f; // <0 = idle / hidden
	private float u = 10f, lw = 100f, lh = 100f;

	private final Color c = new Color();

	public GoalStrip() {
		setTouchable(Touchable.disabled);
		setVisible(false);
	}

	/** Show today's goals for a beat. Ignored if there are none. */
	public void appear(Missions.Mission[] todays) {
		if (todays == null || todays.length == 0)
			return;
		missions = todays;
		resize();
		t = 0f;
		setVisible(true);
	}

	public void layout(float width, float height) {
		lw = width;
		lh = height;
		resize();
	}

	private void resize() {
		u = lh / 100f;
		final int n = missions != null ? missions.length : 3;
		final float w = Math.min(lw * 0.92f, 64f * u);
		final float h = 7.4f * u + n * 6.6f * u;
		setBounds(lw * 0.5f - w * 0.5f, lh - h - 5.5f * u, w, h);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (t < 0f)
			return;
		t += delta;
		if (t > LIFE) {
			t = -1f;
			setVisible(false);
		}
	}

	private float fade() {
		if (t < 0f)
			return 0f;
		if (t < IN)
			return Interpolation.pow2Out.apply(t / IN);
		if (t < IN + HOLD)
			return 1f;
		return 1f - Interpolation.pow2In.apply((t - IN - HOLD) / OUT);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (t < 0f || missions == null)
			return;
		final float f = fade();
		final float a = f * getColor().a * parentAlpha;
		if (a <= 0.003f)
			return;
		final StrokePen pen = StrokePen.get();
		final float old = batch.getPackedColor();
		// a small slide down as it arrives (off under reduce-motion)
		final float slide = Settings.isReduceMotion() ? 0f : (1f - f) * 3.2f * u;
		final float x = getX(), y = getY() + slide, w = getWidth(), h = getHeight();

		pen.panel(batch, x, y, w, h, 2.4f * u,
				c.set(Theme.NIGHT.r, Theme.NIGHT.g, Theme.NIGHT.b, 0.84f * a),
				c.set(Theme.NIGHT_DEEP.r, Theme.NIGHT_DEEP.g, Theme.NIGHT_DEEP.b, 0.84f * a));

		pen.text(batch, "TODAY'S GOALS", x + 3.6f * u, y + h - 3.1f * u, 1.9f * u, 0.32f * u,
				c.set(Theme.ICE.r, Theme.ICE.g, Theme.ICE.b, a));

		for (int i = 0; i < missions.length; i++) {
			final Missions.Mission m = missions[i];
			final boolean done = m.done;
			final float ry = y + h - 7.0f * u - i * 6.6f * u; // text top of this row

			pen.dot(batch, x + 4.6f * u, ry - 0.9f * u, 2.3f * u,
					done ? c.set(Theme.GREEN.r, Theme.GREEN.g, Theme.GREEN.b, a)
							: c.set(Theme.GOLD.r, Theme.GOLD.g, Theme.GOLD.b, 0.55f * a));

			pen.text(batch, m.describe(), x + 8.2f * u, ry, 1.8f * u, 0.3f * u,
					done ? c.set(Theme.MUTED.r, Theme.MUTED.g, Theme.MUTED.b, a)
							: c.set(Theme.WHITE.r, Theme.WHITE.g, Theme.WHITE.b, a));

			final String prog = done ? "✓" : Math.min(m.progress, m.target) + "/" + m.target;
			final float pw = pen.width(prog, 1.8f * u);
			pen.text(batch, prog, x + w - 3.6f * u - pw, ry, 1.8f * u, 0.3f * u,
					done ? c.set(Theme.GREEN.r, Theme.GREEN.g, Theme.GREEN.b, a)
							: c.set(Theme.GOLD.r, Theme.GOLD.g, Theme.GOLD.b, a));

			final float bx = x + 8.2f * u, bw = w - 11.8f * u - pw, by = ry - 3.2f * u;
			pen.roundRect(batch, bx, by, bw, 0.7f * u, 0.35f * u, c.set(1f, 1f, 1f, 0.12f * a));
			final float part = done ? 1f : MathUtils.clamp(m.progress / (float) Math.max(1, m.target), 0f, 1f);
			if (part > 0f)
				pen.roundRect(batch, bx, by, Math.max(0.7f * u, bw * part), 0.7f * u, 0.35f * u,
						c.set(done ? Theme.GREEN.r : Theme.GOLD.r, done ? Theme.GREEN.g : Theme.GOLD.g,
								done ? Theme.GREEN.b : Theme.GOLD.b, a));
		}
		batch.setPackedColor(old);
	}
}
