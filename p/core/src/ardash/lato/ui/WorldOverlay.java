package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.Settings;
import ardash.lato.meta.Events;
import ardash.lato.meta.World;

/** The sky's own traffic and a faint colour for each land, laid over the ride and under the display. */
public class WorldOverlay extends Actor {

	// T8: added TUNDRA (pale violet) and GLACIER (deep blue) tints
	private static final Color[] LAND = { new Color(1f, 1f, 1f, 0f), new Color(0.12f, 0.55f, 0.30f, 0.17f),
			new Color(1f, 0.62f, 0.25f, 0.15f), new Color(0.20f, 0.55f, 1f, 0.22f),
			new Color(0.70f, 0.75f, 1.00f, 0.14f), new Color(0.30f, 0.65f, 1.00f, 0.26f) };

	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color(), tintNow = new Color(1f, 1f, 1f, 0f), clear = new Color(), d = new Color();
	private int biome = World.PEAKS;
	private float clock, weather;

	public WorldOverlay() {
		setTouchable(Touchable.disabled);
	}

	private float shadowX, shadowY, shadowW, shadowA;
	private int event = Events.NONE;
	private float strength, progress;
	// F3: speed lines
	private float speedPct = 0f;

	/** The rider's shadow on the snow, in screen pixels; alpha 0 for none. */
	public void shadow(float x, float y, float width, float a) {
		shadowX = x;
		shadowY = y;
		shadowW = width;
		shadowA = a;
	}

	/** What the mountain is doing. */
	public void event(int kind, float strengthNow, float progressNow) {
		event = kind;
		strength = strengthNow;
		progress = progressNow;
	}

	public void land(int now) {
		biome = now;
	}

	/** F3: current smoothed speed percentage 0..1; drives speed-line intensity. */
	public void setSpeed(float pct) {
		speedPct = pct;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (event != Events.NONE) // weather moves even with reduced motion, only the traffic stands still
			weather += delta;
		tintNow.lerp(LAND[biome], Math.min(1f, delta * 0.6f));
		if (!Settings.isReduceMotion())
			clock += delta;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (getStage() == null)
			return;
		final float w = getStage().getWidth(), h = getStage().getHeight(), u = h / 100f;
		final float old = batch.getPackedColor();
		if (shadowA > 0.01f) {
			pen.glow(batch, shadowX, shadowY, shadowW * 1.7f, shadowW * 0.42f, c.set(0.05f, 0.08f, 0.2f, shadowA));
		}
		if (event != Events.NONE && strength > 0f)
			event(batch, w, h, u);
		if (tintNow.a > 0.004f) // thickest at the top, gone before the track
			pen.panel(batch, 0f, h * 0.30f, w, h * 0.70f, 0f, c.set(tintNow),
					clear.set(tintNow.r, tintNow.g, tintNow.b, 0f));
		if (Settings.particlesEnabled() && !Settings.isReduceMotion()) {
			balloon(batch, w, h, u);
			plane(batch, w, h, u);
		}
		// F3: speed lines — radial streaks from screen edges at high speed
		if (!Settings.isReduceMotion() && speedPct > 0.42f) {
			speedLines(batch, w, h, u);
		}
		batch.setPackedColor(old);
	}

	/** The same pseudo-random number for the same flake every frame. */
	private static float hash(int i) {
		final float v = MathUtils.sin(i * 12.9898f) * 43758.547f;
		return v - (float) Math.floor(v);
	}

	private static float wrap(float v) {
		return v - (float) Math.floor(v);
	}

	private void event(Batch batch, float w, float h, float u) {
		final float k = strength;
		final boolean lively = !Settings.isReduceMotion();
		if (event == Events.STORM) {
			veil(batch, w, h, 0.40f, 0.48f, 0.62f, 0.34f * k, 0.22f * k);
			final int flakes = Settings.particlesEnabled() && lively ? 150 : 40;
			for (int i = 0; i < flakes; i++) {
				final float speed = 0.55f + hash(i + 7);
				final float x = w * wrap(hash(i) - weather * speed * 0.9f);
				final float y = h * wrap(hash(i + 3) - weather * speed * 0.35f);
				final float len = (1.5f + 3f * hash(i + 11)) * u;
				pen.line(batch, x, y, x + len, y + len * 0.38f, 0.35f * u,
						c.set(1f, 1f, 1f, (0.3f + 0.5f * hash(i + 5)) * k));
			}
		} else if (event == Events.AVALANCHE) {
			final float front = w * (-0.22f + 0.40f * MathUtils.sin(MathUtils.PI * progress)) * 1f;
			for (int i = 0; i < 150; i++) {
				final float back = hash(i) * w * 0.42f;
				final float roll = lively ? weather * (2f + 3f * hash(i + 2)) : 0f;
				final float x = front - back + MathUtils.cos(roll + i) * 2.5f * u;
				final float y = h * (0.04f + 0.50f * hash(i + 9) * (1f - back / (w * 0.55f)))
						+ MathUtils.sin(roll + i) * 2.5f * u;
				pen.glow(batch, x, y, (10f + 16f * hash(i + 4)) * u, (9f + 13f * hash(i + 6)) * u,
						c.set(0.95f, 0.97f, 1f, 0.6f * k));
				if (i % 3 == 0) // lumps of snow thrown about inside the cloud
					pen.dot(batch, x + 3f * u * MathUtils.sin(roll * 1.7f), y + 4f * u * MathUtils.cos(roll),
							(1f + 2.4f * hash(i + 8)) * u, c.set(1f, 1f, 1f, 0.95f * k));
			}
		} else if (event == Events.METEORS) {
			veil(batch, w, h, 0.03f, 0.05f, 0.20f, 0.45f * k, 0.12f * k);
			for (int i = 0; i < 9; i++) {
				final float t = wrap(weather * (0.35f + 0.25f * hash(i)) + hash(i + 1));
				final float x = w * (hash(i + 2) * 1.3f - t * 0.35f), y = h * (1.05f - t * 0.55f);
				final float a = k * MathUtils.sin(MathUtils.PI * t);
				pen.slice(batch, x, y, x + 13f * u, y + 11f * u, -0.3f * u, 0.35f * u, 0f, 0f,
						c.set(1f, 0.93f, 0.75f, 0.9f * a), clear.set(0.6f, 0.75f, 1f, 0f));
				pen.glow(batch, x, y, 5f * u, 5f * u, c.set(1f, 0.95f, 0.8f, a));
			}
		} else { // an ice cave: dim, icicles overhead, lanterns passing
			veil(batch, w, h, 0.02f, 0.07f, 0.16f, 0.62f * k, 0.34f * k);
			final float move = lively ? weather * 0.35f : 0f;
			for (int i = 0; i < 26; i++) {
				final float x = w * (wrap(i / 26f - move) * 1.15f - 0.07f);
				final float drop = (6f + 15f * hash(i)) * u;
				pen.triangle(batch, x - 4f * u, h, x + 4f * u, h, x, h - drop,
						c.set(0.55f, 0.78f, 0.95f, 0.92f * k));
				pen.triangle(batch, x - 4f * u, h, x - u, h, x, h - drop, c.set(0.80f, 0.93f, 1f, 0.92f * k));
			}
			pen.panel(batch, 0f, h - 3f * u, w, 3f * u, 0f, c.set(0.45f, 0.68f, 0.90f, k),
					d.set(0.55f, 0.78f, 0.95f, k));
			for (int i = 0; i < 3; i++) {
				final float x = w * (wrap(i / 3f - move) * 1.2f - 0.1f), y = h * 0.74f;
				pen.line(batch, x, h, x, y, 0.25f * u, c.set(0.1f, 0.12f, 0.2f, k));
				pen.glow(batch, x, y, 28f * u, 28f * u, c.set(1f, 0.72f, 0.30f, 0.40f * k));
				pen.dot(batch, x, y, 3f * u, c.set(1f, 0.88f, 0.55f, k));
			}
		}
	}

	private void veil(Batch batch, float w, float h, float r, float g, float b, float top, float bottom) {
		pen.panel(batch, 0f, 0f, w, h, 0f, c.set(r, g, b, top), clear.set(r, g, b, bottom));
	}

	/**
	 * F3: speed lines — 16 short diagonal streaks that originate from the left and right
	 * screen edges and angle inward, suggesting fast horizontal motion. Intensity scales
	 * from 0 at 42% speed to full at 100%.
	 */
	private void speedLines(Batch batch, float w, float h, float u) {
		final float intensity = MathUtils.clamp((speedPct - 0.42f) / 0.58f, 0f, 1f);
		final int count = 14;
		for (int i = 0; i < count; i++) {
			final float ph = hash(i + 77);
			// animate with clock so lines shimmer: each line flickers independently
			final float vis = 0.4f + 0.6f * Math.abs(MathUtils.sin(clock * (1.8f + ph) + ph * 6f));
			final float alpha = intensity * vis * 0.28f;
			if (alpha < 0.01f) continue;
			final float y0 = h * (0.15f + 0.70f * ph);              // start height: spread across the screen
			final float len = (18f + 28f * hash(i + 83)) * u;       // streak length in world units
			final float slant = (3f + 5f * hash(i + 91)) * u;       // downward slant
			// left-side streaks (streak goes right → inward)
			pen.line(batch, 0f, y0, len, y0 - slant, 0.28f * u,
					c.set(1f, 1f, 1f, alpha));
			// right-side streaks (mirror)
			pen.line(batch, w, y0, w - len, y0 - slant, 0.28f * u,
					c.set(1f, 1f, 1f, alpha * 0.7f));
		}
	}

	/** A hot air balloon drifting by every so often. */
	private void balloon(Batch batch, float w, float h, float u) {
		final float turn = (clock + 8f) % 75f;
		if (turn > 38f)
			return;
		final float x = w * (-0.06f + 1.12f * turn / 38f),
				y = h * 0.745f + MathUtils.sin(clock * 0.7f) * 1.5f * u;
		pen.dot(batch, x, y, 6.4f * u, c.set(0.88f, 0.35f, 0.34f, 0.72f));
		pen.glow(batch, x - u, y + u, 5f * u, 5f * u, c.set(1f, 0.92f, 0.70f, 0.5f));
		pen.line(batch, x, y - 2.9f * u, x, y + 3f * u, 1.2f * u, c.set(1f, 0.84f, 0.40f, 0.65f));
		pen.line(batch, x - 2.1f * u, y - 2.4f * u, x - 0.8f * u, y - 5.2f * u, 0.18f * u,
				d.set(0.2f, 0.2f, 0.3f, 0.6f));
		pen.line(batch, x + 2.1f * u, y - 2.4f * u, x + 0.8f * u, y - 5.2f * u, 0.18f * u, d);
		pen.roundRect(batch, x - 1.1f * u, y - 6.4f * u, 2.2f * u, 1.5f * u, 0.4f * u,
				c.set(0.40f, 0.25f, 0.20f, 0.8f));
	}

	/** A little aeroplane high up with its trail. */
	private void plane(Batch batch, float w, float h, float u) {
		final float turn = (clock + 55f) % 95f;
		if (turn > 24f)
			return;
		final float x = w * (1.1f - 1.5f * turn / 24f), y = h * (0.86f - 0.02f * turn / 24f);
		pen.slice(batch, x + 1.5f * u, y, x + 34f * u, y + 0.7f * u, 0f, 0.18f * u, 0f, 0.7f * u,
				c.set(1f, 1f, 1f, 0.55f), clear.set(1f, 1f, 1f, 0f));
		pen.line(batch, x - 1.6f * u, y, x + 1.6f * u, y, 0.7f * u, c.set(0.92f, 0.95f, 1f, 0.9f));
		pen.line(batch, x - 0.2f * u, y, x + 1.1f * u, y - 1.1f * u, 0.4f * u, c);
		pen.line(batch, x + 1.1f * u, y, x + 1.8f * u, y + 0.9f * u, 0.4f * u, c);
		if ((int) (clock * 2f) % 2 == 0)
			pen.dot(batch, x - 1.6f * u, y, 0.8f * u, c.set(1f, 0.30f, 0.25f, 1f));
	}
}
