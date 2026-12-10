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
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/**
 * A round button in the style of the ride display: dark glass, light rim and a drawn icon. The PLAY button
 * is filled with light and sends out slow rings, so it is the one thing that asks to be tapped.
 */
public class GlassButton extends Widget {

	public enum Icon { PLAY, GEAR, TROPHY, PAUSE, BOARD, FLAG, MENU }

	private static final Color GLASS = new Color(0.06f, 0.11f, 0.22f, 1f);
	private static final Color ICE = Theme.ICE; // (U3) shared palette

	private final Icon icon;
	private final Color c = new Color(), c2 = new Color();
	private float time, press;

	public GlassButton(Icon icon) {
		this.icon = icon;
		setTouchable(Touchable.enabled);
		addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				press = 1f;
				return false; // only the look; the caller's listener handles the tap
			}
		});
	}

	/** Place a button with radius {@code r} around the given centre. */
	public void place(float centerX, float centerY, float r) {
		setBounds(centerX - r, centerY - r, 2f * r, 2f * r);
	}

	/** Round hit area. */
	@Override
	public Actor hit(float x, float y, boolean touchable) {
		if (touchable && getTouchable() != Touchable.enabled)
			return null;
		if (!isVisible())
			return null;
		final float r = getWidth() * 0.5f;
		return (x - r) * (x - r) + (y - r) * (y - r) <= r * r * 1.15f ? this : null;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		time += delta;
		press = Math.max(0f, press - delta * 4f);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float a = getColor().a * parentAlpha;
		if (a <= 0.01f)
			return;
		final float old = batch.getPackedColor();
		final StrokePen pen = StrokePen.get();
		final float cx = getX() + getWidth() * 0.5f, cy = getY() + getHeight() * 0.5f;
		final float r = getWidth() * 0.5f * (1f - 0.10f * press);

		if (icon == Icon.PLAY) {
			pen.glow(batch, cx, cy, r * 4.2f, r * 4.2f, c.set(ICE.r, ICE.g, ICE.b, 0.55f * a));
			for (int i = 0; i < 2; i++) {
				final float life = (time * 0.55f + i * 0.5f) % 1f;
				circle(batch, pen, cx, cy, r * (1.05f + 0.55f * life), r * 0.05f * (1f - life) + 1f,
						c.set(1f, 1f, 1f, 0.7f * (1f - life) * a));
			}
			pen.dot(batch, cx, cy, r * 2f, c.set(1f, 1f, 1f, 0.92f * a));
			pen.dot(batch, cx, cy, r * 1.76f, c.set(GLASS.r, GLASS.g, GLASS.b, 0.92f * a));
			// a triangle with rounded corners, optically centred
			final float s = r * 0.42f * (1f + 0.04f * MathUtils.sin(time * 3f));
			final float x1 = cx - s * 0.55f, x2 = cx + s * 0.95f;
			c.set(1f, 1f, 1f, a);
			pen.triangle(batch, x1, cy + s * 0.9f, x1, cy - s * 0.9f, x2, cy, c);
			pen.line(batch, x1, cy + s * 0.9f, x1, cy - s * 0.9f, s * 0.28f, c);
			pen.line(batch, x1, cy + s * 0.9f, x2, cy, s * 0.28f, c);
			pen.line(batch, x1, cy - s * 0.9f, x2, cy, s * 0.28f, c);
		} else {
			pen.dot(batch, cx, cy, r * 2.12f, c.set(1f, 1f, 1f, 0.22f * a));
			pen.dot(batch, cx, cy, r * 2f, c.set(GLASS.r, GLASS.g, GLASS.b, 0.62f * a));
			c.set(1f, 1f, 1f, a);
			if (icon == Icon.PAUSE) {
				pen.line(batch, cx - r * 0.20f, cy - r * 0.30f, cx - r * 0.20f, cy + r * 0.30f, r * 0.18f, c);
				pen.line(batch, cx + r * 0.20f, cy - r * 0.30f, cx + r * 0.20f, cy + r * 0.30f, r * 0.18f, c);
			} else if (icon == Icon.GEAR) {
				for (int i = 0; i < 8; i++) {
					final float cos = MathUtils.cosDeg(i * 45f + time * 12f), sin = MathUtils.sinDeg(i * 45f + time * 12f);
					pen.line(batch, cx + cos * r * 0.30f, cy + sin * r * 0.30f, cx + cos * r * 0.50f,
							cy + sin * r * 0.50f, r * 0.18f, c);
				}
				pen.dot(batch, cx, cy, r * 0.74f, c);
				pen.dot(batch, cx, cy, r * 0.30f, c2.set(GLASS.r, GLASS.g, GLASS.b, a));
			} else if (icon == Icon.BOARD) { // a snowboard standing at a slant, with its two bindings
				final float ex = r * 0.30f, ey = r * 0.40f;
				pen.line(batch, cx - ex, cy - ey, cx + ex, cy + ey, r * 0.38f, c);
				final Color dark = new Color(0.07f, 0.11f, 0.24f, c.a);
				for (int k = -1; k <= 1; k += 2) {
					final float mx = cx + ex * 0.42f * k, my = cy + ey * 0.42f * k;
					pen.line(batch, mx - r * 0.12f, my + r * 0.09f, mx + r * 0.12f, my - r * 0.09f, r * 0.11f, dark);
				}
			} else if (icon == Icon.FLAG) { // a flag on its pole: the missions
				pen.line(batch, cx - r * 0.24f, cy - r * 0.42f, cx - r * 0.24f, cy + r * 0.42f, r * 0.14f, c);
				pen.triangle(batch, cx - r * 0.22f, cy + r * 0.44f, cx - r * 0.22f, cy - r * 0.02f, cx + r * 0.42f,
						cy + r * 0.21f, c);
			} else if (icon == Icon.MENU) { // four tiles
				for (int i = 0; i < 4; i++)
					pen.roundRect(batch, cx + (i % 2 == 0 ? -0.40f : 0.05f) * r, cy + (i < 2 ? 0.05f : -0.40f) * r,
							r * 0.35f, r * 0.35f, r * 0.09f, c);
			} else { // trophy
				pen.triangle(batch, cx - r * 0.38f, cy + r * 0.40f, cx + r * 0.38f, cy + r * 0.40f, cx, cy - r * 0.18f, c);
				pen.dot(batch, cx, cy + r * 0.20f, r * 0.50f, c);
				pen.line(batch, cx - r * 0.36f, cy + r * 0.40f, cx + r * 0.36f, cy + r * 0.40f, r * 0.12f, c);
				pen.line(batch, cx, cy, cx, cy - r * 0.34f, r * 0.12f, c);
				pen.line(batch, cx - r * 0.24f, cy - r * 0.40f, cx + r * 0.24f, cy - r * 0.40f, r * 0.14f, c);
			}
		}
		batch.setPackedColor(old);
	}

	private static void circle(Batch batch, StrokePen pen, float cx, float cy, float radius, float width, Color color) {
		final int steps = 64;
		final float half = width * 0.5f;
		float c = 1f, s = 0f;
		for (int i = 1; i <= steps; i++) {
			final float cn = MathUtils.cosDeg(360f * i / steps), sn = MathUtils.sinDeg(360f * i / steps);
			pen.slice(batch, cx + c * radius, cy + s * radius, cx + cn * radius, cy + sn * radius, c * half, s * half,
					cn * half, sn * half, color, color);
			c = cn;
			s = sn;
		}
	}
}
