package ardash.lato.meta;

/**
 * A run with something to win: reach a distance before the clock runs out, score tricks, or gather coins.
 * Each win makes the next target of that mode a step harder. Pure Java.
 */
public final class RunGoal {

	public static final int ENDLESS = 0, TIME = 1, TRICK = 2, COLLECT = 3, ZEN = 4, DAILY = 5;
	public static final String[] NAME = { "Endless", "Time trial", "Trick show", "Coin rush", "Zen" };
	public static final String[] ABOUT = { "Ride as far as you can", "Beat the clock", "Score with spins",
			"Gather coins in one run", "Just you and the snow" };
	public static final int PLAYING = 0, WON = 1, LOST = 2;
	public static final int REWARD_COINS = 100, TOP_LEVEL = 20;

	public final int mode, target;
	/** Seconds allowed, or 0 for no clock. */
	public final int limit;
	private int state = PLAYING, progress;
	private float seconds;

	private RunGoal(int mode, int target, int limit) {
		this.mode = mode;
		this.target = target;
		this.limit = limit;
	}

	/** The goal for a mode after {@code wins} wins in it. */
	public static RunGoal of(int mode, int wins) {
		final int level = Math.max(0, Math.min(TOP_LEVEL, wins));
		if (mode == TIME) {
			final int metres = 500 + 100 * level;
			return new RunGoal(mode, metres, (metres + 11) / 12 + 6); // a steady 43 km/h and a little spare
		}
		if (mode == TRICK)
			return new RunGoal(mode, 200 + 100 * level, 0);
		if (mode == COLLECT)
			return new RunGoal(mode, 40 + 8 * level, 0);
		return new RunGoal(mode == ZEN ? ZEN : ENDLESS, 0, 0);
	}

	/** One frame of riding. Returns {@link #WON} or {@link #LOST} only on the frame that decides it. */
	public int update(float delta, int distance, int coins, int score) {
		if (mode == ENDLESS || mode == ZEN || state != PLAYING)
			return PLAYING;
		seconds += delta;
		progress = mode == TIME ? distance : mode == TRICK ? score : coins;
		if (progress >= target && (limit == 0 || seconds <= limit))
			state = WON;
		else if (limit > 0 && seconds > limit)
			state = LOST;
		return state;
	}

	public int state() {
		return state;
	}

	public int progress() {
		return Math.min(progress, target);
	}

	public int secondsLeft() {
		return limit == 0 ? 0 : Math.max(0, (int) Math.ceil(limit - seconds));
	}

	/** What is asked, in words. */
	public String ask() {
		return mode == TIME ? "Reach " + target + " m in " + limit + " s"
				: mode == TRICK ? "Score " + target + " with tricks"
						: mode == COLLECT ? "Collect " + target + " coins" : ABOUT[ENDLESS];
	}

	private static final String[] WINS = { "winsEndless", "winsTime", "winsTrick", "winsCoin", "winsZen" };
	private static final String[] STAR_DAY = { "starEndless", "starTime", "starTrick", "starCoin", "starZen" };

	public static int wins(SaveStore s, int mode) {
		return (int) SaveSchema.readOr(s, WINS[mode], false, 0);
	}

	/** Pay for a won goal: coins every time, a star for the first win of this mode today. Returns the stars. */
	public static int reward(SaveStore s, Wallet wallet, int mode, long today) {
		SaveSchema.put(s, WINS[mode], false, wins(s, mode) + 1);
		int stars = 0;
		if (today > SaveSchema.readOr(s, STAR_DAY[mode], false, 0)) {
			SaveSchema.put(s, STAR_DAY[mode], false, today);
			stars = 1;
		}
		s.flush();
		wallet.earnCoins(REWARD_COINS);
		wallet.earnStars(stars);
		return stars;
	}

	// --- per-mode records & mastery ---------------------------------------------------------------
	private static final String[] BEST = { "bestEndless", "bestTime", "bestTrick", "bestCoin", "bestZen" };
	/** The record a mode is "mastered" at: distance m (Endless/Time/Zen), trick points (Trick), coins (Collect). */
	public static final int[] MASTERY = { 3000, 1200, 500, 50, 2000 };

	/** This mode's best result: best distance (Endless/Time/Zen), best trick score (Trick), most coins (Collect). */
	public static int best(SaveStore s, int mode) {
		if (mode == ENDLESS)
			return SaveSchema.bestDistance(s); // the canonical best distance, already raised by every run
		return (int) SaveSchema.readOr(s, BEST[mode], false, 0);
	}

	/** Fold a finished run into its mode's record (Endless rides on the global best distance instead). */
	public static void recordBest(SaveStore s, int mode, int distance, int coins, int score) {
		if (mode == ENDLESS || mode < 0 || mode >= NAME.length)
			return;
		final int value = mode == TRICK ? score : mode == COLLECT ? coins : distance;
		if (value > (int) SaveSchema.readOr(s, BEST[mode], false, 0)) {
			SaveSchema.put(s, BEST[mode], false, value);
			s.flush();
		}
	}

	/** True once this mode's record clears its mastery target. */
	public static boolean mastered(SaveStore s, int mode) {
		return best(s, mode) >= MASTERY[mode];
	}

	/** How many of the modes have been mastered. */
	public static int masteredCount(SaveStore s) {
		int c = 0;
		for (int m = 0; m < NAME.length; m++)
			if (mastered(s, m))
				c++;
		return c;
	}

	/** Stars paid for mastering one mode, and the bonus for mastering them all. */
	public static final int MASTERY_STARS = 2, GRAND_STARS = 10;
	private static final String[] MASTERY_CLAIMED = { "mcEndless", "mcTime", "mcTrick", "mcCoin", "mcZen" };
	private static final String GRAND_CLAIMED = "mcGrand";

	/** If this mode is now mastered and its reward unclaimed, bank the claim and return true (pay the stars). */
	public static boolean claimMastery(SaveStore s, int mode) {
		if (!mastered(s, mode) || SaveSchema.readOr(s, MASTERY_CLAIMED[mode], false, 0) != 0)
			return false;
		SaveSchema.put(s, MASTERY_CLAIMED[mode], false, 1);
		s.flush();
		return true;
	}

	/** True once, when every mode is mastered and the grand reward has not yet been taken. */
	public static boolean claimGrandMastery(SaveStore s) {
		if (masteredCount(s) < NAME.length || SaveSchema.readOr(s, GRAND_CLAIMED, false, 0) != 0)
			return false;
		SaveSchema.put(s, GRAND_CLAIMED, false, 1);
		s.flush();
		return true;
	}
}
