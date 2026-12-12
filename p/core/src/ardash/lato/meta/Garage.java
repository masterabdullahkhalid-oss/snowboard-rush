package ardash.lato.meta;

/**
 * Snowboards, riders and trail colours: what they cost, what is owned and chosen, and what a board does.
 * Pure Java, so prices and the stat caps run in logic-test. Nothing here costs real money.
 */
public final class Garage {

	/** The four shelves. */
	public static final int BOARD = 0, RIDER = 1, TRAIL = 2, GEAR = 3;

	public static final String[] BOARD_NAME = { "Pine", "Glacier", "Ember", "Cyclone", "Lodestone", "Aurora" };
	public static final String[] BOARD_ABILITY = { "Your first board", "Forgiving landings", "Higher jumps",
			"Faster spins", "Pulls coins in", "All round + gold trail" };
	private static final int[] BOARD_COINS = { 0, 500, 1500, 4000, 8000, 15000 };
	private static final int[] BOARD_GEMS = { 0, 0, 0, 10, 25, 60 };
	public static final int LEGENDARY = 5, MAX_LEVEL = 3;
	private static final int[] UPGRADE_PERCENT = { 20, 35, 50 };

	/** Board stats, 0..1. */
	public static final int JUMP = 0, SPEED = 1, SPIN = 2, GRIP = 3, MAGNET = 4, STATS = 5;
	public static final String[] STAT_NAME = { "Jump", "Speed", "Spin", "Landing", "Magnet" };
	private static final float[][] BOARD_STAT = {
			{ 0f, 0f, 0f, 0f, 0f },
			{ 0.1f, 0.2f, 0.1f, 0.5f, 0f },
			{ 0.6f, 0.3f, 0.2f, 0.3f, 0f },
			{ 0.4f, 0.5f, 0.7f, 0.4f, 0f },
			{ 0.4f, 0.6f, 0.4f, 0.4f, 0.7f },
			{ 0.7f, 0.7f, 0.7f, 0.7f, 0.7f } };

	/** The most a fully upgraded stat can ever add. */
	public static final float JUMP_BONUS = 0.09f, SPEED_BONUS = 0.06f, SPIN_BONUS = 0.25f, GRIP_DEGREES = 12f,
			MAGNET_METRES = 2.2f, ORB_BONUS = 0.4f;

	public static final String[] RIDER_NAME = { "Lato", "Mira", "Kai", "Nova", "Neve" };
	public static final String[] RIDER_ABOUT = { "Started it all", "Calm on steeps", "Sunset chaser",
			"Owns the night", "Born in blue" };
	private static final int[] RIDER_STARS = { 0, 3, 6, 10, 15 };

	// G2: gear/accessories shelf
	public static final String[] GEAR_NAME  = { "None", "Snow Cap", "Goggles", "Scarf Wrap", "Pro Helmet", "Yeti Mask" };
	public static final String[] GEAR_ABOUT = { "No accessory", "Classic beanie", "Better vision", "Warm & stylish",
			"Competition-grade", "Yeti challenge reward" };
	/** Which Garage.Stat (or -1 for none) each gear piece boosts. */
	public static final int[] GEAR_STAT = { -1, Garage.GRIP, Garage.SPIN, Garage.SPEED, Garage.JUMP, Garage.MAGNET };
	/** Amount added (0..1 scale). */
	public static final float[] GEAR_BONUS = { 0f, 0.08f, 0.08f, 0.05f, 0.10f, 0.12f };
	private static final int[] GEAR_COINS = { 0, 300, 600, 1200, 3000, 0 }; // Yeti Mask = reward only
	private static final int[] GEAR_GEMS  = { 0, 0, 0, 5, 20, 0 };

	public static final String[] TRAIL_NAME = { "Powder", "Gold", "Cyan", "Rose", "Snow white", "Aurora" };
	public static final String[] TRAIL_ABOUT = { "Soft and classic", "A rich glow", "Cool and clean",
			"A warm blush", "Pure as snow", "Northern lights" };
	public static final int TRAIL_CLASSIC = 0, TRAIL_GOLD = 1, TRAIL_CYAN = 2, TRAIL_ROSE = 3, TRAIL_WHITE = 4,
			TRAIL_AURORA = 5;
	public static final int TRAIL_PRICE = 800;
	/** Bit of each trail in the "trailOwned" save value (the classic one is always owned). */
	private static final int[] TRAIL_BIT = { 0, 4, 8, 16, Treasures.TRAIL_SNOW_WHITE, Treasures.TRAIL_AURORA };

	private final SaveStore s;
	private final Wallet wallet;

	public Garage(SaveStore store, Wallet wallet) {
		this.s = store;
		this.wallet = wallet;
	}

	private int read(String key) {
		return (int) SaveSchema.readOr(s, key, false, 0);
	}

	private void write(String key, int value) {
		SaveSchema.put(s, key, false, value);
		s.flush();
	}

	public static int count(int shelf) {
		if (shelf == BOARD)  return BOARD_NAME.length;
		if (shelf == RIDER)  return RIDER_NAME.length;
		if (shelf == GEAR)   return GEAR_NAME.length;
		return TRAIL_NAME.length;
	}

	public boolean owns(int shelf, int item) {
		if (item == 0)
			return true;
		if (shelf == TRAIL)
			return (read(Treasures.TRAILS) & TRAIL_BIT[item]) != 0;
		if (shelf == GEAR)
			return (read("gearOwned") & 1 << item) != 0;
		return (read(shelf == BOARD ? "boardOwned" : "charOwned") & 1 << item) != 0;
	}

	private static String selectedKey(int shelf) {
		if (shelf == BOARD) return "boardSel";
		if (shelf == RIDER) return "charSel";
		if (shelf == GEAR)  return "gearSel";
		return "trailSel";
	}

	public int selected(int shelf) {
		final int i = read(selectedKey(shelf));
		return i >= 0 && i < count(shelf) && owns(shelf, i) ? i : 0;
	}

	public boolean select(int shelf, int item) {
		if (!owns(shelf, item))
			return false;
		write(selectedKey(shelf), item);
		return true;
	}

	/** Coins, gems and stars asked for an item; all zero if it cannot be bought (reward only). */
	public int[] price(int shelf, int item) {
		if (shelf == BOARD)
			return item == LEGENDARY && hasAllParts() ? new int[] { 0, 0, 0 }
					: new int[] { BOARD_COINS[item], BOARD_GEMS[item], 0 };
		if (shelf == RIDER)
			return new int[] { 0, 0, RIDER_STARS[item] };
		if (shelf == GEAR)
			return new int[] { GEAR_COINS[item], GEAR_GEMS[item], 0 };
		return new int[] { forSale(shelf, item) ? TRAIL_PRICE : 0, 0, 0 };
	}

	/** Whether money (or, for the last board, the three parts) can get it; two trails are rewards only. */
	public boolean forSale(int shelf, int item) {
		if (shelf == GEAR) return item > 0 && GEAR_COINS[item] + GEAR_GEMS[item] > 0;
		return shelf != TRAIL || item >= TRAIL_GOLD && item <= TRAIL_ROSE;
	}

	public boolean hasAllParts() {
		return read(Treasures.BOARD_PARTS) >= Treasures.MAX_BOARD_PARTS;
	}

	public boolean canAfford(int[] price) {
		return wallet.coins() >= price[0] && wallet.gems() >= price[1] && wallet.stars() >= price[2];
	}

	private boolean pay(int[] price) {
		if (!canAfford(price))
			return false;
		wallet.spendCoins(price[0]);
		wallet.spendGems(price[1]);
		wallet.spendStars(price[2]);
		return true;
	}

	/** Buy and put on. False, with nothing taken, if it is owned, not for sale or too dear. */
	public boolean buy(int shelf, int item) {
		if (owns(shelf, item) || !forSale(shelf, item) || !pay(price(shelf, item)))
			return false;
		if (shelf == TRAIL)
			write(Treasures.TRAILS, read(Treasures.TRAILS) | TRAIL_BIT[item]);
		else if (shelf == GEAR)
			write("gearOwned", read("gearOwned") | 1 << item);
		else {
			final String key = shelf == BOARD ? "boardOwned" : "charOwned";
			write(key, read(key) | 1 << item);
		}
		write(selectedKey(shelf), item);
		return true;
	}

	/** Gear stat bonus added on top of board stats (0 = no bonus). */
	public float gearBonus(int stat) {
		final int g = selected(GEAR);
		return g > 0 && GEAR_STAT[g] == stat ? GEAR_BONUS[g] : 0f;
	}

	// ---- board upgrades ----

	public int level(int board) {
		return Math.min(MAX_LEVEL, read("boardLvl" + board));
	}

	/** Price of the next upgrade, or null if there is none (the first board, or already full). */
	public int[] upgradePrice(int board) {
		final int level = level(board);
		if (board == 0 || level >= MAX_LEVEL)
			return null;
		return new int[] { BOARD_COINS[board] * UPGRADE_PERCENT[level] / 100, 0, 0 };
	}

	public boolean upgrade(int board) {
		final int[] price = upgradePrice(board);
		if (price == null || !owns(BOARD, board) || !pay(price))
			return false;
		write("boardLvl" + board, level(board) + 1);
		return true;
	}

	/** A stat of a board at an upgrade level: each level adds a tenth to what the board already does. */
	public static float stat(int board, int level, int which) {
		final float base = BOARD_STAT[board][which];
		return base <= 0f ? 0f : Math.min(1f, base + 0.1f * Math.max(0, Math.min(MAX_LEVEL, level)));
	}

	private float current(int which) {
		final int board = selected(BOARD);
		return stat(board, level(board), which);
	}

	// ---- what the chosen board does in the run ----

	public float jumpFactor() {
		return 1f + JUMP_BONUS * Math.min(1f, current(JUMP) + gearBonus(JUMP));
	}

	public float speedCapFactor() {
		return 1f + SPEED_BONUS * Math.min(1f, current(SPEED) + gearBonus(SPEED));
	}

	public float spinFactor() {
		return 1f + SPIN_BONUS * Math.min(1f, current(SPIN) + gearBonus(SPIN));
	}

	/** Extra degrees of tilt a landing forgives. */
	public float landingTolerance() {
		return GRIP_DEGREES * Math.min(1f, current(GRIP) + gearBonus(GRIP));
	}

	/** How far the board alone pulls coins, in metres (0 = not at all). */
	public float coinPull() {
		return MAGNET_METRES * Math.min(1f, current(MAGNET) + gearBonus(MAGNET));
	}

	/** How much the board widens the magnet power-up. */
	public float orbMagnetFactor() {
		return 1f + ORB_BONUS * current(MAGNET);
	}

	/** The trail to draw: the aurora board brings gold to a rider who kept plain powder. */
	public int trailInUse() {
		final int chosen = selected(TRAIL);
		return chosen == TRAIL_CLASSIC && selected(BOARD) == LEGENDARY ? TRAIL_GOLD : chosen;
	}
}
