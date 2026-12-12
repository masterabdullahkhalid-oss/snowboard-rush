/*******************************************************************************
 * Copyright (C) 2020-2023 Andreas Redmer <ar-lato@abga.be>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/
package ardash.lato.utils;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

import ardash.lato.meta.Rules;

/**
 * Three daily missions that refresh each calendar day, backed by {@link Preferences}.
 * <p>
 * Missions are chosen deterministically from the day number (so the same three show all day and
 * survive restarts) and their progress accumulates across every run of the day. Completing one
 * awards bonus coins. Entirely self-contained — the game feeds finished-run totals via
 * {@link #onRunEnd(int, int, int)} and reads the display rows via {@link #lines()}.
 */
public final class Missions {

	private static final String PREFS = "lato_missions";

	/** The kinds of goal a daily mission can set. */
	public enum Type {
		DISTANCE("Travel %d m in one run"),
		COINS("Collect %d coins in one run"),
		TRICKS("Land %d tricks in one run"),
		PERFECT("Land %d perfect landings in one run"),
		GRABS("Perform %d grabs in one run"),
		COMBO("Reach a x%d combo"),
		NEAR_MISS("Have %d near misses in one run");
		final String template;
		Type(String t) { this.template = t; }
	}

	/** Bonus coins awarded for completing a mission. */
	public static final int REWARD_COINS = 50;
	/** How many missions to give based on login streak (capped at MAX_MISSIONS). */
	public static final int MAX_MISSIONS = 7;
	public static int missionCount() {
		final int streak = LoginStreak.getStreak();
		if (streak >= 7) return 7;
		if (streak >= 5) return 5;
		if (streak >= 3) return 4;
		return 3;
	}

	public static final class Mission {
		public final Type type;
		public final int target;
		public int progress;
		public boolean done;
		Mission(Type type, int target) { this.type = type; this.target = target; }
		public String describe() { return String.format(type.template, target); }
	}

	private static Mission[] today;   // cached for the session
	private static long cachedDay = -1;

	private static Preferences prefs() { return Gdx.app.getPreferences(PREFS); }

	/** Current day number (local), used as the mission seed and refresh key. */
	private static long epochDay() {
		return System.currentTimeMillis() / 86_400_000L;
	}

	/** True until today's (freshly rolled) missions have been opened once — drives the menu's "new" dot. */
	public static boolean isNewToday() {
		return prefs().getLong("seenDay", -1L) != epochDay();
	}

	/** Mark today's missions as seen, clearing the "new" dot until the day rolls over again. */
	public static void markSeenToday() {
		final Preferences p = prefs();
		p.putLong("seenDay", epochDay());
		p.flush();
	}

	/** The three missions for today, loading or (re)generating them as the day rolls over. */
	public static Mission[] todays() {
		final long day = epochDay();
		if (today != null && cachedDay == day)
			return today;
		final Preferences p = prefs();
		if (p.getLong("day", -1L) != day) {
			generate(day);          // new day → fresh missions, zeroed progress
		} else {
			load();                 // same day → restore saved progress
		}
		cachedDay = day;
		return today;
	}

	private static void generate(long day) {
		final int n = missionCount();
		final Random r = new Random(day * 1234567891L);
		final Type[] all = Type.values();
		// pick n distinct types in a seeded order
		final int[] indices = new int[all.length];
		for (int i = 0; i < all.length; i++) indices[i] = i;
		for (int i = all.length - 1; i > 0; i--) {
			final int j = r.nextInt(i + 1);
			final int tmp = indices[i]; indices[i] = indices[j]; indices[j] = tmp;
		}
		today = new Mission[n];
		for (int i = 0; i < n; i++)
			today[i] = new Mission(all[indices[i]], targetFor(all[indices[i]], r));
		cachedDay = day;
		save(day);
	}

	private static int targetFor(Type t, Random r) {
		switch (t) {
			case DISTANCE: { final int[] v = {500, 800, 1200}; return v[r.nextInt(v.length)]; }
			case COINS:    { final int[] v = {20, 35, 50};     return v[r.nextInt(v.length)]; }
			case TRICKS:   { final int[] v = {3, 5, 8};        return v[r.nextInt(v.length)]; }
			case PERFECT:  { final int[] v = {2, 3, 5};        return v[r.nextInt(v.length)]; }
			case GRABS:    { final int[] v = {3, 5, 8};        return v[r.nextInt(v.length)]; }
			case COMBO:    { final int[] v = {5, 10, 15};      return v[r.nextInt(v.length)]; }
			case NEAR_MISS:{ final int[] v = {2, 3, 5};        return v[r.nextInt(v.length)]; }
			default:       return 5;
		}
	}

	private static void load() {
		final Preferences p = prefs();
		final int n = p.getInteger("count", 3);
		today = new Mission[n];
		for (int i = 0; i < n; i++) {
			final Type t = Type.values()[p.getInteger("m" + i + ".type", i % Type.values().length)];
			final Mission m = new Mission(t, p.getInteger("m" + i + ".target", 0));
			m.progress = p.getInteger("m" + i + ".prog", 0);
			m.done = p.getBoolean("m" + i + ".done", false);
			today[i] = m;
		}
	}

	private static void save(long day) {
		final Preferences p = prefs();
		p.putLong("day", day);
		p.putInteger("count", today.length);
		for (int i = 0; i < today.length; i++) {
			final Mission m = today[i];
			p.putInteger("m" + i + ".type", m.type.ordinal());
			p.putInteger("m" + i + ".target", m.target);
			p.putInteger("m" + i + ".prog", m.progress);
			p.putBoolean("m" + i + ".done", m.done);
		}
		p.flush();
	}

	/**
	 * Feed one finished run's totals; mission progress takes the best single-run value seen today.
	 * @return total bonus coins newly earned (for the caller to add to the coin bank).
	 */
	public static int onRunEnd(int distance, int coins, int tricks) {
		return onRunEnd(distance, coins, tricks, 0, 0, 0, 0);
	}

	public static int onRunEnd(int distance, int coins, int tricks, int perfect, int grabs, int bestCombo, int nearMiss) {
		final Mission[] ms = todays();
		int reward = 0;
		for (Mission m : ms) {
			if (m.done) continue;
			final int v = valueFor(m.type, distance, coins, tricks, perfect, grabs, bestCombo, nearMiss);
			if (v > m.progress) m.progress = Math.min(v, m.target);
			if (m.progress >= m.target) {
				m.done = true;
				reward += REWARD_COINS;
			}
		}
		save(epochDay());
		return reward;
	}

	private static int valueFor(Type t, int distance, int coins, int tricks,
			int perfect, int grabs, int bestCombo, int nearMiss) {
		switch (t) {
			case DISTANCE:  return distance;
			case COINS:     return coins;
			case TRICKS:    return tricks;
			case PERFECT:   return perfect;
			case GRABS:     return grabs;
			case COMBO:     return bestCombo;
			case NEAR_MISS: return nearMiss;
			default:        return 0;
		}
	}

	/** True if the player has not yet completed a run today — for the first-run bonus. */
	public static boolean isFirstRunToday() {
		return prefs().getLong("firstRunDay", -1L) != epochDay();
	}

	/** Record that a run was completed today (call once per run on run-end). */
	public static void recordRunToday() {
		final Preferences p = prefs();
		if (p.getLong("firstRunDay", -1L) != epochDay()) {
			p.putLong("firstRunDay", epochDay());
			p.flush();
		}
	}

	public static boolean allDone() {
		for (Mission m : todays())
			if (!m.done)
				return false;
		return true;
	}

	/** Display rows for the game-over screen, e.g. "Travel 800 m in one run  (640/800)" or "… ✓". */
	public static String[] lines() {
		final Mission[] ms = todays();
		final String[] out = new String[ms.length];
		for (int i = 0; i < ms.length; i++) {
			final Mission m = ms[i];
			out[i] = m.done ? (m.describe() + "  [DONE]")
					: (m.describe() + "  (" + m.progress + "/" + m.target + ")");
		}
		return out;
	}

	private Missions() {}
}
