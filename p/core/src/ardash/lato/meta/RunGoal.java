package ardash.lato.meta;

/**
 * A run with something to win: reach a distance before the clock runs out, score tricks, or gather coins.
 * Each win makes the next target of that mode a step harder. Pure Java.
 */
public final class RunGoal {

	public static final int ENDLESS = 0, TIME = 1, TRICK = 2, COLLECT = 3, ZEN = 4;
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
}
