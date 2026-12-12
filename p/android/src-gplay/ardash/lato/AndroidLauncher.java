package ardash.lato;

import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.badlogic.gdx.backends.android.AsynchronousAndroidAudio;
import com.badlogic.gdx.backends.android.AndroidAudio;

import android.content.Context;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.games.PlayGamesSdk;
import com.google.firebase.analytics.FirebaseAnalytics;

import ardash.lato.LatoGame;

public class AndroidLauncher extends AndroidApplication {

	// Master switch for showing ads. Kept false so NO ads (incl. Google "Test Ad")
	// appear to users. Set true AFTER replacing the test IDs below with your own
	// real AdMob ad unit IDs, when you want real (revenue) ads to show.
	private static final boolean ADS_ENABLED = false;

	// TODO: these are Google's official AdMob TEST ad unit IDs.
	// Replace them with your own real ad unit IDs (from the AdMob console) before release.
	private static final String BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111";
	private static final String INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712";
	private static final String REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917";

	private FirebaseAnalytics firebaseAnalytics;
	private InterstitialAd interstitialAd;

	@Override
	protected void onCreate (Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();

		// Hide the status/navigation bars for a true full-screen game view
		// (sticky immersive). Combined with the NoTitle fullscreen GdxTheme this
		// removes the top black title bar and system bars so the game fills the screen.
		config.useImmersiveMode = true;

		firebaseAnalytics = FirebaseAnalytics.getInstance(this);

		// route the core game's analytics events (run_end, crash, …) to Firebase for later balancing
		ardash.lato.utils.Analytics.setTracker(new AndroidAnalyticsTracker(firebaseAnalytics));

		// Play Games Services (v2): auto sign-in + online leaderboard. submitBestDistance() is a safe
		// no-op until the player is signed in (PGS project must be published + credentials configured).
		PlayGamesSdk.initialize(this);
		ardash.lato.utils.Leaderboard.setSubmitter(
				new AndroidLeaderboard(this, getString(R.string.leaderboard_best_distance)));

		// in-game screenshots (F12 on desktop / "Save screenshot" on the pause screen) go to the
		// gallery via MediaStore on Android, no runtime permission needed
		ardash.lato.utils.ScreenshotUtil.setSaver(new AndroidScreenshotSaver(this));

		// Keep the SDK initialized so everything stays wired for later. When ADS are
		// enabled, also preload the interstitial. No ads are displayed while disabled.
		MobileAds.initialize(this, initializationStatus -> {
			if (ADS_ENABLED) loadInterstitialAd();
			// opt-in rewarded ads (revive / double-coins / bonus). Preloads only when ADS_ENABLED;
			// stays a safe no-op otherwise, so the in-game "watch ad" offer simply never appears.
			ardash.lato.utils.Ads.setProvider(new AndroidRewardedAds(this, ADS_ENABLED, REWARDED_AD_UNIT_ID));
		});

		FrameLayout layout = new FrameLayout(this);
		final LatoGame game = new LatoGame();
		game.cloudSave = new GpgsCloudSave(this); // P5: GPGS cloud save
		layout.addView(initializeForView(game, config), new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Banner ad only added to the screen when ads are enabled (no test ads for users).
		if (ADS_ENABLED) {
			AdView bannerAd = new AdView(this);
			bannerAd.setAdSize(AdSize.BANNER);
			bannerAd.setAdUnitId(BANNER_AD_UNIT_ID);
			bannerAd.loadAd(new AdRequest.Builder().build());

			FrameLayout.LayoutParams bannerParams = new FrameLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			bannerParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
			layout.addView(bannerAd, bannerParams);
		}

		setContentView(layout);
	}

	private void loadInterstitialAd() {
		InterstitialAd.load(this, INTERSTITIAL_AD_UNIT_ID, new AdRequest.Builder().build(),
				new InterstitialAdLoadCallback() {
					@Override
					public void onAdLoaded(InterstitialAd ad) {
						interstitialAd = ad;
					}

					@Override
					public void onAdFailedToLoad(LoadAdError loadAdError) {
						interstitialAd = null;
					}
				});
	}

	/** Call this from game code (e.g. on game-over) to show a full-screen interstitial, if one is ready. */
	public void showInterstitialAd() {
		if (!ADS_ENABLED) return;
		if (interstitialAd != null) {
			interstitialAd.show(this);
			interstitialAd = null;
			loadInterstitialAd();
		}
	}

	@Override
	public AndroidAudio createAudio(Context context, AndroidApplicationConfiguration config) {
		return new AsynchronousAndroidAudio(context, config);
	}

}
