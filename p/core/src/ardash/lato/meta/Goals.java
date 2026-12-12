package ardash.lato.meta;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * M1 — Linear level progression: 60 levels, each with 3 goals. Completing all 3 goals of a level
 * unlocks the next. Goals scale in difficulty. Backed by Preferences for persistence.
 *
 * Goal types: DISTANCE, COINS, TRICKS, PERFECT, COMBO, NEAR_MISS, SMASH
 */
public final class Goals {

	public enum Type { DISTANCE, COINS, TRICKS, PERFECT, COMBO, NEAR_MISS, SMASH }

	public static final class Goal {
		public final int level;    // 1..60
		public final int slot;     // 0..2
		public final Type type;
		public final int target;
		public final int reward;   // coins on completion

		private Goal(int level, int slot, Type type, int target, int reward) {
			this.level = level; this.slot = slot;
			this.type = type; this.target = target; this.reward = reward;
		}

		public String id() { return "g" + level + "_" + slot; }

		public String describe() {
			switch (type) {
				case DISTANCE:  return "Ride " + target + " m in one run";
				case COINS:     return "Collect " + target + " coins in one run";
				case TRICKS:    return "Land " + target + " tricks in one run";
				case PERFECT:   return "Land " + target + " perfect landing" + (target > 1 ? "s" : "");
				case COMBO:     return "Reach x" + target + " combo multiplier";
				case NEAR_MISS: return target + " near-miss" + (target > 1 ? "es" : "") + " in one run";
				case SMASH:     return "Smash " + target + " snow pile" + (target > 1 ? "s" : "");
				default:        return type.name() + " " + target;
			}
		}
	}

	public static final int TOTAL_LEVELS = 60;

	/** All goals, generated once. Index: level 1-based, slot 0-based → goals[level-1][slot]. */
	private static final Goal[][] ALL;
	static {
		ALL = new Goal[TOTAL_LEVELS][3];
		for (int lv = 1; lv <= TOTAL_LEVELS; lv++) {
			// Slot 0: distance — grows from 100 m to 6000 m
			final int dist = 100 + (lv - 1) * 98;
			// Slot 1: coins — grows from 5 to 180
			final int coins = 5 + (lv - 1) * 3;
			// Slot 2: rotating secondary goal
			final int phase = (lv - 1) % 6;
			Type t3; int v3;
			switch (phase) {
				case 0: t3 = Type.TRICKS;    v3 = 1  + lv / 5;  break;
				case 1: t3 = Type.PERFECT;   v3 = 1  + lv / 10; break;
				case 2: t3 = Type.COMBO;     v3 = 2  + lv / 8;  break;
				case 3: t3 = Type.NEAR_MISS; v3 = 1  + lv / 12; break;
				case 4: t3 = Type.TRICKS;    v3 = 2  + lv / 4;  break;
				default: t3 = Type.SMASH;    v3 = 1  + lv / 15; break;
			}
			final int reward = 20 + lv * 5;
			ALL[lv - 1][0] = new Goal(lv, 0, Type.DISTANCE,  dist,  reward);
			ALL[lv - 1][1] = new Goal(lv, 1, Type.COINS,     coins, reward);
			ALL[lv - 1][2] = new Goal(lv, 2, t3,             v3,    reward);
		}
	}

	// --- persistence ---
	private static final String PREFS = "lato_goals";
	private static Preferences prefs() { return Gdx.app.getPreferences(PREFS); }

	/** Current player level (1..TOTAL_LEVELS). The level whose goals are currently active. */
	public static int currentLevel() {
		int lv = prefs().getInteger("level", 1);
		return Math.max(1, Math.min(TOTAL_LEVELS, lv));
	}

	/** Goals for a given level (1-based). */
	public static Goal[] goalsFor(int level) {
		return ALL[Math.max(1, Math.min(TOTAL_LEVELS, level)) - 1];
	}

	/** True if a specific goal has been completed. */
	public static boolean isDone(Goal g) {
		return prefs().getBoolean(g.id(), false);
	}

	/** Mark a goal done and award its coins. Returns true if newly completed. */
	public static boolean complete(Goal g, ardash.lato.meta.Wallet wallet) {
		if (isDone(g)) return false;
		final Preferences p = prefs();
		p.putBoolean(g.id(), true);
		p.flush();
		wallet.earnCoins(g.reward);
		// check if all 3 goals of this level are done → advance level
		final Goal[] set = goalsFor(g.level);
		if (isDone(set[0]) && isDone(set[1]) && isDone(set[2])) {
			if (g.level < TOTAL_LEVELS) {
				p.putInteger("level", g.level + 1);
				p.flush();
			}
		}
		return true;
	}

	/** Check a finished run against the current level's goals and complete any that are met. */
	public static void onRunEnd(int distance, int coins, int tricks, int perfectLandings,
			int bestCombo, int nearMisses, int smashes, Wallet wallet) {
		final int lv = currentLevel();
		for (Goal g : goalsFor(lv)) {
			if (isDone(g)) continue;
			boolean met = false;
			switch (g.type) {
				case DISTANCE:  met = distance        >= g.target; break;
				case COINS:     met = coins            >= g.target; break;
				case TRICKS:    met = tricks           >= g.target; break;
				case PERFECT:   met = perfectLandings  >= g.target; break;
				case COMBO:     met = bestCombo        >= g.target; break;
				case NEAR_MISS: met = nearMisses       >= g.target; break;
				case SMASH:     met = smashes          >= g.target; break;
			}
			if (met) complete(g, wallet);
		}
	}

	/** Short description of the first incomplete goal at the current level, for the game-over "next" hint. */
	public static String nextGoalHint() {
		final int lv = currentLevel();
		for (Goal g : goalsFor(lv)) {
			if (!isDone(g)) return "Next: " + g.describe() + "  (+" + g.reward + " coins)";
		}
		// all done — next level
		if (lv < TOTAL_LEVELS)
			return "Level " + lv + " complete!  Unlocked level " + (lv + 1);
		return "All levels complete — legend!";
	}

	private Goals() {}
}
