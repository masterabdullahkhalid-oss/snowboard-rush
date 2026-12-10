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

/**
 * (U8) A 3-2-1 count-in shown when a run resumes from pause, so the rider gets a breath before the world
 * moves again. The world stays frozen (paused) while this plays; it calls back once it reaches zero.
 */
public class CountIn extends Actor {

	private static final float STEP = 0.6f; // seconds each number is held
	private static final Color ICE = new Color(0.55f, 0.90f, 1f, 1f);
	private static final Color NIGHT = new Color(0.05f, 0.09f, 0.18f, 1f);

	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color();
	private float t = -1f; // < 0 = idle
	private Runnable onDone;

	/** Begin the 3-2-1; {@code onDone} runs the frame it finishes (unpause there). */
	public void start(Runnable onDone) {
		this.onDone = onDone;
		this.t = 0f;
	}

	public boolean running() {
		return t >= 0f;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (t < 0f)
			return;
		t += delta;
		if (t >= 3f * STEP) {
			t = -1f;
			final Runnable d = onDone;
			onDone = null;
			if (d != null)
				d.run();
		}
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (t < 0f || getStage() == null)
			return;
		final float old = batch.getPackedColor();
		final float w = getStage().getWidth(), h = getStage().getHeight(), u = h / 100f;
		final float cx = w * 0.5f, cy = h * 0.52f;
		final int shown = 3 - (int) (t / STEP); // 3, 2, 1
		if (shown < 1) {
			batch.setPackedColor(old);
			return;
		}
		final float f = (t % STEP) / STEP; // 0..1 within this number
		final float appear = MathUtils.clamp(f / 0.16f, 0f, 1f);
		final float fade = 1f - MathUtils.clamp((f - 0.68f) / 0.32f, 0f, 1f);
		final float a = Interpolation.pow2.apply(appear) * fade * parentAlpha;
		if (a <= 0f) {
			batch.setPackedColor(old);
			return;
		}
		final float scale = 1f + 0.4f * (1f - Interpolation.pow3Out.apply(appear)); // 1.4 -> 1.0 pop
		final float r = u * 13f * scale;
		pen.glow(batch, cx, cy, r * 3.4f, r * 3.4f, c.set(ICE.r, ICE.g, ICE.b, 0.18f * a));
		pen.dot(batch, cx, cy, r * 2f, c.set(NIGHT.r, NIGHT.g, NIGHT.b, 0.55f * a));
		final String s = String.valueOf(shown);
		final float size = u * 15f * scale;
		pen.text(batch, s, cx - pen.width(s, size) * 0.5f, cy - size * 0.5f, size, size * 0.14f, c.set(1f, 1f, 1f, a));
		batch.setPackedColor(old);
	}
}
