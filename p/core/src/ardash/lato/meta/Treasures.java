package ardash.lato.meta;

/**
 * Gems, letters, keys and chests: where they turn up during a run, what a chest holds and what the player
 * has collected. Pure Java, so the odds and rewards run in logic-test. Random numbers (0..1) are passed in.
 */
public final class Treasures {

	/** What can be picked up on the slope. */
	public static final int GEM = 0, LETTER = 1, KEY = 2, CHEST = 3;

	/** The letter sets, collected one after the other and then all over again. */
	public static final String[] SETS = { "SNOW", "RIDER", "ADVENTURE" };
	private static final String[] SET_KEY = { "lettersS", "lettersR", "lettersA" };
	public static final String KEYS = "keys", BOARD_PARTS = "boardParts", TRAILS = "trailOwned";
	public static final int TRAIL_SNOW_WHITE = 1, TRAIL_AURORA = 2;
	public static final int MAX_BOARD_PARTS = 3;

	/** What a chest can hold, with its chance. */
	public static final int LOOT_COINS = 0, LOOT_GEMS = 1, LOOT_STAR = 2, LOOT_LETTER = 3, LOOT_PART = 4,
			LOOT_TRAIL = 5;
	public static final float[] LOOT_WEIGHT = { 0.45f, 0.30f, 0.12f, 0.08f, 0.04f, 0.01f };

	/** Something the player was given. */
	public static final class Reward {
		public int coins, gems, stars, parts, trail;
		/** Set of a letter found in a chest, or -1. */
		public int letterSet = -1, letterIndex = -1;
		/** Set that has just been completed, or -1. */
		public int completedSet = -1;

		/** A short line for the screen, e.g. "+300 coins  +2 gems". */
		public String describe() {
			final StringBuilder b = new StringBuilder();
			if (letterSet >= 0)
				b.append("Letter ").append(SETS[letterSet].charAt(letterIndex)).append("  ");
			if (coins > 0)
				b.append('+').append(coins).append(" coins  ");
			if (gems > 0)
				b.append('+').append(gems).append(gems == 1 ? " gem  " : " gems  ");
			if (stars > 0)
				b.append('+').append(stars).append(stars == 1 ? " star  " : " stars  ");
			if (parts > 0)
				b.append("Board part  ");
			if (trail > 0)
				b.append("New trail  ");
			return b.toString().trim();
		}
	}

	private final SaveStore s;
	private final Wallet wallet;

	public Treasures(SaveStore store, Wallet wallet) {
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

	public int keys() {
		return read(KEYS);
	}

	public void addKey() {
		write(KEYS, keys() + 1);
	}

	public int boardParts() {
		return read(BOARD_PARTS);
	}

	public boolean hasTrail(int trail) {
		return (read(TRAILS) & trail) != 0;
	}

	/** Which letters of a set are in the bag, one bit per position. */
	public int letters(int set) {
		return read(SET_KEY[set]) & full(set);
	}

	private static int full(int set) {
		return (1 << SETS[set].length()) - 1;
	}

	/** The set being collected now. */
	public int currentSet() {
		for (int i = 0; i < SETS.length; i++)
			if (letters(i) != full(i))
				return i;
		return 0;
	}

	/** The position of a missing letter in the current set, chosen by {@code r}. */
	public int missingLetter(float r) {
		final int set = currentSet(), have = letters(set), length = SETS[set].length();
		final int missing = length - Integer.bitCount(have);
		int skip = Math.min(missing - 1, (int) (r * missing));
		for (int i = 0; i < length; i++)
			if ((have & 1 << i) == 0 && skip-- == 0)
				return i;
		return 0;
	}

	/** Put a letter in the bag. Returns the set reward if it was the last one, an empty reward otherwise. */
	public Reward collectLetter(int set, int index) {
		final Reward reward = new Reward();
		final int have = letters(set), bit = 1 << index;
		if ((have & bit) != 0) { // already there: a small consolation
			reward.coins = 20;
			give(reward);
			return reward;
		}
		write(SET_KEY[set], have | bit);
		if ((have | bit) != full(set))
			return reward;
		reward.completedSet = set;
		if (set == 0) {
			reward.coins = 300;
			reward.gems = 2;
		} else if (set == 1) {
			reward.coins = 600;
			reward.gems = 5;
			if (!hasTrail(TRAIL_SNOW_WHITE))
				reward.trail = TRAIL_SNOW_WHITE;
		} else {
			reward.coins = 1500;
			reward.gems = 15;
			reward.stars = 3;
			reward.parts = boardParts() < MAX_BOARD_PARTS ? 1 : 0;
		}
		give(reward);
		boolean all = true;
		for (int i = 0; i < SETS.length; i++)
			all &= letters(i) == full(i);
		if (all) // start the collection over
			for (String key : SET_KEY)
				write(key, 0);
		return reward;
	}

	/** Which kind of loot the roll 0..1 lands on. */
	public static int lootKind(float roll) {
		float sum = 0f;
		for (int i = 0; i < LOOT_WEIGHT.length; i++) {
			sum += LOOT_WEIGHT[i];
			if (roll < sum)
				return i;
		}
		return LOOT_COINS;
	}

	/** Use a key on a chest. Returns what was in it, or null without a key. */
	public Reward openChest(float kindRoll, float amountRoll) {
		if (keys() <= 0)
			return null;
		write(KEYS, keys() - 1);
		final Reward r = new Reward();
		int kind = lootKind(kindRoll);
		if (kind == LOOT_PART && boardParts() >= MAX_BOARD_PARTS || kind == LOOT_TRAIL && hasTrail(TRAIL_AURORA))
			kind = LOOT_GEMS;
		switch (kind) {
		case LOOT_GEMS:
			r.gems = 3 + Math.min(5, (int) (amountRoll * 6f));
			break;
		case LOOT_STAR:
			r.stars = 1;
			break;
		case LOOT_LETTER: {
			final int set = currentSet(), index = missingLetter(amountRoll);
			final Reward done = collectLetter(set, index); // pays the set reward itself
			done.letterSet = set;
			done.letterIndex = index;
			return done;
		}
		case LOOT_PART:
			r.parts = 1;
			break;
		case LOOT_TRAIL:
			r.trail = TRAIL_AURORA;
			break;
		default:
			r.coins = 60 + Math.min(90, (int) (amountRoll * 91f));
		}
		give(r);
		return r;
	}

	/** A chest that needs no key: it brings its own, and any key in the pocket is kept. */
	public Reward giftChest(float kindRoll, float amountRoll) {
		addKey();
		return openChest(kindRoll, amountRoll);
	}

	private void give(Reward r) {
		wallet.earnCoins(r.coins);
		wallet.earnGems(r.gems);
		wallet.earnStars(r.stars);
		if (r.parts > 0)
			write(BOARD_PARTS, boardParts() + r.parts);
		if (r.trail > 0)
			write(TRAILS, read(TRAILS) | r.trail);
	}

	/**
	 * Where the treasures of one run appear: about one gem every 400 m, one letter every 600 m, one key every
	 * 1.5 km (only while none is held), and a chest ahead whenever a key is in the pocket.
	 */
	public static final class Drops {
		public static final float GEM_EVERY = 400f, LETTER_EVERY = 600f, KEY_EVERY = 1500f;
		/** A chest follows its key this far on, and comes again this far after a missed one. */
		public static final float CHEST_AFTER = 150f, CHEST_AGAIN = 400f;

		private float travelled, nextGem, nextLetter, nextKey, nextChest = CHEST_AFTER;

		public Drops(float r1, float r2, float r3) {
			// the first of each comes sooner than the full distance
			nextGem = GEM_EVERY * (0.3f + 0.4f * r1);
			nextLetter = LETTER_EVERY * (0.3f + 0.4f * r2);
			nextKey = KEY_EVERY * (0.3f + 0.4f * r3);
		}

		public void travel(float metres) {
			travelled += metres;
		}

		public void keyCollected() {
			nextChest = travelled + CHEST_AFTER;
		}

		/**
		 * @param keyHeld whether the player has an unused key
		 * @param r       random 0..1, sets how far the next one of this kind is
		 * @return what to place on the next stretch of slope, or -1 for nothing
		 */
		public int pick(boolean keyHeld, float r) {
			final float spread = 0.7f + 0.6f * r;
			if (keyHeld && travelled >= nextChest) {
				nextChest = travelled + CHEST_AGAIN;
				return CHEST;
			}
			if (!keyHeld && travelled >= nextKey) {
				nextKey = travelled + KEY_EVERY * spread;
				return KEY;
			}
			if (travelled >= nextLetter) {
				nextLetter = travelled + LETTER_EVERY * spread;
				return LETTER;
			}
			if (travelled >= nextGem) {
				nextGem = travelled + GEM_EVERY * spread;
				return GEM;
			}
			return -1;
		}
	}
}
