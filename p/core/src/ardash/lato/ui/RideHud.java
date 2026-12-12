/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.meta.Rules;

/**
 * The ride display: one slim, symmetric row at the top centre.
 * <ul>
 * <li>left: the live speed in a ring that fills with the speed and changes colour
 * ({@link Rules#speedColor});</li>
 * <li>middle: a scout view of the real way ahead (terrain, canyons, rocks, coins, the next milestone and
 * the personal-best flag) with the rider on it in the same pose as in the game, scarf streaming;</li>
 * <li>right: the distance in a matching ring that fills towards the next milestone.</li>
 * </ul>
 * It only displays what it is given; the caller passes the real values, terrain and objects.
 */
public class RideHud extends Actor {

	/** The scout view covers this many metres behind and ahead of the rider, one sample per metre. */
	public static final int BEHIND = 12, AHEAD = 62;
	public static final int SAMPLES = BEHIND + AHEAD + 1;
	public static final int ROCK = 0, COIN = 1, POWER_UP = 2, GEM = 3;

	private static final int MAX_ITEMS = 48;
	private static final int SCARF_SEGMENTS = 16;
	private static final float TOP_SPEED_KMH = 105f;

	private static final Color INK = new Color(0.07f, 0.11f, 0.22f, 1f);
	private static final Color GOLD = Theme.GOLD; // (U3) shared palette
	private static final Color DANGER = new Color(1f, 0.36f, 0.30f, 1f);

	private final StrokePen pen = StrokePen.get();
	private final Color accent = new Color();
	private final Color c1 = new Color(), c2 = new Color(), stepFrom = new Color(), stepTo = new Color();
	private final StringBuilder speedText = new StringBuilder();

	private final float[] ground = new float[SAMPLES];       // metres above the ground under the rider
	private final boolean[] solid = new boolean[SAMPLES];
	private final float[] itemX = new float[MAX_ITEMS], itemY = new float[MAX_ITEMS];
	private final int[] itemKind = new int[MAX_ITEMS];
	private int items;

	private float shownKmh, fraction, appear, time, phase, air;
	private float flare;          // 1 right after a milestone or a new best, fading
	private int meters;
	private int best;             // personal best before this run, 0 if none
	private int reached = -1;     // last milestone passed in this appearance
	private boolean beaten;
	private TextureRegion rider;
	private String distance = "0", unit = "M";
	private float screenW, screenH;

	private float vx0, vy0, vPxPerMetre, r;     // scout view origin and scale, ring radius

	public RideHud() {
		setTouchable(Touchable.disabled);
	}

	/**
	 * Show the live ride values.
	 *
	 * @param metersPerSecond real game speed
	 * @param speedFraction   0..1 between minimum and top speed
	 * @param travelled       metres travelled in this run
	 * @param personalBest    longest distance of earlier runs, 0 if none
	 * @param riderPose       the sprite of the rider's current pose
	 * @param inAir           whether the rider is jumping
	 */
	public void show(float metersPerSecond, float speedFraction, int travelled, int personalBest,
			TextureRegion riderPose, boolean inAir, float delta) {
		rider = riderPose;
		air += ((inAir ? 1f : 0f) - air) * Math.min(1f, delta * 7f);
		if (appear == 0f)
			shownKmh = Rules.toKmh(metersPerSecond); // start at the real value, not counting up from 0
		shownKmh += (Rules.toKmh(metersPerSecond) - shownKmh) * Math.min(1f, delta * 8f); // no flicker
		fraction += (MathUtils.clamp(speedFraction, 0f, 1f) - fraction) * Math.min(1f, delta * 3f);
		appear = Math.min(1f, appear + delta * 2.5f);
		time += delta;
		phase = (phase + delta * (5f + 12f * fraction)) % (MathUtils.PI2 * 100f);
		flare = Math.max(0f, flare - delta * 0.8f);
		Color.rgb888ToColor(accent, Rules.speedColor(shownKmh));
		accent.a = 1f;

		if (travelled != meters || reached < 0) {
			meters = travelled;
			final String label = Rules.distanceLabel(meters); // "640 M" / "1.23 KM"
			final int space = label.indexOf(' ');
			distance = label.substring(0, space);
			unit = label.substring(space + 1);
		}
		best = personalBest;
		final int passed = Rules.distanceMilestone(meters);
		if (reached >= 0 && passed > reached)
			flare = 1f;
		reached = passed;
		if (!beaten && best > 0 && meters > best) {
			beaten = true;
			flare = 1f;
		}
	}

	/** Fade in again the next time it is shown. */
	public void hide() {
		appear = 0f;
		flare = 0f;
		reached = -1;
		shownKmh = 0f;
		air = 0f;
		beaten = false;
	}

	/** Size and place for a screen of the given size. */
	public void layout(float width, float height) {
		screenW = width;
		screenH = height;
	}

	/** Terrain sample {@code i} (0 .. SAMPLES-1): height relative to the rider's ground, or a gap. */
	public void setGround(int i, float metresAbove, boolean isSolid) {
		ground[i] = metresAbove;
		solid[i] = isSolid;
	}

	public void clearItems() {
		items = 0;
	}

	/** An object in view: metres ahead of the rider (negative = behind) and above the rider's ground. */
	public void addItem(int kind, float metresAhead, float metresAbove) {
		if (items >= MAX_ITEMS || metresAhead < -BEHIND || metresAhead > AHEAD)
			return;
		itemKind[items] = kind;
		itemX[items] = metresAhead;
		itemY[items] = metresAbove;
		items++;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float a = parentAlpha * appear;
		if (a <= 0.01f)
			return;
		final float oldColor = batch.getPackedColor();

		r = screenH * 0.056f * ardash.lato.Settings.hudTextScale(); // P8: large-text mode
		final float gap = r * 0.55f;
		final float way = screenW * 0.23f;
		final float cy = screenH - r - screenH * 0.022f + (1f - appear) * r; // drops in from above
		final float left = (screenW - (way + 2f * gap + 4f * r)) * 0.5f;

		// one soft, even shade along the top instead of a blotch behind every element
		pen.ground(batch, 0f, screenH, screenW, screenH, screenH * 0.2f,
				c1.set(0.04f, 0.09f, 0.19f, 0.30f * a), c2.set(0.04f, 0.09f, 0.19f, 0f));

		vx0 = left + 2f * r + gap;
		vy0 = cy - r * 0.42f;
		vPxPerMetre = way / (BEHIND + AHEAD);

		drawWay(batch, a);
		drawSpeed(batch, left + r, cy, a);
		drawDistance(batch, vx0 + way + gap + r, cy, a);

		batch.setPackedColor(oldColor);
	}

	// --- the two rings ---------------------------------------------------------------

	private void drawSpeed(Batch batch, float cx, float cy, float a) {
		dial(batch, cx, cy, MathUtils.clamp(shownKmh / TOP_SPEED_KMH, 0f, 1f), accent, a);

		// three speed lines, flowing faster the faster the ride
		for (int i = 0; i < 3; i++) {
			final float flow = (time * (0.6f + 1.8f * fraction) + i * 0.33f) % 1f;
			final float y = cy + r * (0.66f - 0.12f * i);
			final float x = cx + r * (0.20f - 0.28f * flow) - r * 0.05f * i;
			pen.line(batch, x, y, x - r * 0.18f, y, r * 0.045f,
					c1.set(accent.r, accent.g, accent.b, MathUtils.sin(flow * MathUtils.PI) * a));
		}

		speedText.setLength(0);
		speedText.append(Math.max(0, Math.min(999, Math.round(shownKmh))));
		reading(batch, cx, cy, speedText, "KM/H", accent, a);
	}

	private void drawDistance(Batch batch, float cx, float cy, float a) {
		final float pop = 1f + 0.10f * flare * flare; // a little bounce for a milestone or a new best
		final Color tone = c2.set(0.55f, 0.88f, 1f, 1f);
		if (beaten)
			tone.set(GOLD);
		tone.lerp(GOLD, flare);
		stepTo.set(tone);
		final float old = r;
		r *= pop;
		if (flare > 0f)
			pen.glow(batch, cx, cy, r * (3f + 3f * (1f - flare)), r * (3f + 3f * (1f - flare)),
					c1.set(GOLD.r, GOLD.g, GOLD.b, 0.8f * flare * a));
		final Color ringTone = new Color(stepTo);
		dial(batch, cx, cy, Rules.milestoneProgress(meters), ringTone, a);
		flag(batch, cx - r * 0.1f, cy + r * 0.42f, r * 0.36f, ringTone, a);
		// the goal reads as "/500 M" under the distance
		reading(batch, cx, cy, distance, "/" + Rules.distanceLabel(Rules.nextDistanceMilestone(meters)), ringTone, a);
		r = old;
	}

	/** Dark glass disc with a thin track and the filled part running clockwise from the top. */
	private void dial(Batch batch, float cx, float cy, float part, Color tone, float a) {
		pen.dot(batch, cx, cy, r * 2.14f, c1.set(1f, 1f, 1f, 0.14f * a));
		pen.dot(batch, cx, cy, r * 2.08f, c1.set(0.06f, 0.11f, 0.22f, 0.52f * a));
		final float width = r * 0.11f, radius = r * 0.90f;
		ring(batch, cx, cy, radius, width * 0.45f, 1f, c1.set(1f, 1f, 1f, 0.18f * a), c1);
		if (part <= 0.004f)
			return;
		stepFrom.set(tone.r + (1f - tone.r) * 0.65f, tone.g + (1f - tone.g) * 0.65f, tone.b + (1f - tone.b) * 0.65f, a);
		final Color end = new Color(tone.r, tone.g, tone.b, a);
		ring(batch, cx, cy, radius, width, part, new Color(stepFrom), end);
		final float angle = 90f - 360f * part;
		final float tx = cx + radius * MathUtils.cosDeg(angle), ty = cy + radius * MathUtils.sinDeg(angle);
		pen.dot(batch, cx, cy + radius, width, stepFrom);
		pen.glow(batch, tx, ty, r * 0.75f, r * 0.75f, c1.set(tone.r, tone.g, tone.b, 0.9f * a));
		pen.dot(batch, tx, ty, width * 1.35f, c1.set(1f, 1f, 1f, a));
	}

	/** The big number of a dial with its small unit underneath. */
	private void reading(Batch batch, float cx, float cy, CharSequence value, String label, Color tone, float a) {
		float h = r * 0.62f;
		final float room = r * 1.40f;
		if (pen.width(value, h) > room)
			h *= room / pen.width(value, h);
		final float x = cx - pen.width(value, h) * 0.5f;
		final float y = cy - r * 0.18f - (h - r * 0.62f) * 0.5f;
		pen.text(batch, value, x + h * 0.05f, y - h * 0.07f, h, h * 0.17f, c1.set(INK.r, INK.g, INK.b, 0.6f * a));
		stepFrom.set(tone.r + (1f - tone.r) * 0.4f, tone.g + (1f - tone.g) * 0.4f, tone.b + (1f - tone.b) * 0.4f, a);
		pen.text(batch, value, x, y, h, h * 0.155f, c1.set(1f, 1f, 1f, a), stepFrom);
		float uh = r * 0.215f;
		if (pen.width(label, uh) > r * 1.25f)
			uh *= r * 1.25f / pen.width(label, uh);
		stepFrom.set(tone.r + (1f - tone.r) * 0.55f, tone.g + (1f - tone.g) * 0.55f, tone.b + (1f - tone.b) * 0.55f, a);
		pen.text(batch, label, cx - pen.width(label, uh) * 0.5f, cy - r * 0.54f, uh, uh * 0.21f, stepFrom);
	}

	/** Part of a circle, clockwise from the top, as one smooth band shading from {@code from} to {@code to}. */
	private void ring(Batch batch, float cx, float cy, float radius, float width, float part, Color from, Color to) {
		final Color a = new Color(from), b = new Color(to);
		final int steps = Math.max(2, (int) (72 * part));
		final float half = width * 0.5f;
		float c = 0f, s = 1f; // cos/sin of 90 degrees
		for (int i = 1; i <= steps; i++) {
			final float angle = 90f - 360f * part * i / steps;
			final float cn = MathUtils.cosDeg(angle), sn = MathUtils.sinDeg(angle);
			final Color p = new Color(a).lerp(b, (i - 1) / (float) steps);
			final Color q = new Color(a).lerp(b, i / (float) steps);
			pen.slice(batch, cx + c * radius, cy + s * radius, cx + cn * radius, cy + sn * radius,
					c * half, s * half, cn * half, sn * half, p, q);
			c = cn;
			s = sn;
		}
	}

	// --- scout view ------------------------------------------------------------------

	private float viewX(float metresAhead) {
		return vx0 + (metresAhead + BEHIND) * vPxPerMetre;
	}

	/** Heights are squeezed and limited, so the view stays inside the height of the row. */
	private float viewY(float metresAbove) {
		return vy0 + MathUtils.clamp(metresAbove * vPxPerMetre * 0.5f, -r * 0.55f, r * 0.45f);
	}

	/** Fades the view out at both ends. */
	private float edge(float metresAhead) {
		return MathUtils.clamp(Math.min(metresAhead + BEHIND, AHEAD - metresAhead) / 9f + 0.05f, 0f, 1f);
	}

	private void drawWay(Batch batch, float a) {
		// the real terrain: snow under a line, the ridden part in the speed colour, nothing over canyons
		for (int i = 0; i + 1 < SAMPLES; i++) {
			final float m = i - BEHIND;
			if (!solid[i] || !solid[i + 1])
				continue;
			final float x1 = viewX(m), x2 = viewX(m + 1), y1 = viewY(ground[i]), y2 = viewY(ground[i + 1]);
			final float fade = edge(m + 0.5f);
			pen.ground(batch, x1, y1, x2, y2, r * 0.45f, c1.set(1f, 1f, 1f, 0.40f * fade * a),
					c2.set(0.80f, 0.90f, 1f, 0f));
			if (m < 0)
				c1.set(accent.r, accent.g, accent.b, fade * a);
			else
				c1.set(1f, 1f, 1f, fade * a);
			pen.line(batch, x1, y1, x2, y2, r * 0.07f, c1);
		}
		drawDangers(batch, a);
		drawItems(batch, a);
		drawGoals(batch, a);
		drawRider(batch, a);
	}

	/** Mark the next canyon ahead: its two broken edges and a warning over it. */
	private void drawDangers(Batch batch, float a) {
		for (int i = BEHIND + 1; i + 1 < SAMPLES; i++) {
			if (!solid[i - 1] || solid[i])
				continue;
			int end = i;
			while (end + 1 < SAMPLES && !solid[end])
				end++;
			final float lipY = viewY(ground[i - 1]);
			final float x1 = viewX(i - 1 - BEHIND), x2 = viewX(end - BEHIND);
			final float farY = solid[end] ? viewY(ground[end]) : lipY - r * 0.4f;
			c1.set(DANGER.r, DANGER.g, DANGER.b, a);
			pen.line(batch, x1, lipY, x1, lipY - r * 0.28f, r * 0.08f, c1);
			if (solid[end])
				pen.line(batch, x2, farY, x2, farY - r * 0.28f, r * 0.08f, c1);
			warning(batch, (x1 + x2) * 0.5f, Math.max(lipY, farY) + r * 0.45f, a);
			return; // one canyon warning at a time keeps the view calm
		}
	}

	private void drawItems(Batch batch, float a) {
		boolean rockWarned = false;
		for (int i = 0; i < items; i++) {
			final float x = viewX(itemX[i]), y = viewY(itemY[i]), fade = edge(itemX[i]) * a;
			if (itemKind[i] == ROCK) {
				pen.dot(batch, x, y + r * 0.11f, r * 0.24f, c1.set(INK.r, INK.g, INK.b, fade));
				pen.dot(batch, x + r * 0.11f, y + r * 0.06f, r * 0.15f, c1);
				pen.dot(batch, x - r * 0.01f, y + r * 0.18f, r * 0.10f, c1.set(1f, 1f, 1f, 0.9f * fade));
				if (!rockWarned && itemX[i] > 1f) {
					warning(batch, x, y + r * 0.6f, a);
					rockWarned = true;
				}
			} else if (itemKind[i] == COIN) {
				batch.setColor(1f, 1f, 1f, fade);
				batch.draw(CoinArt.region(), x - r * 0.11f, y + r * 0.03f, r * 0.22f, r * 0.22f);
			} else if (itemKind[i] == GEM) {
				batch.setColor(1f, 1f, 1f, fade);
				batch.draw(CoinArt.region(ardash.lato.meta.Rules.COIN_ICE), x - r * 0.15f, y + r * 0.01f, r * 0.30f, r * 0.30f);
			} else {
				pen.glow(batch, x, y + r * 0.22f, r * 0.65f, r * 0.65f, c1.set(0.35f, 0.9f, 1f, fade));
				pen.dot(batch, x, y + r * 0.22f, r * 0.17f, c1.set(1f, 1f, 1f, fade));
			}
		}
	}

	/** A pulsing coral badge with an exclamation mark. */
	private void warning(Batch batch, float x, float y, float a) {
		final float pulse = 0.5f + 0.5f * MathUtils.sin(time * 9f);
		pen.glow(batch, x, y, r * (0.85f + 0.35f * pulse), r * (0.85f + 0.35f * pulse),
				c2.set(DANGER.r, DANGER.g, DANGER.b, 0.8f * a));
		pen.dot(batch, x, y, r * 0.38f, c2.set(DANGER.r, DANGER.g, DANGER.b, a));
		pen.line(batch, x, y + r * 0.09f, x, y - r * 0.01f, r * 0.065f, c2.set(1f, 1f, 1f, a));
		pen.dot(batch, x, y - r * 0.10f, r * 0.07f, c2);
	}

	/** The flags on the way: the next milestone (white) and the personal best (gold, with a light). */
	private void drawGoals(Batch batch, float a) {
		final int ahead = Rules.nextDistanceMilestone(meters) - meters;
		if (ahead <= AHEAD)
			plant(batch, ahead, c2.set(1f, 1f, 1f, 1f), a);
		final int toBest = best - meters;
		if (best > 0 && toBest > 0 && toBest <= AHEAD) {
			final float x = viewX(toBest);
			pen.glow(batch, x, vy0 + r * 0.45f, r * 1.1f, r * 1.4f, c1.set(GOLD.r, GOLD.g, GOLD.b, 0.8f * a));
			plant(batch, toBest, GOLD, a);
		}
	}

	private void plant(Batch batch, int metresAhead, Color cloth, float a) {
		final int i = BEHIND + metresAhead;
		flag(batch, viewX(metresAhead), solid[i] ? viewY(ground[i]) : vy0, r * 0.62f, new Color(cloth), a);
	}

	/** A flag of the given height whose pole stands on x/y. */
	private void flag(Batch batch, float x, float y, float height, Color cloth, float a) {
		final float top = y + height;
		pen.line(batch, x, y, x, top, height * 0.10f, c1.set(1f, 1f, 1f, a));
		final float wave = MathUtils.sin(time * 5f) * height * 0.07f;
		c1.set(cloth.r, cloth.g, cloth.b, a);
		final float tipX = x + height * 0.66f, tipY = top - height * 0.2f + wave;
		pen.triangle(batch, x, top, x, top - height * 0.42f, tipX, tipY, c1);
		pen.line(batch, x, top, tipX, tipY, height * 0.05f, c1);              // soften the two slanted edges
		pen.line(batch, x, top - height * 0.42f, tipX, tipY, height * 0.05f, c1);
	}

	/** The game's own rider on the way: leaning with the slope, hopping, scarf and snow streaming. */
	private void drawRider(Batch batch, float a) {
		if (rider == null)
			return;
		final float rise = viewY(ground[BEHIND + 2]) - viewY(ground[BEHIND - 2]);
		final float angle = (solid[BEHIND + 2] ? MathUtils.atan2(rise, 4f * vPxPerMetre) * MathUtils.radiansToDegrees
				: 0f) + 9f * air;
		final float x = viewX(0f);
		final float base = viewY(ground[BEHIND]) + r * 0.28f * air;
		final float size = r * 1.22f;

		// light behind the rider, so it reads against any sky
		pen.glow(batch, x, base + size * 0.45f, size * 1.2f, size * 1.2f, c1.set(1f, 1f, 1f, 0.5f * a));

		// where the neck is in each pose (fraction of the sprite, from its bottom centre)
		float neckX = 0.03f, neckY = 0.52f;
		if (rider instanceof AtlasRegion) {
			final String name = ((AtlasRegion) rider).name;
			if (name.endsWith("duck"))
				neckY = 0.40f;
			else if (name.endsWith("jump"))
				neckY = 0.70f;
		}
		final float cos = MathUtils.cosDeg(angle), sin = MathUtils.sinDeg(angle);
		scarf(batch, x + (neckX * cos - neckY * sin) * size, base + (neckX * sin + neckY * cos) * size, size, a);

		// snow thrown up behind the board, more of it the faster the ride
		for (int i = 0; i < 8; i++) {
			final float life = (time * 2.2f + i * 0.127f) % 1f;
			final float sx = x - size * 0.32f - life * r * (0.6f + 1.0f * fraction);
			final float sy = base + r * (0.03f + (i % 3) * 0.10f * MathUtils.sin(life * MathUtils.PI));
			c1.set(1f, 1f, 1f, (1f - life) * (0.35f + 0.65f * fraction) * (1f - air) * a);
			pen.dot(batch, sx, sy, r * (0.13f - 0.07f * life), c1);
		}

		batch.setColor(1f, 1f, 1f, a);
		batch.draw(rider, x - size * 0.5f, base - size * 0.02f, size * 0.5f, 0f, size, size, 1f, 1f, angle);
	}

	/** The scarf in the speed colour: short and hanging when slow, long and fluttering when fast. */
	private void scarf(Batch batch, float x0, float y0, float size, float a) {
		final float length = size * (0.45f + 0.95f * fraction);
		final float droop = size * 0.30f * (1f - fraction);
		final float amp = size * (0.05f + 0.05f * fraction);
		float px = x0, py = y0;
		float pwx = 0f, pwy = size * 0.055f;
		c1.set(accent.r, accent.g, accent.b, a);
		for (int i = 1; i <= SCARF_SEGMENTS; i++) {
			final float t = i / (float) SCARF_SEGMENTS;
			final float x = x0 - length * t;
			final float y = y0 + amp * t * MathUtils.sin(t * 8f - phase) - droop * t * t;
			final float dx = x - px, dy = y - py;
			final float len = Math.max(0.001f, (float) Math.sqrt(dx * dx + dy * dy));
			final float half = size * (0.055f + 0.035f * t);
			final float wx = dy / len * half, wy = -dx / len * half;
			pen.slice(batch, px, py, x, y, pwx, pwy, wx, wy, c1, c1);
			px = x;
			py = y;
			pwx = wx;
			pwy = wy;
		}
	}
}
