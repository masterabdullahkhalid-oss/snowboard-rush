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

import java.util.HashMap;
import java.util.Map;

/**
 * Platform-independent analytics facade (same pattern as {@link ScreenshotUtil}).
 * <p>
 * Core/game code logs gameplay events here (run length, crash cause, coins, ad opt-in, …) for later
 * balancing. Each platform installs a {@link Tracker} that forwards the events to its backend
 * (Firebase on Android); desktop installs nothing, so every call is a safe no-op. All params are
 * primitives/Strings so no backend types leak into the core module, and every call is wrapped so a
 * misbehaving backend can never crash or stall the game.
 */
public final class Analytics {

	/** Installed by each platform to forward events; left null on platforms without analytics. */
	public interface Tracker {
		/** Log a named event with optional string/number parameters (may be empty, never null). */
		void log(String event, Map<String, Object> params);
	}

	private static Tracker tracker;

	/** Install the platform tracker (call once at startup, e.g. from the Android launcher). */
	public static void setTracker(Tracker t) {
		tracker = t;
	}

	/** Log a bare event with no parameters. */
	public static void log(String event) {
		log(event, null);
	}

	/** Log an event with parameters; silently ignored when no tracker is installed (e.g. desktop). */
	public static void log(String event, Map<String, Object> params) {
		if (tracker == null || event == null)
			return;
		try {
			tracker.log(event, params == null ? new HashMap<String, Object>() : params);
		} catch (Throwable ignored) {
			// analytics must never affect gameplay — swallow any backend error
		}
	}

	// --- convenience builders for the game's standard events ---------------------------

	/** A run has ended: distance (m), coins collected, trick score, run grade, and whether it was a new best. */
	public static void runEnd(int distance, int coins, int score, int grade, boolean newBest) {
		final Map<String, Object> p = new HashMap<String, Object>();
		p.put("distance", distance);
		p.put("coins", coins);
		p.put("score", score);
		p.put("grade", grade);
		p.put("new_best", newBest ? 1 : 0);
		log("run_end", p);
	}

	/** The performer crashed: {@code cause} is a short reason key (e.g. "stone", "canyon", "abyss"). */
	public static void crash(String cause, int distance) {
		final Map<String, Object> p = new HashMap<String, Object>();
		p.put("cause", cause == null ? "unknown" : cause);
		p.put("distance", distance);
		log("crash", p);
	}

	// P10 — funnel events

	/** App session began (called once per LatoGame.create()). */
	public static void sessionStart() {
		log("session_start");
	}

	/** A run began. dailyRun = seeded daily challenge. */
	public static void runStart(boolean dailyRun) {
		final Map<String, Object> p = new HashMap<String, Object>();
		p.put("daily", dailyRun ? 1 : 0);
		log("run_start", p);
	}

	/** Player was offered a free revive. */
	public static void reviveOffered() {
		log("revive_offered");
	}

	/** Player accepted (true) or declined (false) the revive. */
	public static void reviveDecision(boolean accepted) {
		final Map<String, Object> p = new HashMap<String, Object>();
		p.put("accepted", accepted ? 1 : 0);
		log("revive_decision", p);
	}

	/** Player opened the Garage shop. */
	public static void shopOpened() {
		log("shop_opened");
	}

	/** Player claimed the daily gift on day index d. */
	public static void dailyClaimed(int day) {
		final Map<String, Object> p = new HashMap<String, Object>();
		p.put("day", day);
		log("daily_claimed", p);
	}

	/** All missions complete for the week. */
	public static void missionsComplete() {
		log("missions_complete");
	}

	private Analytics() {}
}
