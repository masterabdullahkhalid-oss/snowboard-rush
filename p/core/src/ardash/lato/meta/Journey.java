package ardash.lato.meta;

/** The expedition: one goal after another, kept across runs. Pure Java. */
public final class Journey {

	/** What a stage counts: metres added up, the best single run, tricks, or events ridden out. */
	public static final int METRES = 0, BEST_RUN = 1, TRICKS = 2, EVENTS = 3;

	public static final String[] NAME = { "First tracks", "Into the pines", "Show off", "Weather the mountain",
			"Village bells", "Long haul", "Frozen Canyon", "Summit legend" };
	private static final String[] TEXT = { "Ride %d m in all", "Reach %d m in one run", "Land %d tricks",
			"Ride out %d mountain events", "Reach %d m in one run", "Ride %d m in all", "Reach %d m in one run",
			"Land %d tricks" };
	private static final int[] METRIC = { METRES, BEST_RUN, TRICKS, EVENTS, BEST_RUN, METRES, BEST_RUN, TRICKS };
	private static final int[] TARGET = { 2000, 1000, 15, 3, 2000, 25000, 3000, 200 };
	private static final int[] COINS = { 100, 150, 150, 200, 250, 400, 500, 800 };
	private static final int[] STARS = { 1, 1, 1, 2, 2, 3, 3, 5 };
	public static final int STAGES = NAME.length;

	private static final String STEP = "journeyStep", COUNT = "journeyCount";

	private final SaveStore s;
	private final Wallet wallet;

	public Journey(SaveStore s, Wallet wallet) {
		this.s = s;
		this.wallet = wallet;
	}

	/** Stages finished, 0..{@link #STAGES}. */
	public int step() {
		return (int) Math.min(STAGES, SaveSchema.readOr(s, STEP, false, 0));
	}

	public static String describe(int stage) {
		return String.format(TEXT[stage], TARGET[stage]);
	}

	public static int target(int stage) {
		return TARGET[stage];
	}

	public static int coins(int stage) {
		return COINS[stage];
	}

	public static int stars(int stage) {
		return STARS[stage];
	}

	/** Progress towards the open stage. */
	public int progress() {
		return (int) SaveSchema.readOr(s, COUNT, false, 0);
	}

	/**
	 * A finished run.
	 *
	 * @return the coins paid when it completed the open stage, else 0
	 */
	public int report(int metres, int tricks, int events) {
		final int stage = step();
		if (stage >= STAGES)
			return 0;
		int count = progress();
		if (METRIC[stage] == METRES)
			count += Math.max(0, metres);
		else if (METRIC[stage] == BEST_RUN)
			count = Math.max(count, metres);
		else
			count += Math.max(0, METRIC[stage] == TRICKS ? tricks : events);
		if (count < TARGET[stage]) {
			s.writeInt(COUNT, count);
			s.flush();
			return 0;
		}
		s.writeInt(STEP, stage + 1);
		s.writeInt(COUNT, 0);
		s.flush();
		wallet.earnCoins(COINS[stage]);
		wallet.earnStars(STARS[stage]);
		return COINS[stage];
	}
}
