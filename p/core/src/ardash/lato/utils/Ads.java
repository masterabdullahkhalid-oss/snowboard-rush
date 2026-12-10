/*******************************************************************************
 * Copyright (C) 2026 KM Tech
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/
package ardash.lato.utils;

/**
 * Platform-independent, user-friendly ads facade (same no-op-safe pattern as {@link Leaderboard} /
 * {@link Analytics} / Sfx).
 *
 * <p><b>Philosophy (project rule):</b> monetization must never tire the player. Only <em>opt-in
 * rewarded</em> ads are offered — the player chooses to watch one for a benefit (revive, double
 * coins, a coin/power-up bonus). Interstitials are kept rare, never shown mid-gameplay, and can be
 * switched off entirely (see {@link Settings#isForcedAdsRemoved()}).</p>
 *
 * <p>Core game code calls these static methods without knowing about AdMob. A platform launcher may
 * register a {@link Provider} (Android does, with AdMob). Until one is registered — and whenever ads
 * are disabled or no ad is loaded — every call is a safe no-op: {@link #isRewardedReady()} returns
 * false (so the opt-in UI simply never appears) and {@link #showRewarded} immediately reports
 * "unavailable" without granting anything. Desktop and unconfigured builds run unchanged.</p>
 *
 * <p><b>Threading:</b> the platform provider guarantees {@link RewardCallback} runs on the render
 * (GL) thread, so callbacks may touch game state directly.</p>
 */
public final class Ads {

	/** The benefit a player opted in to watch an ad for. */
	public enum Reward {
		/**
		 * Continue the crashed run. NOTE: the in-game <em>action</em> for a revive (restoring the
		 * physics body to a riding state mid-run) is intentionally not wired yet — it is physics-
		 * sensitive and needs on-device iteration. The reward type exists so the plumbing is complete.
		 */
		REVIVE,
		/** Bank this run's collected coins a second time. */
		DOUBLE_COINS,
		/** Grant a flat coin bonus. */
		COIN_BONUS
	}

	/** Outcome of an opt-in rewarded-ad flow. Exactly one method is called, on the render thread. */
	public interface RewardCallback {
		/** The ad was watched to completion — grant the {@code reward}. */
		void onRewardEarned(Reward reward);
		/** No ad was available, or it was dismissed before completion — grant nothing. */
		void onUnavailable();
	}

	/** Platform hook. Implemented per-platform (Android = AdMob); registered via {@link #setProvider}. */
	public interface Provider {
		/** @return true only when an opt-in rewarded ad is loaded and can be shown right now. */
		boolean isRewardedReady();
		/** Show a rewarded ad; invoke {@code cb} on the render thread with the outcome. */
		void showRewarded(Reward reward, RewardCallback cb);
		/** Show a brief interstitial if one is ready. Caller must never invoke this mid-gameplay. */
		void showInterstitial();
	}

	private static Provider provider; // null => no-op (desktop / unconfigured)

	private Ads() {}

	public static void setProvider(Provider p) {
		provider = p;
	}

	/** True when an opt-in rewarded ad can actually be shown now (gate the "watch ad" UI on this). */
	public static boolean isRewardedReady() {
		try {
			return provider != null && provider.isRewardedReady();
		} catch (RuntimeException ignored) {
			return false;
		}
	}

	/**
	 * Offer an opt-in rewarded ad for {@code reward}. When no ad is available (the common case while
	 * ads are disabled) the callback's {@link RewardCallback#onUnavailable()} is invoked and nothing
	 * is granted. Never let an ad hiccup affect gameplay.
	 */
	public static void showRewarded(Reward reward, RewardCallback cb) {
		if (provider == null) {
			if (cb != null)
				cb.onUnavailable();
			return;
		}
		try {
			provider.showRewarded(reward, cb);
		} catch (RuntimeException ignored) {
			if (cb != null)
				cb.onUnavailable();
		}
	}

	/**
	 * Show a sparing interstitial (between runs only) — a no-op when no provider, when ads are
	 * disabled, or when the player has removed forced ads. Never call this during gameplay.
	 */
	public static void showInterstitial() {
		if (provider == null || ardash.lato.Settings.isForcedAdsRemoved())
			return;
		try {
			provider.showInterstitial();
		} catch (RuntimeException ignored) {
		}
	}
}
