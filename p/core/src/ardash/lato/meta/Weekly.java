package ardash.lato.meta;

/**
 * Three bigger missions that last a week (Monday to Sunday), picked by the week's number so everyone gets the
 * same ones. Counting missions add up over the week; "in one run" missions keep the best run. Pure Java.
 */
public final class Weekly {

	public static final int DISTANCE = 0, PERFECT = 1, ORBS = 2, SURVIVE = 3, CHESTS = 4, SPINS = 5;
	private static final String[] ASK = { "Ride %d m this week", "Land %d perfect landings", "Catch %d power orbs",
			"Ride %d m in one run", "Open %d chests", "Do %d tricks" };
	private static final int[] TARGET = { 8000, 12, 15, 2000, 3, 40 };
	public static final int KINDS = ASK.length, SLOTS = 3, REWARD_COINS = 150, REWARD_STARS = 2;

	private final SaveStore s;
	private final Wallet wallet;

	public Weekly(SaveStore store, Wallet wallet) {
		this.s = store;
		this.wallet = wallet;
	}

	/** Weeks since the epoch, turning over on Mondays. */
	public static long week(long today) {
		return (today + 3) / 7;
	}

	public static int daysLeft(long today) {
		return 7 - (int) ((today + 3) % 7);
	}

	/** The kind in each slot: three different ones, moving on every week. */
	public static int kind(long week, int slot) {
		return (int) ((week * 5 + slot * 2) % KINDS);
	}

	public static int target(int kind) {
		return TARGET[kind];
	}

	public static String describe(int kind) {
		return String.format(ASK[kind], TARGET[kind]);
	}

	private int read(String key) {
		return (int) SaveSchema.readOr(s, key, false, 0);
	}

	/** Start the week's slate afresh if the saved one is from an earlier week. */
	private void turn(long today) {
		if (week(today) <= read("week"))
			return;
		SaveSchema.put(s, "week", false, week(today));
		for (int i = 0; i < SLOTS; i++)
			SaveSchema.put(s, "week" + i, false, 0);
		SaveSchema.put(s, "weekPaid", false, 0);
		s.flush();
	}

	public int progress(long today, int slot) {
		turn(today);
		return Math.min(read("week" + slot), target(kind(week(today), slot)));
	}

	public boolean done(long today, int slot) {
		turn(today);
		return (read("weekPaid") & 1 << slot) != 0;
	}

	/**
	 * Count a finished run; {@code run[kind]} is what it did for each kind. Pays missions that are now
	 * complete and returns how many.
	 */
	public int report(long today, int[] run) {
		turn(today);
		int paid = read("weekPaid"), completed = 0;
		for (int i = 0; i < SLOTS; i++) {
			final int kind = kind(week(today), i), value = Math.max(0, run[kind]), old = read("week" + i);
			final int now = kind == SURVIVE ? Math.max(old, value) : (int) Math.min(1_000_000L, (long) old + value);
			SaveSchema.put(s, "week" + i, false, now);
			if ((paid & 1 << i) == 0 && now >= target(kind)) {
				paid |= 1 << i;
				completed++;
				wallet.earnCoins(REWARD_COINS);
				wallet.earnStars(REWARD_STARS);
			}
		}
		SaveSchema.put(s, "weekPaid", false, paid);
		s.flush();
		return completed;
	}
}
