package ardash.lato;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.content.Context;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.badlogic.gdx.backends.android.AsynchronousAndroidAudio;
import com.badlogic.gdx.backends.android.AndroidAudio;

import ardash.lato.LatoGame;

/**
 * FOSS launcher — the clean flavor.
 *
 * <p>This build contains <b>no proprietary Google SDKs</b>: no Firebase Analytics, no AdMob and no
 * Play Games. The core game's analytics / ads / online-leaderboard facades are simply never given a
 * provider, so they stay at their safe no-op defaults (exactly as on desktop). Only the screenshot
 * saver — which uses the platform MediaStore, not a proprietary library — is wired.</p>
 */
public class AndroidLauncher extends AndroidApplication {

	@Override
	protected void onCreate (Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();

		// Hide the status/navigation bars for a true full-screen game view (sticky immersive).
		config.useImmersiveMode = true;

		// in-game screenshots → the gallery via MediaStore (no proprietary dependency).
		ardash.lato.utils.ScreenshotUtil.setSaver(new AndroidScreenshotSaver(this));

		FrameLayout layout = new FrameLayout(this);
		layout.addView(initializeForView(new LatoGame(), config), new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		setContentView(layout);
	}

	@Override
	public AndroidAudio createAudio(Context context, AndroidApplicationConfiguration config) {
		return new AsynchronousAndroidAudio(context, config);
	}

}
