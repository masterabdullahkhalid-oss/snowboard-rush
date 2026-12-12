package ardash.lato.meta;

/**
 * The power-ups of one run: which are on, for how long, and how they combine. Pure Java, so the stacking
 * rules run in logic-test.
 * <ul>
 * <li>At most {@link #MAX_TIMED} timed power-ups at once; a third replaces the one with the least time left.</li>
 * <li>Collecting one that is already on refreshes its time, it never adds up.</li>
 * <li>The shield is held until a rock takes it and does not use a timed place. While invincible, a rock hit
 * leaves the shield untouched.</li>
 * <li>Coins are never worth more than {@link #MAX_COIN_MULTIPLIER} times their value.</li>
 * </ul>
 */
public final class PowerUps {

	public static final int FRENZY = 0, SHIELD = 1, MAGNET = 2, DOUBLE = 3, INVINCIBLE = 4, GOLDEN = 5, TURBO = 6,
			SUPER_JUMP = 7, GLIDER = 8; // C6: glider — brief soar, ignores terrain below
	public static final int COUNT = 9;
	/** Turbo rides this much faster; it winds up and down over one second. Checked in phys-test. */
	public static final float TURBO_BOOST = 1.2f;
	/** Super jump goes this much higher. Checked in phys-test. */
	public static final float SUPER_JUMP_HEIGHT = 1.35f;
	public static final int MAX_TIMED = 2;
	public static final int MAX_COIN_MULTIPLIER = 4;
	/** How near (metres) a coin must be for the magnet to catch it. */
	public static final float MAGNET_RADIUS = 4f;

	/** Seconds a collected power-up lasts; 0 for the shield, which waits for a hit. */
	public static float duration(int kind) {
		switch (kind) {
		case FRENZY:
		case MAGNET:
		case GOLDEN:
		case SUPER_JUMP:
			return 8f;
		case DOUBLE:
			return 10f;
		case INVINCIBLE:
		case TURBO:
			return 5f;
		case GLIDER:
			return 6f;
		default:
			return 0f;
		}
	}

	private final float[] left = new float[COUNT], total = new float[COUNT];
	private boolean shield;
	private float boost = 1f;

	public void clear() {
		for (int i = 0; i < COUNT; i++)
			left[i] = total[i] = 0f;
		shield = false;
		boost = 1f;
	}

	public void activate(int kind, float seconds) {
		if (kind == SHIELD) {
			shield = true;
			return;
		}
		if (left[kind] <= 0f && timedCount() >= MAX_TIMED) {
			int oldest = -1;
			for (int i = 0; i < COUNT; i++)
				if (left[i] > 0f && (oldest < 0 || left[i] < left[oldest]))
					oldest = i;
			left[oldest] = 0f;
		}
		left[kind] = Math.max(left[kind], seconds);
		total[kind] = left[kind];
	}

	/** Run the timers down; returns a bit for every kind that ran out just now. */
	public int tick(float delta) {
		int ended = 0;
		final float ramp = (TURBO_BOOST - 1f) * delta;
		boost = left[TURBO] > delta ? Math.min(TURBO_BOOST, boost + ramp) : Math.max(1f, boost - ramp);
		for (int i = 0; i < COUNT; i++) {
			if (left[i] <= 0f)
				continue;
			left[i] -= delta;
			if (left[i] <= 0f) {
				left[i] = 0f;
				ended |= 1 << i;
			}
		}
		return ended;
	}

	public boolean isActive(int kind) {
		return kind == SHIELD ? shield : left[kind] > 0f;
	}

	public float secondsLeft(int kind) {
		return left[kind];
	}

	/** Time left as 0..1, for the draining ring; a held shield is 1. */
	public float fraction(int kind) {
		if (kind == SHIELD)
			return shield ? 1f : 0f;
		return left[kind] <= 0f || total[kind] <= 0f ? 0f : left[kind] / total[kind];
	}

	public int timedCount() {
		int n = 0;
		for (int i = 0; i < COUNT; i++)
			if (left[i] > 0f)
				n++;
		return n;
	}

	/**
	 * A rock has been hit. Returns what saved the rider ({@link #INVINCIBLE} or {@link #SHIELD}, which is
	 * then used up), or -1 for a crash.
	 */
	public int absorbRockHit() {
		if (left[INVINCIBLE] > 0f)
			return INVINCIBLE;
		if (shield) {
			shield = false;
			return SHIELD;
		}
		return -1;
	}

	/** What the riding speed is multiplied by right now (1 without turbo). */
	public float speedBoost() {
		return boost;
	}

	/** What the jump height is multiplied by right now. */
	public float jumpHeightFactor() {
		return left[SUPER_JUMP] > 0f ? SUPER_JUMP_HEIGHT : 1f;
	}

	/** What a coin's worth is multiplied by right now. */
	public int coinMultiplier(boolean permanentDoubler) {
		final boolean doubled = left[DOUBLE] > 0f || left[GOLDEN] > 0f;
		return Math.min(MAX_COIN_MULTIPLIER,
				Rules.coinValue(left[FRENZY] > 0f, permanentDoubler) * (doubled ? 2 : 1));
	}

	/**
	 * Decides when an orb appears in the world: 6% of terrain sections, at least {@link #GAP} seconds apart,
	 * and no kind twice within {@link #REPEAT} seconds.
	 */
	public static final class Spawner {
		public static final float CHANCE = 0.06f, GAP = 25f, REPEAT = 60f, FIRST = 8f;
		private static final float[] WEIGHT = { 0.17f, 0.17f, 0.14f, 0.12f, 0.09f, 0.08f, 0.09f, 0.08f, 0.06f }; // C6 GLIDER rare

		private final float[] seen = new float[COUNT];
		private float time, next = FIRST;

		public Spawner() {
			for (int i = 0; i < COUNT; i++)
				seen[i] = -REPEAT;
		}

		public void tick(float delta) {
			time += delta;
		}

		/**
		 * @param roll  random 0..1: whether this section gets an orb
		 * @param which random 0..1: which kind
		 * @return the kind to place, or -1 for none
		 */
		public int pick(float roll, float which) {
			if (time < next || roll >= CHANCE)
				return -1;
			float sum = 0f;
			for (int i = 0; i < COUNT; i++)
				if (time - seen[i] >= REPEAT)
					sum += WEIGHT[i];
			float at = which * sum;
			for (int i = 0; i < COUNT; i++) {
				if (time - seen[i] < REPEAT)
					continue;
				at -= WEIGHT[i];
				if (at <= 0f) {
					seen[i] = time;
					next = time + GAP;
					return i;
				}
			}
			return -1;
		}
	}
}
