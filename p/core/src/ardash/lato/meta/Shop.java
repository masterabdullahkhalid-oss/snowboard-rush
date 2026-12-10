package ardash.lato.meta;

/**
 * Small things to spend coins and gems on: a chest key, a chest opened on the spot, and a shield or magnet
 * to start the next run with. Earned money only, there is nothing to buy with real money. Pure Java.
 */
public final class Shop {

	public static final int KEY = 0, CHEST = 1, START_SHIELD = 2, START_MAGNET = 3;
	public static final String[] NAME = { "Chest key", "Mystery chest", "Shield start", "Magnet start" };
	public static final String[] ABOUT = { "Opens the next chest", "Opens right here", "Shield on your next run",
			"Magnet on your next run" };
	private static final int[] COINS = { 200, 0, 150, 120 };
	private static final int[] GEMS = { 0, 6, 0, 0 };
	/** No more than this many of a stored thing. */
	public static final int MOST = 9;

	private final SaveStore s;
	private final Wallet wallet;
	private final Treasures treasures;

	public Shop(SaveStore store, Wallet wallet, Treasures treasures) {
		this.s = store;
		this.wallet = wallet;
		this.treasures = treasures;
	}

	private static String key(int item) {
		return item == START_SHIELD ? "startShield" : "startMagnet";
	}

	public int coinPrice(int item) {
		return COINS[item];
	}

	public int gemPrice(int item) {
		return GEMS[item];
	}

	/** How many are waiting to be used; a chest is never stored. */
	public int held(int item) {
		if (item == KEY)
			return treasures.keys();
		return item == CHEST ? 0 : (int) SaveSchema.readOr(s, key(item), false, 0);
	}

	public boolean canBuy(int item) {
		return held(item) < MOST && wallet.coins() >= COINS[item] && wallet.gems() >= GEMS[item];
	}

	/** Pay for an item. Returns what happened (a chest says what was in it), or null if it was not bought. */
	public String buy(int item, float kindRoll, float amountRoll) {
		if (!canBuy(item))
			return null;
		wallet.spendCoins(COINS[item]);
		wallet.spendGems(GEMS[item]);
		if (item == KEY) {
			treasures.addKey();
		} else if (item == CHEST) {
			return treasures.giftChest(kindRoll, amountRoll).describe();
		} else {
			set(item, held(item) + 1);
		}
		return NAME[item] + " is yours";
	}

	/** Use up a start item if one is waiting. */
	public boolean use(int item) {
		final int have = held(item);
		if (item == KEY || item == CHEST || have <= 0)
			return false;
		set(item, have - 1);
		return true;
	}

	private void set(int item, int value) {
		SaveSchema.put(s, key(item), false, value);
		s.flush();
	}
}
