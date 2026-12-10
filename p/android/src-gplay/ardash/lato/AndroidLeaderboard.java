package ardash.lato;

import android.app.Activity;

import com.google.android.gms.games.GamesSignInClient;
import com.google.android.gms.games.PlayGames;

import ardash.lato.utils.Leaderboard;

/**
 * Google Play Games (v2) implementation of the core {@link Leaderboard.Submitter} facade.
 *
 * <p>Play Games v2 signs the player in automatically after {@code PlayGamesSdk.initialize(...)};
 * we cache that result and only submit scores while authenticated. Every call is best-effort and
 * swallows failures (the facade also guards), so an unconfigured/offline device never affects
 * gameplay. Scores are submitted to the "Best Distance" leaderboard.</p>
 */
public class AndroidLeaderboard implements Leaderboard.Submitter {

	private static final int RC_LEADERBOARD = 9004;

	private final Activity activity;
	private final String leaderboardId;
	private volatile boolean authenticated = false;

	public AndroidLeaderboard(Activity activity, String leaderboardId) {
		this.activity = activity;
		this.leaderboardId = leaderboardId;
		// v2: initialize() already kicks off automatic sign-in; just observe the result here.
		final GamesSignInClient signInClient = PlayGames.getGamesSignInClient(activity);
		signInClient.isAuthenticated().addOnCompleteListener(task ->
			authenticated = task.isSuccessful() && task.getResult().isAuthenticated());
	}

	@Override
	public boolean isAvailable() {
		return authenticated;
	}

	@Override
	public void submitBestDistance(int meters) {
		if (!authenticated || leaderboardId == null || leaderboardId.isEmpty())
			return;
		PlayGames.getLeaderboardsClient(activity).submitScore(leaderboardId, meters);
	}

	@Override
	public void show() {
		if (leaderboardId == null || leaderboardId.isEmpty())
			return;
		PlayGames.getLeaderboardsClient(activity)
			.getLeaderboardIntent(leaderboardId)
			.addOnSuccessListener(intent -> activity.startActivityForResult(intent, RC_LEADERBOARD));
	}
}
