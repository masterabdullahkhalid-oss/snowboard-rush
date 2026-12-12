/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.meta;

import java.util.Locale;
import java.util.Random;

/**
 * The game's pure rules and numbers: formatting, milestones, multipliers, grades, daily-mission picks.
 * <p>
 * <b>No libGDX imports here.</b> {@code logic-test/LogicProbe.java} compiles this file with plain
 * {@code javac} and checks it without starting the game, so anything that needs {@code Gdx} belongs in
 * the caller.
 */
public final class Rules {

	// --- speed + distance ----------------------------------------------------------
	/** Metres per second → kilometres per hour. */
	public static float toKmh(float metersPerSecond) {
		return metersPerSecond * 3.6f;
	}

	/** Metres up to 999 m, then kilometres with two decimals. */
	public static String formatDistance(int meters) {
		return meters >= 1000 ? String.format(Locale.US, "%.2f km", meters / 1000f) : (meters + "m");
	}

	/** Max and time-weighted average speed of one run, fed with the real live speed. */
	public static final class SpeedStats {
		private float maxKmh;
		private float sumKmh;
		private float time;

		public void reset() {
			maxKmh = 0f;
			sumKmh = 0f;
			time = 0f;
		}

		public void sample(float metersPerSecond, float delta) {
			if (delta <= 0f)
				return;
			final float kmh = toKmh(metersPerSecond);
			if (kmh > maxKmh)
				maxKmh = kmh;
			sumKmh += kmh * delta;
			time += delta;
		}

		public int maxKmh() {
			return Math.round(maxKmh);
		}

		/** 0 before any sample. */
		public int averageKmh() {
			return time > 0f ? Math.round(sumKmh / time) : 0;
		}
	}

	// --- speed colour --------------------------------------------------------------
	/** Gauge colour stops: speed in km/h and the 0xRRGGBB colour at that speed. */
	private static final float[] SPEED_STOPS = { 35f, 55f, 75f, 95f };
	private static final int[] SPEED_COLORS = { 0x55e0ff, 0x6bf0a0, 0xffc94d, 0xff6b4a };

	/** 0xRRGGBB for a speed: cyan (slow) → green → amber → coral (near top speed), blended smoothly. */
	public static int speedColor(float kmh) {
		if (kmh <= SPEED_STOPS[0])
			return SPEED_COLORS[0];
		for (int i = 1; i < SPEED_STOPS.length; i++) {
			if (kmh <= SPEED_STOPS[i])
				return blend(SPEED_COLORS[i - 1], SPEED_COLORS[i],
						(kmh - SPEED_STOPS[i - 1]) / (SPEED_STOPS[i] - SPEED_STOPS[i - 1]));
		}
		return SPEED_COLORS[SPEED_COLORS.length - 1];
	}

	private static int blend(int from, int to, float t) {
		int out = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			final int a = (from >> shift) & 0xff;
			final int b = (to >> shift) & 0xff;
			out |= Math.round(a + (b - a) * t) << shift;
		}
		return out;
	}

	// --- milestones ----------------------------------------------------------------
	private static final int[] COIN_MILESTONES = { 50, 100, 250, 500, 1000, 2000, 5000, 10000 };
	private static final int[] DISTANCE_MILESTONES = { 500, 1000, 2000, 3000, 5000, 7500, 10000, 15000, 20000 };

	/** Highest coin milestone reached by {@code coins}, or 0 if none yet. */
	public static int coinMilestone(int coins) {
		return highestReached(coins, COIN_MILESTONES);
	}

	/** Highest distance milestone reached by {@code meters}, or 0 if none yet. */
	/** Coins for reaching this distance milestone in a run. */
	public static int milestoneCoins(int metres) {
		return metres == 1000 ? 20 : metres == 2000 ? 30 : metres == 5000 ? 50 : metres == 10000 ? 100
				: metres == 20000 ? 200 : 0;
	}

	/** Stars for reaching this distance milestone in a run. */
	public static int milestoneStars(int metres) {
		return metres == 5000 ? 1 : metres == 10000 ? 2 : metres == 20000 ? 5 : 0;
	}

	public static int distanceMilestone(int meters) {
		return highestReached(meters, DISTANCE_MILESTONES);
	}

	private static int highestReached(int value, int[] ascending) {
		int m = 0;
		for (int t : ascending) {
			if (value >= t)
				m = t;
			else
				break;
		}
		return m;
	}

	/** The milestone ahead of {@code meters}; beyond the last listed one, every further 5 km. */
	public static int nextDistanceMilestone(int meters) {
		for (int t : DISTANCE_MILESTONES) {
			if (t > meters)
				return t;
		}
		return (meters / 5000 + 1) * 5000;
	}

	/** 0..1 of the way from the milestone behind to the one ahead. */
	public static float milestoneProgress(int meters) {
		final int next = nextDistanceMilestone(meters);
		int from = distanceMilestone(meters);
		if (meters >= DISTANCE_MILESTONES[DISTANCE_MILESTONES.length - 1])
			from = next - 5000;
		return Math.max(0f, Math.min(1f, (meters - from) / (float) (next - from)));
	}

	/** Distance as the ride display writes it: "640 M", "1.23 KM". Whole kilometres drop the decimals. */
	public static String distanceLabel(int meters) {
		if (meters >= 1000 && meters % 1000 == 0)
			return (meters / 1000) + " KM";
		if (meters >= 1000)
			return String.format(Locale.US, "%.2f KM", meters / 1000f);
		return meters + " M";
	}

	// --- coins, combo, grade -------------------------------------------------------
	public static final int COMBO_CAP = 30; // M2: extended to x30 for high-skill runs

	/** Combo chain length after one more scored trick. */
	public static int nextCombo(int comboCount) {
		return Math.min(COMBO_CAP, comboCount + 1);
	}

	public static int comboMultiplier(int comboCount) {
		return Math.max(1, comboCount);
	}

	/** Coins per pickup: frenzy ×2 and coin-doubler ×2 stack to ×4. */
	public static int coinValue(boolean frenzy, boolean doubler) {
		return (frenzy ? 2 : 1) * (doubler ? 2 : 1);
	}

	/** The three coins: gold snow coin, ice crystal (over rocks and arcs), aurora star (over canyons). */
	public static final int COIN_GOLD = 0, COIN_ICE = 1, COIN_AURORA = 2;

	/** What a coin of this kind adds to the counter, before frenzy and doubler. */
	public static int coinWorth(int kind) {
		return kind == COIN_AURORA ? 10 : kind == COIN_ICE ? 5 : 1;
	}

	/** Rising pickup pitch for quick consecutive coins (streak is capped at {@link #MAX_COIN_STREAK}). */
	public static float coinPitch(int streak) {
		return 1.0f + streak * 0.06f;
	}

	public static final int MAX_COIN_STREAK = 14;

	/** 1..3 grade of a finished run from distance and trick score. */
	public static int runGrade(int distance, int runScore) {
		final int combined = distance + runScore / 5;
		if (combined >= 1500)
			return 3;
		if (combined >= 600)
			return 2;
		return 1;
	}

	// --- lifetime rank tiers (by best distance) -------------------------------------
	/** Rank names, lowest to highest; a player's rank is the highest floor their best distance clears. */
	public static final String[] RANK_NAMES = { "Rookie", "Trailblazer", "Explorer", "Alpinist", "Ranger",
			"Summiteer", "Legend" };
	/** Best distance (m) each rank in {@link #RANK_NAMES} needs. */
	public static final int[] RANK_FLOOR = { 0, 500, 1500, 3000, 6000, 10000, 20000 };

	/** Index into {@link #RANK_NAMES} for a best distance. */
	public static int rankTier(int bestDistance) {
		int tier = 0;
		for (int i = 0; i < RANK_FLOOR.length; i++)
			if (bestDistance >= RANK_FLOOR[i])
				tier = i;
		return tier;
	}

	// --- tricks and landing ---------------------------------------------------------
	/** A flip counts when the board is back within this many degrees of a full turn. */
	private static final float SPIN_TOLERANCE = 50f;
	/** Landing this close to the slope's angle (degrees) is perfect. */
	public static final float PERFECT_ANGLE = 12f;
	public static final int PERFECT_BONUS = 50;
	/** Landing within this many degrees is "good" (not perfect, but no special message). */
	public static final float GOOD_ANGLE = 28f;

	// --- grab tricks (C2) ----------------------------------------------------------
	/** Points for each grab type (Nose / Indy / Method). */
	public static final int GRAB_NOSE_POINTS   = 50;
	public static final int GRAB_INDY_POINTS   = 70;
	public static final int GRAB_METHOD_POINTS = 90;
	/** Time-in-air thresholds (seconds) for grab classification: early=Nose, mid=Indy, late=Method. */
	public static final float GRAB_NOSE_MAX = 0.35f;
	public static final float GRAB_INDY_MAX = 0.75f;
	/** Minimum air-time before a grab is credited (avoids hair-trigger grabs on tiny hops). */
	public static final float GRAB_MIN_AIR = 0.15f;

	/** Classify a grab by time already spent in the air; returns null if too early to grab. */
	public static String grabType(float timeInAir) {
		if (timeInAir < GRAB_MIN_AIR) return null;
		if (timeInAir < GRAB_NOSE_MAX) return "NOSE";
		if (timeInAir < GRAB_INDY_MAX) return "INDY";
		return "METHOD";
	}
	public static int grabPoints(String type) {
		if ("NOSE".equals(type)) return GRAB_NOSE_POINTS;
		if ("INDY".equals(type)) return GRAB_INDY_POINTS;
		return GRAB_METHOD_POINTS;
	}

	/** Full flips in a landed jump; 320 degrees of rotation that lands upright is one flip. */
	public static int spinCount(float airSpinDegrees) {
		return (int) ((airSpinDegrees + SPIN_TOLERANCE) / 360f);
	}

	/** 360 = 100, 720 = 300, 1080 = 600, every further turn another 400. */
	public static int spinPoints(int spins) {
		if (spins <= 0)
			return 0;
		if (spins == 1)
			return 100;
		if (spins == 2)
			return 300;
		return 600 + (spins - 3) * 400;
	}

	public static String spinName(int spins) {
		return "BACKFLIP " + (spins * 360);
	}

	/** Smallest difference between two angles, 0..180. */
	public static float angleDifference(float a, float b) {
		final float d = Math.abs(a - b) % 360f;
		return d > 180f ? 360f - d : d;
	}

	public static boolean isPerfectLanding(float boardAngle, float slopeAngle) {
		return angleDifference(boardAngle, slopeAngle) <= PERFECT_ANGLE;
	}

	// --- daily missions ------------------------------------------------------------
	/** Target choices, in mission-type order: distance (m), coins, tricks. */
	private static final int[][] MISSION_TARGETS = { { 500, 800, 1200 }, { 20, 35, 50 }, { 3, 5, 8 } };

	/** The three targets of a given day (index = mission type); the same day always gives the same three. */
	public static int[] missionTargets(long epochDay) {
		final Random r = new Random(epochDay * 2654435761L);
		final int[] out = new int[MISSION_TARGETS.length];
		for (int i = 0; i < out.length; i++)
			out[i] = MISSION_TARGETS[i][r.nextInt(MISSION_TARGETS[i].length)];
		return out;
	}

	private Rules() {
	}
}
