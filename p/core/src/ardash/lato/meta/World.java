package ardash.lato.meta;

/**
 * Where in the world the rider is: four lands that follow each other every {@link #SPAN} metres, what lives in
 * each, and how far apart the living things are placed. Pure Java.
 */
public final class World {

	public static final int PEAKS = 0, FOREST = 1, VILLAGE = 2, ICE = 3, TUNDRA = 4, GLACIER = 5;
	public static final String[] NAME = { "Snow Peaks", "Alpine Forest", "Mountain Village", "Frozen Canyon", "Arctic Tundra", "Crystal Glacier" };
	public static final int SPAN = 1000;

	public static final int NONE = -1, DEER = 0, HARE = 1, FOX = 2, GOAT = 3, SNOWMAN = 4, SKIER = 5, FLAG = 6, BRIDGE = 7, WOLF = 8, BEAR = 9, POLAR_BEAR = 10, DOG = 11, SHEEP = 12, PENGUIN = 13,
			BIRD = 14, CAMPFIRE = 15, DIGGER = 16, CHOPPER = 17, WALKER = 18, CHILD = 19;
	public static final int PROPS = 20;

	/** The people who live in the houses; they stand where they are put. */
	public static boolean isPerson(int kind) {
		return kind >= DIGGER && kind <= CHILD;
	}
	private static final int[][] LIVES = { { HARE, GOAT, WOLF, SKIER, BIRD, FLAG, CHOPPER },
			{ DEER, FOX, BEAR, HARE, WOLF, BIRD, CAMPFIRE }, { DOG, SHEEP, SNOWMAN, SKIER, SHEEP, BIRD, BRIDGE, CAMPFIRE, WALKER, CHILD, DIGGER },
			{ PENGUIN, POLAR_BEAR, FOX, PENGUIN, GOAT, PENGUIN },
			{ POLAR_BEAR, WOLF, HARE, BIRD, POLAR_BEAR },
			{ PENGUIN, POLAR_BEAR, PENGUIN, BIRD, GOAT } };
	/** The least room between two living things. */
	public static final float ROOM = 36f;

	/** How many of a kind turn up together. */
	public static int herd(int kind, float roll) {
		if (kind == BIRD)
			return 4 + (int) (roll * 3f);
		if (kind == DEER || kind == HARE || kind == SHEEP || kind == PENGUIN)
			return 1 + (int) (roll * 2.6f);
		return 1;
	}

	private float lastAt;

	public static int biomeAt(float metres) {
		return (int) (Math.max(0f, metres) / SPAN) % NAME.length;
	}

	/** Extra trees to plant behind a section in this land. */
	public static int trees(int biome) {
		return biome == FOREST ? 5 : biome == ICE || biome == TUNDRA || biome == GLACIER ? 0 : biome == VILLAGE ? 1 : 0;
	}

	/** What to put at {@code metres}, or {@link #NONE} when it is too soon after the last one. */
	public int propAt(float metres, float roll) {
		if (metres - lastAt < ROOM)
			return NONE;
		lastAt = metres;
		final int[] here = LIVES[biomeAt(metres)];
		return here[Math.min(here.length - 1, (int) (Math.max(0f, roll) * here.length))];
	}
}
