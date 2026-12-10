package ardash.lato.utils;

import java.util.HashSet;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

import ardash.lato.screens.GameScreen;

/**
 * Lightweight, offline achievements: one-off milestones that unlock during play and show a
 * toast, persisted in {@link Preferences}. No external service (that is the leaderboard, Phase 7).
 *
 * <p>Unlocked ids are cached in memory so the per-frame checks don't hit disk; the first unlock
 * of a session loads the persisted set, and each new unlock is flushed immediately.
 */
public final class Achievements {

	private static final String PREFS = "lato_ach";
	/** Every badge: its id, its name and how it is earned. */
	public static final String[][] BADGES = {
			{ "dist500", "500 m rider", "Ride 500 m" },
			{ "dist2000", "2 km rider", "Ride 2 km" },
			{ "dist5000", "5 km legend", "Ride 5 km" },
			{ "coins25", "Collector", "25 coins in a run" },
			{ "coins75", "Treasurer", "75 coins in a run" },
			{ "firstSpin", "First spin", "Land a spin" },
			{ "firstBigAir", "Big air", "Long air time" },
			{ "runs10", "Regular", "10 runs" },
			{ "runs50", "Devoted", "50 runs" },
			{ "totalDist10k", "Globetrotter", "10 km total" },
			{ "totalDist50k", "Voyager", "50 km total" },
			{ "tricks50", "Acrobat", "50 tricks" },
			{ "perfect25", "Flawless", "25 perfects" },
			{ "chests10", "Chest hunter", "10 chests" } };
	private static Set<String> unlocked; // in-memory cache of unlocked ids

	private static Set<String> set() {
		if (unlocked == null) {
			unlocked = new HashSet<>();
			final Preferences p = Gdx.app.getPreferences(PREFS);
			for (String key : p.get().keySet()) {
				if (p.getBoolean(key, false))
					unlocked.add(key);
			}
		}
		return unlocked;
	}

	public static boolean isUnlocked(String id) {
		return set().contains(id);
	}

	/** Unlock {@code id} (if new) and toast {@code label}. Returns true if it was newly unlocked. */
	private static boolean unlock(String id, String label, GameScreen screen) {
		if (set().contains(id))
			return false;
		set().add(id);
		final Preferences p = Gdx.app.getPreferences(PREFS);
		p.putBoolean(id, true);
		p.flush();
		if (screen != null) {
			try {
				screen.gm.getWallet().earnStars(1);
				screen.showTrickPopup("Badge: " + label + "  +1 star");
			} catch (RuntimeException ignored) {
				// toast is best-effort; the unlock is already persisted
			}
		}
		return true;
	}

	// --- event hooks (cheap: short-circuit on the cached set) -------------------------
	/** Distance milestones, checked while riding. */
	public static void onDistance(int meters, GameScreen screen) {
		if (meters >= 500  && !set().contains("dist500"))  unlock("dist500",  "500 m rider",  screen);
		if (meters >= 2000 && !set().contains("dist2000")) unlock("dist2000", "2 km rider",   screen);
		if (meters >= 5000 && !set().contains("dist5000")) unlock("dist5000", "5 km legend",  screen);
	}

	/** Coins collected in the current run. */
	public static void onRunCoins(int coins, GameScreen screen) {
		if (coins >= 25 && !set().contains("coins25")) unlock("coins25", "25 coins in a run", screen);
		if (coins >= 75 && !set().contains("coins75")) unlock("coins75", "75 coins in a run", screen);
	}

	/** A landed trick (label from {@link ardash.lato.GameManager#addTrickScore}). */
	public static void onTrick(String label, GameScreen screen) {
		if (label == null)
			return;
		if (label.contains("FLIP")) {
			if (!set().contains("firstSpin")) unlock("firstSpin", "First spin!", screen);
		}
		if (label.contains("BIG AIR") && !set().contains("firstBigAir")) {
			unlock("firstBigAir", "First big air!", screen);
		}
	}

	/** Lifetime milestones, checked once at the end of each run (values are the running totals). */
	public static void onLifetime(long runs, long distance, long tricks, long perfect, long chests, GameScreen screen) {
		if (runs >= 10        && !set().contains("runs10"))       unlock("runs10",       "Regular",      screen);
		if (runs >= 50        && !set().contains("runs50"))       unlock("runs50",       "Devoted",      screen);
		if (distance >= 10000 && !set().contains("totalDist10k")) unlock("totalDist10k", "Globetrotter", screen);
		if (distance >= 50000 && !set().contains("totalDist50k")) unlock("totalDist50k", "Voyager",      screen);
		if (tricks >= 50      && !set().contains("tricks50"))     unlock("tricks50",     "Acrobat",      screen);
		if (perfect >= 25     && !set().contains("perfect25"))    unlock("perfect25",    "Flawless",     screen);
		if (chests >= 10      && !set().contains("chests10"))     unlock("chests10",     "Chest hunter", screen);
	}

	private Achievements() {}
}
