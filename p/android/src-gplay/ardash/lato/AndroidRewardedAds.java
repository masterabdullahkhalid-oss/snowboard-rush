package ardash.lato;

import com.badlogic.gdx.Gdx;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

import ardash.lato.utils.Ads;

/**
 * AdMob-backed implementation of the core {@link Ads.Provider} — opt-in rewarded ads only.
 *
 * <p>Everything is gated by {@code adsEnabled} (the launcher's master {@code ADS_ENABLED} switch):
 * while disabled, no ad is ever loaded or shown, {@link #isRewardedReady()} stays false (so the
 * in-game "watch ad" offer never appears), and {@link #showRewarded} immediately reports
 * "unavailable". A rewarded ad is preloaded and re-loaded after each show so one is ready when the
 * player opts in.</p>
 *
 * <p>The reward is granted only on {@code onUserEarnedReward} (full watch); the {@link Ads.RewardCallback}
 * fires when the ad is dismissed, on the libGDX render thread (via {@code Gdx.app.postRunnable}), so
 * game code resumes cleanly after the full-screen ad closes.</p>
 */
public class AndroidRewardedAds implements Ads.Provider {

	private final AndroidLauncher activity;
	private final boolean adsEnabled;
	private final String rewardedUnitId;
	private RewardedAd rewardedAd;
	private boolean loading;

	public AndroidRewardedAds(AndroidLauncher activity, boolean adsEnabled, String rewardedUnitId) {
		this.activity = activity;
		this.adsEnabled = adsEnabled;
		this.rewardedUnitId = rewardedUnitId;
		if (adsEnabled)
			preload();
	}

	private void preload() {
		if (!adsEnabled || rewardedAd != null || loading)
			return;
		loading = true;
		RewardedAd.load(activity, rewardedUnitId, new AdRequest.Builder().build(),
				new RewardedAdLoadCallback() {
					@Override
					public void onAdLoaded(RewardedAd ad) {
						rewardedAd = ad;
						loading = false;
					}

					@Override
					public void onAdFailedToLoad(LoadAdError error) {
						rewardedAd = null;
						loading = false;
					}
				});
	}

	@Override
	public boolean isRewardedReady() {
		return adsEnabled && rewardedAd != null;
	}

	@Override
	public void showRewarded(final Ads.Reward reward, final Ads.RewardCallback cb) {
		if (!adsEnabled || rewardedAd == null) {
			notifyUnavailable(cb);
			return;
		}
		final RewardedAd ad = rewardedAd;
		rewardedAd = null; // consumed; a fresh one is preloaded after the ad closes
		final boolean[] earned = { false };
		ad.setFullScreenContentCallback(new FullScreenContentCallback() {
			@Override
			public void onAdDismissedFullScreenContent() {
				preload();
				if (cb != null)
					Gdx.app.postRunnable(new Runnable() {
						@Override
						public void run() {
							if (earned[0])
								cb.onRewardEarned(reward);
							else
								cb.onUnavailable();
						}
					});
			}

			@Override
			public void onAdFailedToShowFullScreenContent(AdError error) {
				preload();
				notifyUnavailable(cb);
			}
		});
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				ad.show(activity, rewardItem -> earned[0] = true);
			}
		});
	}

	@Override
	public void showInterstitial() {
		if (!adsEnabled)
			return;
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				activity.showInterstitialAd();
			}
		});
	}

	private void notifyUnavailable(final Ads.RewardCallback cb) {
		if (cb == null)
			return;
		Gdx.app.postRunnable(new Runnable() {
			@Override
			public void run() {
				cb.onUnavailable();
			}
		});
	}
}
