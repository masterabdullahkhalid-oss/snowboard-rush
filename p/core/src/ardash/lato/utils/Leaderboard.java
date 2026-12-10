package ardash.lato.utils;

/**
 * Platform-independent online-leaderboard facade (same pattern as {@link Analytics} / Sfx).
 *
 * <p>Core game code calls {@link #submitBestDistance(int)} / {@link #show()} without knowing about
 * Google Play Games. A platform launcher may register a {@link Submitter} (Android does, when Play
 * Games Services is configured); until then every call is a safe no-op, so desktop and unconfigured
 * builds run unchanged.</p>
 *
 * <p>The Android implementation is intentionally <em>not</em> wired yet: Play Games requires a real
 * Games App ID in the manifest (a wrong/placeholder value crashes the app on launch) plus a created
 * leaderboard. Register the {@link Submitter} only once those exist.</p>
 */
public final class Leaderboard {

	/** Platform hook. Implemented per-platform; registered via {@link #setSubmitter(Submitter)}. */
	public interface Submitter {
		/** Submit the player's best distance (meters) to the online leaderboard. */
		void submitBestDistance(int meters);
		/** Open the platform's leaderboard UI (e.g. the Play Games overlay). */
		void show();
		/** @return true when the player is signed in and scores can actually be submitted. */
		boolean isAvailable();
	}

	private static Submitter submitter; // null => no-op

	private Leaderboard() {}

	public static void setSubmitter(Submitter s) {
		submitter = s;
	}

	/** True when a platform leaderboard is wired AND the player is signed in. */
	public static boolean isAvailable() {
		try {
			return submitter != null && submitter.isAvailable();
		} catch (RuntimeException ignored) {
			return false;
		}
	}

	/** Submit the best distance; no-op (and swallows errors) when no leaderboard is available. */
	public static void submitBestDistance(int meters) {
		if (submitter == null || meters <= 0)
			return;
		try {
			submitter.submitBestDistance(meters);
		} catch (RuntimeException ignored) {
			// never let a leaderboard hiccup affect gameplay
		}
	}

	/** Open the leaderboard UI; no-op when none is available. */
	public static void show() {
		if (submitter == null)
			return;
		try {
			submitter.show();
		} catch (RuntimeException ignored) {
		}
	}
}
