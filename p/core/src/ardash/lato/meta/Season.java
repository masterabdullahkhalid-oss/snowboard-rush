package ardash.lato.meta;

/** Weeks of the year with something to celebrate: runs bring a fifth more coins. Pure Java. */
public final class Season {

	public static final String[] NAME = { "Winter Festival", "Spring Melt", "Summer Glacier", "Spooky Nights" };

	private Season() {
	}

	/** The event running on this date, or null. {@code month} is 1..12. */
	public static String on(int month, int day) {
		final int d = month * 100 + day;
		if (d >= 1215 || d <= 106)
			return NAME[0];
		if (d >= 320 && d <= 410)
			return NAME[1];
		if (d >= 620 && d <= 715)
			return NAME[2];
		if (d >= 1025 && d <= 1102)
			return NAME[3];
		return null;
	}

	/** The extra coins a run earns while {@code event} is on. */
	public static int bonus(String event, int coins) {
		return event == null ? 0 : Math.max(0, coins) / 5;
	}
}
