package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.meta.PowerUps;

/**
 * The running power-ups, stacked down the left edge under the score: each one's orb inside a ring that
 * drains with its time. The ring blinks in the last two seconds.
 */
public class PowerHud extends Actor {

	private final PowerUps powers;
	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color(), c2 = new Color();
	private float left, top, unit;
	private float time;

	public PowerHud(PowerUps powers) {
		this.powers = powers;
		setTouchable(Touchable.disabled);
	}

	/** Left edge, centre of the first chip, and the screen height everything scales with. */
	public void layout(float x, float y, float screenHeight) {
		left = x;
		top = y;
		unit = screenHeight / 100f;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		time += delta;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float old = batch.getPackedColor();
		final float r = unit * 3.4f;
		float y = top;
		for (int kind = 0; kind < PowerUps.COUNT; kind++) {
			if (!powers.isActive(kind))
				continue;
			final float cx = left + r, secs = powers.secondsLeft(kind);
			final boolean ending = kind != PowerUps.SHIELD && secs < 2f;
			final float a = parentAlpha * (ending ? 0.55f + 0.45f * Math.abs(MathUtils.sin(time * 8f)) : 1f);
			final Color tint = PowerArt.tint(kind);

			pen.dot(batch, cx, y, r * 2.15f, c.set(0.05f, 0.09f, 0.18f, 0.55f * a));
			ring(batch, cx, y, r * 0.98f, r * 0.16f, powers.fraction(kind), c.set(tint.r, tint.g, tint.b, a));
			batch.setColor(1f, 1f, 1f, a);
			batch.draw(PowerArt.region(kind), cx - r * 0.95f, y - r * 0.95f, r * 1.9f, r * 1.9f);

			final float h = unit * 2.0f, tx = cx + r * 1.45f;
			pen.text(batch, PowerArt.name(kind), tx + h * 0.08f, y - h * 0.62f, h, h * 0.19f,
					c.set(0.05f, 0.09f, 0.18f, 0.6f * a));
			pen.text(batch, PowerArt.name(kind), tx, y - h * 0.5f, h, h * 0.17f, c.set(1f, 1f, 1f, a),
					c2.set(tint.r, tint.g, tint.b, a));
			y -= r * 2.45f;
		}
		batch.setPackedColor(old);
	}

	/** Part of a circle, clockwise from the top. */
	private void ring(Batch batch, float cx, float cy, float radius, float width, float part, Color color) {
		final int steps = Math.max(2, (int) (60 * part));
		final float half = width * 0.5f;
		float co = 0f, si = 1f;
		for (int i = 1; i <= steps; i++) {
			final float angle = 90f - 360f * part * i / steps;
			final float cn = MathUtils.cosDeg(angle), sn = MathUtils.sinDeg(angle);
			pen.slice(batch, cx + co * radius, cy + si * radius, cx + cn * radius, cy + sn * radius,
					co * half, si * half, cn * half, sn * half, color, color);
			co = cn;
			si = sn;
		}
	}
}
