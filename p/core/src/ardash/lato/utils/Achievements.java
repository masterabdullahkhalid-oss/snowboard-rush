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
			// --- distance ---
			{ "dist500",    "500 m rider",    "Ride 500 m in one run" },
			{ "dist2000",   "2 km rider",     "Ride 2 km in one run" },
			{ "dist5000",   "5 km legend",    "Ride 5 km in one run" },
			{ "dist10k",    "10 km deity",    "Ride 10 km in one run" },
			// --- coins ---
			{ "coins25",    "Collector",      "25 coins in a run" },
			{ "coins75",    "Treasurer",      "75 coins in a run" },
			{ "coins150",   "Coin hoard",     "150 coins in a run" },
			{ "coins300",   "Gold mine",      "300 coins in a run" },
			// --- tricks ---
			{ "firstSpin",  "First spin",     "Land a flip" },
			{ "firstBigAir","Big air",        "Long air time" },
			{ "tricks50",   "Acrobat",        "50 tricks total" },
			{ "tricks200",  "Showman",        "200 tricks total" },
			{ "tricks1000", "Circus star",    "1000 tricks total" },
			// --- perfects ---
			{ "perfect1",   "Clean lander",   "Land 1 perfect" },
			{ "perfect25",  "Flawless",       "25 perfects total" },
			{ "perfect100", "Surgeon",        "100 perfects total" },
			// --- grabs ---
			{ "firstGrab",  "Grab it",        "Land a grab trick" },
			{ "grabNose",   "Nose grab",      "Land a NOSE grab" },
			{ "grabIndy",   "Indy grab",      "Land an INDY grab" },
			{ "grabMethod", "Method grab",    "Land a METHOD grab" },
			// --- near-miss ---
			{ "firstMiss",  "Hair's breadth", "First near-miss" },
			{ "miss10",     "Daredevil",      "10 near-misses" },
			{ "miss50",     "Reckless",       "50 near-misses" },
			// --- smash / destruction ---
			{ "firstSmash", "Snowbreaker",    "Smash a snow pile" },
			{ "smash10",    "Bulldozer",      "Smash 10 snow piles" },
			{ "smash50",    "Avalanche",      "Smash 50 snow piles" },
			// --- combo / multiplier ---
			{ "combo5",     "Chainer",        "Reach x5 combo" },
			{ "combo15",    "Hypnotic",       "Reach x15 combo" },
			{ "combo30",    "Godlike",        "Reach x30 combo" },
			// --- runs / lifetime ---
			{ "runs10",     "Regular",        "10 runs" },
			{ "runs50",     "Devoted",        "50 runs" },
			{ "runs200",    "Obsessed",       "200 runs" },
			{ "totalDist10k","Globetrotter",  "10 km lifetime" },
			{ "totalDist50k","Voyager",       "50 km lifetime" },
			{ "totalDist200k","Legend",       "200 km lifetime" },
			// --- speed ---
			{ "speed80",    "Speeder",        "Reach 80 km/h" },
			{ "speed100",   "Red line",       "Reach 100 km/h" },
			// --- grind ---
			{ "firstGrind", "Rail rider",     "Complete a grind" },
			{ "grind50",    "Iron feet",      "50 grinds total" },
			// --- power ---
			{ "powerFull",  "Fully charged",  "Fill all 3 power charges" },
			{ "chests10",   "Chest hunter",   "10 chests" } };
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
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.UI_SUCCESS); // A6
			} catch (RuntimeException ignored) {
				// toast is best-effort; the unlock is already persisted
			}
		}
		return true;
	}

	// --- event hooks (cheap: short-circuit on the cached set) -------------------------
	/** Distance milestones, checked while riding. */
	public static void onDistance(int meters, GameScreen screen) {
		if (meters >=   500 && !set().contains("dist500"))  unlock("dist500",  "500 m rider",  screen);
		if (meters >=  2000 && !set().contains("dist2000")) unlock("dist2000", "2 km rider",   screen);
		if (meters >=  5000 && !set().contains("dist5000")) unlock("dist5000", "5 km legend",  screen);
		if (meters >= 10000 && !set().contains("dist10k"))  unlock("dist10k",  "10 km deity",  screen);
	}

	/** Coins collected in the current run. */
	public static void onRunCoins(int coins, GameScreen screen) {
		if (coins >=  25 && !set().contains("coins25"))  unlock("coins25",  "Collector",  screen);
		if (coins >=  75 && !set().contains("coins75"))  unlock("coins75",  "Treasurer",  screen);
		if (coins >= 150 && !set().contains("coins150")) unlock("coins150", "Coin hoard", screen);
		if (coins >= 300 && !set().contains("coins300")) unlock("coins300", "Gold mine",  screen);
	}

	/** A landed trick (label from {@link ardash.lato.GameManager#addTrickScore}). */
	public static void onTrick(String label, GameScreen screen) {
		if (label == null) return;
		if (label.contains("FLIP") && !set().contains("firstSpin"))
			unlock("firstSpin", "First spin!", screen);
		if (label.contains("BIG AIR") && !set().contains("firstBigAir"))
			unlock("firstBigAir", "First big air!", screen);
		if (label.contains("GRAB") && !set().contains("firstGrab"))
			unlock("firstGrab", "Grab it!", screen);
		if (label.contains("GRAB NOSE") && !set().contains("grabNose"))
			unlock("grabNose", "Nose grab!", screen);
		if (label.contains("GRAB INDY") && !set().contains("grabIndy"))
			unlock("grabIndy", "Indy grab!", screen);
		if (label.contains("GRAB METHOD") && !set().contains("grabMethod"))
			unlock("grabMethod", "Method grab!", screen);
		if (label.contains("CLOSE") && !set().contains("firstMiss"))
			unlock("firstMiss", "Hair's breadth!", screen);
		if (label.contains("SMASH") && !set().contains("firstSmash"))
			unlock("firstSmash", "Snowbreaker!", screen);
	}

	/** Lifetime milestones, checked once at the end of each run (values are the running totals). */
	public static void onLifetime(long runs, long distance, long tricks, long perfect, long chests, GameScreen screen) {
		if (runs >=    10 && !set().contains("runs10"))        unlock("runs10",        "Regular",      screen);
		if (runs >=    50 && !set().contains("runs50"))        unlock("runs50",        "Devoted",      screen);
		if (runs >=   200 && !set().contains("runs200"))       unlock("runs200",       "Obsessed",     screen);
		if (distance >=  10000 && !set().contains("totalDist10k"))  unlock("totalDist10k",  "Globetrotter", screen);
		if (distance >=  50000 && !set().contains("totalDist50k"))  unlock("totalDist50k",  "Voyager",      screen);
		if (distance >= 200000 && !set().contains("totalDist200k")) unlock("totalDist200k", "Legend",       screen);
		if (tricks >=    50 && !set().contains("tricks50"))    unlock("tricks50",    "Acrobat",      screen);
		if (tricks >=   200 && !set().contains("tricks200"))   unlock("tricks200",   "Showman",      screen);
		if (tricks >=  1000 && !set().contains("tricks1000"))  unlock("tricks1000",  "Circus star",  screen);
		if (perfect >=    1 && !set().contains("perfect1"))    unlock("perfect1",    "Clean lander", screen);
		if (perfect >=   25 && !set().contains("perfect25"))   unlock("perfect25",   "Flawless",     screen);
		if (perfect >=  100 && !set().contains("perfect100"))  unlock("perfect100",  "Surgeon",      screen);
		if (chests >=    10 && !set().contains("chests10"))    unlock("chests10",    "Chest hunter", screen);
	}

	/** Speed milestone (call from Performer/GameManager when top speed recorded). */
	public static void onSpeed(float kmh, GameScreen screen) {
		if (kmh >= 80f  && !set().contains("speed80"))  unlock("speed80",  "Speeder",   screen);
		if (kmh >= 100f && !set().contains("speed100")) unlock("speed100", "Red line!", screen);
	}

	/** Near-miss lifetime count. */
	public static void onNearMiss(long total, GameScreen screen) {
		if (total >=  1 && !set().contains("firstMiss")) unlock("firstMiss", "Hair's breadth!", screen);
		if (total >= 10 && !set().contains("miss10"))    unlock("miss10",    "Daredevil",       screen);
		if (total >= 50 && !set().contains("miss50"))    unlock("miss50",    "Reckless",        screen);
	}

	/** Smash lifetime count. */
	public static void onSmash(long total, GameScreen screen) {
		if (total >=  1 && !set().contains("firstSmash")) unlock("firstSmash", "Snowbreaker!", screen);
		if (total >= 10 && !set().contains("smash10"))    unlock("smash10",    "Bulldozer",    screen);
		if (total >= 50 && !set().contains("smash50"))    unlock("smash50",    "Avalanche",    screen);
	}

	/** Combo milestone (call from GameManager when bestCombo is updated). */
	public static void onCombo(int combo, GameScreen screen) {
		if (combo >=  5 && !set().contains("combo5"))  unlock("combo5",  "Chainer",  screen);
		if (combo >= 15 && !set().contains("combo15")) unlock("combo15", "Hypnotic", screen);
		if (combo >= 30 && !set().contains("combo30")) unlock("combo30", "Godlike!", screen);
	}

	/** Grind event (call from Performer when a grind ends). */
	public static void onGrind(long totalGrinds, GameScreen screen) {
		if (totalGrinds >= 1  && !set().contains("firstGrind")) unlock("firstGrind", "Rail rider!", screen);
		if (totalGrinds >= 50 && !set().contains("grind50"))    unlock("grind50",    "Iron feet",   screen);
	}

	/** Power charges (call from GameManager when all 3 charges full). */
	public static void onPowerFull(GameScreen screen) {
		if (!set().contains("powerFull")) unlock("powerFull", "Fully charged!", screen);
	}

	private Achievements() {}
}
