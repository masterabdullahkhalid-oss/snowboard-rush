package ardash.lato.meta;

/**
 * One gift a day, growing over seven days in a row and ending in a chest; a missed day starts over.
 * Pure Java; the day number is passed in.
 */
public final class DailyGift {

	public static final int DAYS = 7;
	/** Coins for days one to six; the seventh is a chest. */
	private static final int[] COINS = { 20, 30, 40, 50, 60, 80 };

	private final SaveStore s;
	private final Wallet wallet;
	private final Treasures treasures;

	public DailyGift(SaveStore store, Wallet wallet, Treasures treasures) {
		this.s = store;
		this.wallet = wallet;
		this.treasures = treasures;
	}

	private int read(String key) {
		return (int) SaveSchema.readOr(s, key, false, 0);
	}

	public static int coins(int day) {
		return day >= 1 && day < DAYS ? COINS[day - 1] : 0;
	}

	public boolean ready(long today) {
		return today > read("giftDay");
	}

	/** Which of the seven days the next gift is (when ready) or the last one was. */
	public int day(long today) {
		final int taken = read("giftStreak"), last = read("giftDay");
		final int streak = !ready(today) ? taken : today == last + 1 ? taken + 1 : 1;
		return (Math.max(1, streak) - 1) % DAYS + 1;
	}

	/** Take today's gift; null if it was taken already. */
	public Treasures.Reward claim(long today, float kindRoll, float amountRoll) {
		if (!ready(today))
			return null;
		final int day = day(today);
		final int streak = today == read("giftDay") + 1L ? read("giftStreak") + 1 : 1;
		SaveSchema.put(s, "giftDay", false, today);
		SaveSchema.put(s, "giftStreak", false, streak);
		s.flush();
		if (day == DAYS)
			return treasures.giftChest(kindRoll, amountRoll);
		final Treasures.Reward r = new Treasures.Reward();
		r.coins = coins(day);
		wallet.earnCoins(r.coins);
		return r;
	}
}
