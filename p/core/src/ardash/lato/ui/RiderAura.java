package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.meta.PowerUps;

/**
 * What a power-up looks like around the rider: rings drawing inward for the magnet, circling stars while
 * invincible, a gold glow and trail for the golden board, speed lines for turbo and rising arrows for the
 * super jump. Drawn on the screen layer at the rider's
 * projected position; it changes nothing in the game.
 */
public class RiderAura extends Actor {

	private static final int TRAIL = 28;

	private final PowerUps powers;
	private final boolean still; // reduce-motion: a plain glow only
	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color();
	private final float[] x = new float[TRAIL], y = new float[TRAIL], age = new float[TRAIL];
	private float riderX, riderY, metre, drift, time, wait;
	private int next;
	private int trail;      // the chosen trail colour, 0 = plain snow
	private float orbFactor = 1f;
	private boolean shown;
	// F12: snow-dust particles — only while on the ground at speed
	private static final int SNOW = 20;
	private final float[] sx = new float[SNOW], sy = new float[SNOW], sa = new float[SNOW], svx = new float[SNOW], svy = new float[SNOW];
	private int snNext;
	private float snWait;
	private float onGroundSpeed; // m/s, fed each frame; 0 when in air
	private final Color burstColour = new Color();
	private float burstAge = 1f;
	private float scarfLen = 0f; // F8: 0..1, fed by combo multiplier each frame

	public RiderAura(PowerUps powers, boolean reducedMotion) {
		this.powers = powers;
		this.still = reducedMotion;
		setTouchable(Touchable.disabled);
		for (int i = 0; i < TRAIL; i++) age[i] = 1f;
		for (int i = 0; i < SNOW; i++) sa[i] = 1f;
	}

	/** The trail colour from the garage and how far the board widens the magnet. */
	public void setLoadout(int trailColour, float magnetFactor) {
		trail = trailColour;
		orbFactor = magnetFactor;
	}

	// G4: board index for per-board visual effects (Ember=2 fire glow, Glacier=1 ice, Lodestone=4 gold, Aurora=5 rainbow)
	private int boardIndex = 0;
	public void setBoardIndex(int b) { boardIndex = b; }

	/** F12: set on-ground speed (m/s); pass 0 when in the air to stop emitting snow dust. */
	public void setOnGroundSpeed(float mps) { onGroundSpeed = mps; }

	/** F8: set scarf length from current combo multiplier (0 = no combo, max combo → 1). */
	public void setScarfLen(float len) { scarfLen = len; }

	/** The rider's centre on screen, the pixels in a metre there, and the speed in m/s; or hide it. */
	public void follow(float screenX, float screenY, float pixelsPerMetre, float speed, boolean visible) {
		riderX = screenX;
		riderY = screenY;
		metre = pixelsPerMetre;
		drift = speed * pixelsPerMetre * 0.45f;
		shown = visible;
	}

	/** A ring and a shower of sparks around the rider: for a landed trick or a treasure. */
	public void burst(Color colour) {
		burstColour.set(colour);
		burstAge = still ? 1f : 0f;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		time += delta;
		burstAge = Math.min(1f, burstAge + delta * 1.9f);
		for (int i = 0; i < TRAIL; i++) {
			age[i] = Math.min(1f, age[i] + delta * 1.8f);
			x[i] -= drift * delta;
		}
		// F12: snow dust — emit proportional to ground speed, fade out quickly
		for (int i = 0; i < SNOW; i++) {
			if (sa[i] < 1f) {
				sa[i] = Math.min(1f, sa[i] + delta * 2.8f);
				sx[i] -= delta * svx[i];
				sy[i] += delta * svy[i];
			}
		}
		snWait -= delta;
		if (shown && !still && onGroundSpeed > 4f && snWait <= 0f) {
			final float rate = 0.04f + 0.012f * Math.max(0f, onGroundSpeed - 4f);
			snWait = rate;
			final float spd = onGroundSpeed * metre;
			svx[snNext] = spd * MathUtils.random(0.5f, 1.1f);
			svy[snNext] = spd * MathUtils.random(0.05f, 0.35f);
			sx[snNext] = riderX - metre * MathUtils.random(0.3f, 0.9f);
			sy[snNext] = riderY - metre * MathUtils.random(0.0f, 0.3f);
			sa[snNext] = 0f;
			snNext = (snNext + 1) % SNOW;
		}
		wait -= delta;
		// F5: always emit a faint white board-line trail even on the default trail (plain snow sparkle)
		if (shown && !still && wait <= 0f) {
			wait = powers.isActive(PowerUps.GOLDEN) ? 0.035f : (trail != 0 ? 0.07f : 0.10f);
			x[next] = riderX - metre * MathUtils.random(0.1f, 0.5f);
			y[next] = riderY - metre * MathUtils.random(0.1f, 0.7f);
			age[next] = 0f;
			next = (next + 1) % TRAIL;
		}
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (!shown)
			return;
		final float old = batch.getPackedColor();
		final float m = metre;
		// G4: board-specific aura glow under the rider (Glacier=ice blue, Ember=fire orange, Lodestone=gold, Aurora=rainbow)
		if (boardIndex > 0 && !ardash.lato.Settings.isReduceMotion()) {
			final float pulse = 0.6f + 0.4f * com.badlogic.gdx.math.MathUtils.sin(time * 2.2f);
			switch (boardIndex) {
				case 1: pen.glow(batch, riderX, riderY, m * 1.8f, m * 0.6f, c.set(0.4f, 0.8f, 1.0f, 0.22f * pulse * parentAlpha)); break; // Glacier
				case 2: pen.glow(batch, riderX, riderY, m * 1.8f, m * 0.6f, c.set(1.0f, 0.4f, 0.1f, 0.22f * pulse * parentAlpha)); break; // Ember
				case 3: pen.glow(batch, riderX, riderY, m * 1.8f, m * 0.6f, c.set(0.5f, 1.0f, 0.4f, 0.22f * pulse * parentAlpha)); break; // Cyclone
				case 4: pen.glow(batch, riderX, riderY, m * 2.0f, m * 0.7f, c.set(1.0f, 0.85f, 0.2f, 0.28f * pulse * parentAlpha)); break; // Lodestone
				case 5: // Aurora — slow rainbow shift
					final float h = (time * 0.15f) % 1f;
					final int qi = (int)(h * 6); final float f = h * 6f - qi;
					switch (qi % 6) {
						case 0: c.set(1f, f, 0f, 0.3f * parentAlpha); break;
						case 1: c.set(1f-f, 1f, 0f, 0.3f * parentAlpha); break;
						case 2: c.set(0f, 1f, f, 0.3f * parentAlpha); break;
						case 3: c.set(0f, 1f-f, 1f, 0.3f * parentAlpha); break;
						case 4: c.set(f, 0f, 1f, 0.3f * parentAlpha); break;
						default: c.set(1f, 0f, 1f-f, 0.3f * parentAlpha); break;
					}
					pen.glow(batch, riderX, riderY, m * 2.2f, m * 0.8f, c);
					break;
				default: break;
			}
		}
		// F8: scarf — red tail streaming behind the rider, length grows with combo
		if (scarfLen > 0.05f && !ardash.lato.Settings.isReduceMotion()) {
			final float tail = m * (0.5f + scarfLen * 2.8f);
			final float wave = com.badlogic.gdx.math.MathUtils.sin(time * 6f) * m * 0.18f * scarfLen;
			pen.line(batch, riderX, riderY + m * 0.72f,
					riderX - tail, riderY + m * 0.72f + wave,
					m * 0.11f, c.set(0.90f, 0.15f, 0.15f, 0.80f * parentAlpha * Math.min(1f, scarfLen * 2.5f)));
			pen.line(batch, riderX - tail * 0.6f, riderY + m * 0.72f + wave * 0.5f,
					riderX - tail, riderY + m * 0.72f + wave,
					m * 0.07f, c.set(1f, 0.55f, 0.55f, 0.50f * parentAlpha * Math.min(1f, scarfLen * 2.5f)));
		}
		for (int i = 0; i < TRAIL; i++) {
			if (age[i] >= 1f)
				continue;
			final float s = m * 0.55f * (1f - age[i]);
			RiderLook.trail(powers.isActive(PowerUps.GOLDEN) ? 1 : trail, time - age[i], c);
			batch.setColor(c.r, c.g, c.b, (1f - age[i]) * parentAlpha);
			batch.draw(CoinArt.sparkle(), x[i] - s * 0.5f, y[i] - s * 0.5f, s, s);
		}
		// F12: snow dust — small white sparkles behind the board
		if (!still) {
			for (int i = 0; i < SNOW; i++) {
				if (sa[i] >= 1f) continue;
				final float fade = 1f - sa[i];
				final float sz = metre * 0.22f * fade;
				batch.setColor(0.92f, 0.96f, 1f, 0.70f * fade * parentAlpha);
				batch.draw(CoinArt.sparkle(), sx[i] - sz * 0.5f, sy[i] - sz * 0.5f, sz, sz);
			}
		}
		if (powers.isActive(PowerUps.TURBO) && !still) {
			final Color tint = PowerArt.tint(PowerUps.TURBO);
			for (int i = 0; i < 6; i++) { // streaks flying back past him
				final float p = (time * 2.6f + i * 0.17f) % 1f;
				final float sx = riderX - m * (0.8f + 3.2f * p), sy = riderY + m * (i - 2.5f) * 0.28f;
				pen.line(batch, sx, sy, sx - m * (0.6f + 0.8f * (i % 3) * 0.5f), sy, m * 0.07f,
						c.set(tint.r, tint.g, tint.b, (1f - p) * 0.85f * parentAlpha));
			}
		}
		if (powers.isActive(PowerUps.SUPER_JUMP)) {
			final Color tint = PowerArt.tint(PowerUps.SUPER_JUMP);
			for (int i = 0; i < 3; i++) { // little arrows rising from under the board
				final float p = still ? i / 3f : (time * 1.3f + i / 3f) % 1f;
				final float ax = riderX + m * (i - 1) * 0.55f, ay = riderY - m * (1.35f - 0.7f * p), s = m * 0.2f;
				c.set(tint.r, tint.g, tint.b, (1f - p) * 0.9f * parentAlpha);
				pen.line(batch, ax - s, ay - s, ax, ay, m * 0.08f, c);
				pen.line(batch, ax, ay, ax + s, ay - s, m * 0.08f, c);
			}
		}
		if (burstAge < 1f) {
			final float out = 1f - (1f - burstAge) * (1f - burstAge), fade = (1f - burstAge) * parentAlpha;
			circle(batch, m * (0.6f + 2.2f * out), m * 0.16f * (1f - burstAge) + m * 0.02f,
					c.set(burstColour.r, burstColour.g, burstColour.b, 0.8f * fade));
			for (int i = 0; i < 12; i++) {
				final float a = i * 30f + 15f * (i % 2), far = m * (0.5f + (2.2f + 0.8f * (i % 3)) * out),
						s = m * 0.5f * (1f - burstAge * 0.6f);
				batch.setColor(burstColour.r, burstColour.g, burstColour.b, fade);
				batch.draw(CoinArt.sparkle(), riderX + MathUtils.cosDeg(a) * far - s * 0.5f,
						riderY + MathUtils.sinDeg(a) * far - s * 0.5f, s, s);
			}
		}
		if (powers.isActive(PowerUps.SHIELD)) { // a bubble with a light sliding over it
			final Color tint = PowerArt.tint(PowerUps.SHIELD);
			final float radius = m * (1.35f + (still ? 0f : 0.05f * MathUtils.sin(time * 5f)));
			pen.glow(batch, riderX, riderY, radius * 2.5f, radius * 2.5f,
					c.set(tint.r, tint.g, tint.b, 0.16f * parentAlpha));
			circle(batch, radius, m * 0.07f, c.set(tint.r, tint.g, tint.b, 0.75f * parentAlpha));
			final float at = still ? 120f : time * 90f;
			pen.dot(batch, riderX + MathUtils.cosDeg(at) * radius, riderY + MathUtils.sinDeg(at) * radius, m * 0.22f,
					c.set(1f, 1f, 1f, 0.9f * parentAlpha));
		}
		if (powers.isActive(PowerUps.GOLDEN))
			halo(batch, PowerArt.tint(PowerUps.GOLDEN), 0.14f * parentAlpha);
		if (powers.isActive(PowerUps.INVINCIBLE)) {
			final Color tint = PowerArt.tint(PowerUps.INVINCIBLE);
			halo(batch, tint, (still ? 0.18f : 0.15f + 0.1f * MathUtils.sin(time * 9f)) * parentAlpha);
			for (int i = 0; i < 3 && !still; i++) {
				final float a = time * 260f + i * 120f, s = m * 0.55f;
				batch.setColor(1f, 0.92f, 1f, parentAlpha);
				batch.draw(CoinArt.sparkle(), riderX + MathUtils.cosDeg(a) * m * 1.25f - s * 0.5f,
						riderY + MathUtils.sinDeg(a) * m * 0.8f - s * 0.5f, s, s);
			}
		}
		if (powers.isActive(PowerUps.MAGNET)) {
			final Color tint = PowerArt.tint(PowerUps.MAGNET);
			for (int i = 0; i < 2; i++) {
				final float p = still ? i * 0.5f + 0.25f : (time * 1.1f + i * 0.5f) % 1f; // shrinks towards him
				circle(batch, (1.1f + (PowerUps.MAGNET_RADIUS * orbFactor - 1.1f) * (1f - p) * 0.7f) * m, m * 0.09f,
						c.set(tint.r, tint.g, tint.b, 0.8f * p * parentAlpha));
			}
		}
		batch.setPackedColor(old);
	}

	private void halo(Batch batch, Color tint, float alpha) {
		pen.glow(batch, riderX, riderY, metre * 3.4f, metre * 3.4f, c.set(tint.r, tint.g, tint.b, alpha));
	}

	private void circle(Batch batch, float radius, float width, Color color) {
		final float half = width * 0.5f;
		float co = 1f, si = 0f;
		for (int i = 1; i <= 40; i++) {
			final float cn = MathUtils.cosDeg(i * 9f), sn = MathUtils.sinDeg(i * 9f);
			pen.slice(batch, riderX + co * radius, riderY + si * radius, riderX + cn * radius, riderY + sn * radius,
					co * half, si * half, cn * half, sn * half, color, color);
			co = cn;
			si = sn;
		}
	}
}
