package ardash.lato.meta;

/** Things the mountain does now and then. Riding one out pays; nothing here can hurt. Pure Java. */
public final class Events {

	public static final int NONE = -1, STORM = 0, AVALANCHE = 1, METEORS = 2, CAVE = 3;
	public static final String[] NAME = { "Snow storm", "Avalanche", "Meteor shower", "Ice cave" };
	public static final int[] SECONDS = { 14, 12, 12, 10 };
	public static final int[] REWARD = { 100, 150, 60, 100 };
	private static final int[][] LAND = { { AVALANCHE, METEORS }, { STORM, METEORS }, { METEORS, STORM },
			{ CAVE, STORM } };
	public static final int FIRST = 400, GAP = 500, GAP_SPREAD = 300;

	private int kind = NONE;
	private float left;
	private float nextAt = FIRST;
	private int survived;

	/** The event going on, or {@link #NONE}. */
	public int kind() {
		return kind;
	}

	/** 0 at the start of the running event, 1 at its end. */
	public float progress() {
		return kind == NONE ? 0f : 1f - left / SECONDS[kind];
	}

	/** How strong the weather of it looks right now: fades in and out. */
	public float strength() {
		if (kind == NONE)
			return 0f;
		return Math.max(0f, Math.min(1f, Math.min(SECONDS[kind] - left, left) / 2f));
	}

	public int survived() {
		return survived;
	}

	/**
	 * One frame of riding.
	 *
	 * @return the event that has just been ridden out, or {@link #NONE}
	 */
	public int update(float delta, float metres, float roll) {
		if (kind == NONE) {
			if (metres >= nextAt)
				start(LAND[World.biomeAt(metres)][roll < 0.5f ? 0 : 1], metres, roll);
			return NONE;
		}
		left -= delta;
		if (left > 0f)
			return NONE;
		final int done = kind;
		kind = NONE;
		survived++;
		return done;
	}

	public void start(int which, float metres, float roll) {
		kind = which;
		left = SECONDS[which];
		nextAt = metres + GAP + (int) (Math.max(0f, Math.min(1f, roll)) * GAP_SPREAD);
	}
}
