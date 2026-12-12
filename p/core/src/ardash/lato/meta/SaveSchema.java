package ardash.lato.meta;

import java.util.ArrayList;
import java.util.List;

/**
 * The versioned save. Every value that would hurt to lose has a second copy ({@code key_bak}).
 * {@link #open} runs once at start-up: it brings an old save up to date and repairs damaged values
 * from their copy, or sets them to zero. It never throws.
 */
public final class SaveSchema {

	public static final int VERSION = 2;

	public static final String VERSION_KEY = "schemaVersion";
	public static final String BEST_DISTANCE = "bestDistance";
	public static final String BEST_SCORE = "bestScore";
	public static final String TOTAL_COINS = "totalCoins";   // lifetime, never goes down
	public static final String WALLET_COINS = "walletCoins"; // what can still be spent
	public static final String GEMS = "gems";
	public static final String STARS = "stars";

	private static final String BACKUP = "_bak";

	/** Bring the save to the current version. Returns a note for every value that had to be repaired. */
	public static List<String> open(SaveStore s) {
		final List<String> notes = new ArrayList<String>();
		final boolean versioned = s.has(VERSION_KEY) && readOr(s, VERSION_KEY, false, -1) >= VERSION;

		repair(s, BEST_DISTANCE, false, 0, notes);
		repair(s, BEST_SCORE, false, 0, notes);
		final long total = repair(s, TOTAL_COINS, true, 0, notes);
		// a save from before the wallet: everything ever collected is still unspent
		repair(s, WALLET_COINS, true, total, notes);
		repair(s, GEMS, false, 0, notes);
		repair(s, STARS, false, 0, notes);
		for (String key : new String[] { "lettersS", "lettersR", "lettersA", "keys", "boardParts", "trailOwned",
				"postcards", "boardOwned", "boardSel", "boardLvl1", "boardLvl2", "boardLvl3", "boardLvl4", "boardLvl5",
				"charOwned", "charSel", "trailSel", "giftDay", "giftStreak", "startShield", "startMagnet",
				"winsEndless", "winsTime", "winsTrick", "winsCoin", "starEndless", "starTime", "starTrick",
				"starCoin", "winsZen", "starZen", "journeyStep", "journeyCount", "week", "week0", "week1", "week2", "weekPaid" })
			repair(s, key, false, 0, notes);

		if (!versioned) // a newer version's number is left as it is
			s.writeInt(VERSION_KEY, VERSION);
		s.flush();
		return notes;
	}

	/** Make {@code key} and its copy agree on a sound value, and return it. */
	private static long repair(SaveStore s, String key, boolean isLong, long ifNew, List<String> notes) {
		final boolean present = s.has(key), copied = s.has(key + BACKUP);
		long value = present ? readOr(s, key, isLong, -1) : -1;
		if (value < 0) {
			final long copy = copied ? readOr(s, key + BACKUP, isLong, -1) : -1;
			if (copy >= 0) {
				value = copy;
				notes.add(key + ": restored from backup (" + copy + ")");
			} else if (present || copied) {
				value = 0;
				notes.add(key + ": damaged, reset to 0");
			} else {
				value = ifNew;
			}
		}
		put(s, key, isLong, value);
		return value;
	}

	/** The stored value, or {@code fallback} when it is missing, damaged or negative. */
	static long readOr(SaveStore s, String key, boolean isLong, long fallback) {
		try {
			if (!s.has(key))
				return fallback;
			final long v = isLong ? s.readLong(key) : s.readInt(key);
			return v < 0 ? fallback : v;
		} catch (RuntimeException damaged) {
			return fallback;
		}
	}

	/** Write a value and its copy. The caller flushes. */
	static void put(SaveStore s, String key, boolean isLong, long value) {
		if (isLong) {
			s.writeLong(key, value);
			s.writeLong(key + BACKUP, value);
		} else {
			final int v = (int) Math.min(Integer.MAX_VALUE, value);
			s.writeInt(key, v);
			s.writeInt(key + BACKUP, v);
		}
	}

	public static int bestDistance(SaveStore s) {
		return (int) readOr(s, BEST_DISTANCE, false, 0);
	}

	/** Note that a postcard for this milestone exists; true the first time only. */
	public static boolean firstPostcard(SaveStore s, int metres) {
		final int bit = 1 << Math.min(30, metres / 500);
		final int have = (int) readOr(s, "postcards", false, 0);
		if ((have & bit) != 0)
			return false;
		put(s, "postcards", false, have | bit);
		s.flush();
		return true;
	}

	public static int bestScore(SaveStore s) {
		return (int) readOr(s, BEST_SCORE, false, 0);
	}

	/** Keep the larger of the stored best and {@code value}; true if it is a new best. */
	public static boolean raise(SaveStore s, String key, int value) {
		if (value <= readOr(s, key, false, 0))
			return false;
		put(s, key, false, value);
		s.flush();
		return true;
	}

	/** Add to a lifetime running total (longs, never resets); returns the new total. */
	public static long tally(SaveStore s, String key, long add) {
		final long v = readOr(s, key, true, 0) + Math.max(0L, add);
		put(s, key, true, v);
		s.flush();
		return v;
	}

	/** Keep the larger of the stored value and {@code value} (longs). */
	public static long peak(SaveStore s, String key, long value) {
		final long cur = readOr(s, key, true, 0);
		if (value > cur) {
			put(s, key, true, value);
			s.flush();
		}
		return Math.max(cur, value);
	}

	/** The stored long value of a tally/peak key, or 0. */
	public static long tallyOf(SaveStore s, String key) {
		return readOr(s, key, true, 0);
	}

	/**
	 * P5: Export the full save as a compact JSON string for cloud upload.
	 * Only the keys tracked by SaveSchema are exported; settings stay local.
	 */
	public static String toJson(SaveStore s) {
		final String[] keys = { VERSION_KEY, BEST_DISTANCE, BEST_SCORE, TOTAL_COINS, WALLET_COINS, GEMS, STARS,
				"lettersS", "lettersR", "lettersA", "keys", "boardParts", "trailOwned", "postcards",
				"boardOwned", "boardSel", "boardLvl1", "boardLvl2", "boardLvl3", "boardLvl4", "boardLvl5",
				"charOwned", "charSel", "trailSel", "giftDay", "giftStreak", "startShield", "startMagnet",
				"winsEndless", "winsTime", "winsTrick", "winsCoin", "starEndless", "starTime", "starTrick",
				"starCoin", "winsZen", "starZen", "journeyStep", "journeyCount",
				"week", "week0", "week1", "week2", "weekPaid" };
		final StringBuilder sb = new StringBuilder("{");
		boolean first = true;
		for (String k : keys) {
			if (!s.has(k)) continue;
			if (!first) sb.append(',');
			first = false;
			sb.append('"').append(k).append("\":").append(s.readInt(k));
		}
		sb.append('}');
		return sb.toString();
	}

	/**
	 * P5: Import a JSON save blob (as produced by {@link #toJson}) into the store.
	 * Only values strictly greater than the local value are written, so local progress is never lost.
	 */
	public static void mergeFromJson(SaveStore s, String json) {
		if (json == null || json.isEmpty()) return;
		try {
			// minimal JSON parser — no dependency on libGDX Json (pure Java, works in unit tests)
			json = json.trim();
			if (!json.startsWith("{") || !json.endsWith("}")) return;
			final String body = json.substring(1, json.length() - 1);
			for (final String pair : body.split(",")) {
				final int colon = pair.indexOf(':');
				if (colon < 0) continue;
				final String key = pair.substring(0, colon).trim().replace("\"", "");
				final long cloudVal = Long.parseLong(pair.substring(colon + 1).trim());
				final long localVal = s.has(key) ? readOr(s, key, true, 0) : Long.MIN_VALUE;
				if (cloudVal > localVal)
					put(s, key, true, cloudVal);
			}
			s.flush();
		} catch (Exception ignored) {
			// corrupt cloud save — keep local data untouched
		}
	}

	private SaveSchema() {
	}
}
