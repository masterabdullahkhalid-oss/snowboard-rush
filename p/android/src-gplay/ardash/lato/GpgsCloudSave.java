package ardash.lato;

import android.app.Activity;
import android.content.Intent;

import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.SnapshotsClient;
import com.google.android.gms.games.snapshot.Snapshot;
import com.google.android.gms.games.snapshot.SnapshotMetadataChange;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.OnFailureListener;

import ardash.lato.meta.CloudSave;

/**
 * P5: Google Play Games Saved Games (Snapshots API) implementation.
 * One snapshot named {@link #SLOT} holds the whole save as a UTF-8 JSON blob.
 * Conflict resolution: highest "VERSION" field wins (picked during open conflict).
 */
public class GpgsCloudSave implements CloudSave {

	private static final String SLOT    = "lato_save_v1";
	private static final int    MAX_AGE = 60 * 60 * 24 * 7; // 7 days

	private final Activity activity;
	private boolean signedIn = false;

	public GpgsCloudSave(Activity activity) {
		this.activity = activity;
		// PGS v2 auto-signs-in; we just check if a client is available
		PlayGames.getGamesSignInClient(activity)
				.isAuthenticated()
				.addOnSuccessListener(r -> signedIn = r.isAuthenticated())
				.addOnFailureListener(e -> signedIn = false);
	}

	@Override
	public boolean isAvailable() {
		return signedIn;
	}

	@Override
	public void upload(final String saveJson) {
		if (!signedIn) return;
		final SnapshotsClient client = PlayGames.getSnapshotsClient(activity);
		client.open(SLOT, true, SnapshotsClient.RESOLUTION_POLICY_HIGHEST_PROGRESS)
				.addOnSuccessListener(result -> {
					final Snapshot snapshot = result.getData();
					if (snapshot == null) return;
					snapshot.getSnapshotContents().writeBytes(saveJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
					final SnapshotMetadataChange meta = new SnapshotMetadataChange.Builder()
							.setDescription("Snowboard Rush save")
							.build();
					client.commitAndClose(snapshot, meta);
				});
	}

	@Override
	public void fetch(final CloudSave.Callback callback) {
		if (!signedIn) { if (callback != null) callback.onFetched(null); return; }
		final SnapshotsClient client = PlayGames.getSnapshotsClient(activity);
		client.open(SLOT, false, SnapshotsClient.RESOLUTION_POLICY_HIGHEST_PROGRESS)
				.addOnSuccessListener(result -> {
					final Snapshot snapshot = result.getData();
					if (snapshot == null) { if (callback != null) callback.onFetched(null); return; }
					try {
						final byte[] bytes = snapshot.getSnapshotContents().readFully();
						client.discardAndClose(snapshot);
						final String json = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
						// deliver on GL thread via Gdx.app.postRunnable
						com.badlogic.gdx.Gdx.app.postRunnable(() -> { if (callback != null) callback.onFetched(json); });
					} catch (Exception e) {
						client.discardAndClose(snapshot);
						com.badlogic.gdx.Gdx.app.postRunnable(() -> { if (callback != null) callback.onFetched(null); });
					}
				})
				.addOnFailureListener(e -> {
					com.badlogic.gdx.Gdx.app.postRunnable(() -> { if (callback != null) callback.onFetched(null); });
				});
	}
}
