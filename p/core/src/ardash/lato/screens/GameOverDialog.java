package ardash.lato.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import ardash.gdx.scenes.scene2d.ui.ShadowLabel;
import com.badlogic.gdx.utils.Align;

import ardash.gdx.scenes.scene2d.ui.AdvancedDialog;
import ardash.lato.A;
import ardash.lato.A.ARAsset;
import ardash.lato.actors.StageAccessor;

public class GameOverDialog extends AdvancedDialog implements StageAccessor{

	/** true when this run set a new best distance — triggers the confetti celebration in {@link #show(Stage)}. */
	private ardash.lato.ui.ResultsCard card;
	private final boolean newBest;

	public GameOverDialog(String causeOfDeath, int distance) {
		super();
		setTouchable(Touchable.disabled);
		final ardash.lato.GameManager gm = getGameManager();
		final int coins = gm.getCoinsPickedUpThisRound();
		// record the run first, so the card shows the updated best, totals and mission progress
		final int previousBest = gm.getBestDistance();
		newBest = gm.submitRunResult(distance, coins);

		final ardash.lato.ui.ResultsCard.Data d = new ardash.lato.ui.ResultsCard.Data();
		d.title = ardash.lato.utils.Txt.get("gameover.title", "Game Over").toUpperCase();
		d.cause = causeOfDeath;
		d.distance = distance;
		d.newBest = newBest;
		final int over = distance - previousBest;
		d.bestLine = newBest
				? ardash.lato.utils.Txt.get("gameover.newbest", "New best distance!")
						+ (previousBest > 0 ? "  +" + over + " m" : "")
				: "Best " + gm.getBestDistance() + " m  (" + over + " m)";
		// what this run did and brought in
		final int seconds = gm.getRunSeconds();
		final StringBuilder run = new StringBuilder();
		run.append(seconds / 60).append(':').append(seconds % 60 < 10 ? "0" : "").append(seconds % 60);
		if (gm.getPerfectLandings() > 0)
			run.append("   |   Perfect ").append(gm.getPerfectLandings());
		if (gm.getBestCombo() > 1)
			run.append("   |   Combo x").append(gm.getBestCombo());
		if (gm.getRunGems() > 0)
			run.append("   |   +").append(gm.getRunGems()).append(" gems");
		if (gm.getRunStars() > 0)
			run.append("   |   +").append(gm.getRunStars()).append(" stars");
		if (gm.getGoal() != null)
			run.append("   |   ").append(gm.getGoal().state() == ardash.lato.meta.RunGoal.WON ? "Goal reached" : "Goal missed");
		if (gm.getWeeklyDone() > 0)
			run.append("   |   Weekly +").append(gm.getWeeklyDone());
		if (gm.getSeasonBonus() > 0)
			run.append("   |   ").append(gm.season()).append(" +").append(gm.getSeasonBonus());
		if (gm.getJourneyPaid() > 0)
			run.append("   |   Expedition +").append(gm.getJourneyPaid());
		d.runLine = run.toString();
		// run statistics, from the real sampled values
		d.statValues = new String[] { String.valueOf(coins), String.valueOf(gm.getMaxSpeedKmh()),
				String.valueOf(gm.getAvgSpeedKmh()), String.valueOf(gm.getRunScore()) };
		d.statLabels = new String[] { "Coins", "Top km/h", "Avg km/h", "Trick score" };

		final int missionReward = gm.getLastRunMissionReward();
		d.missionsTitle = ardash.lato.utils.Txt.get("mission.title", "Daily missions").toUpperCase()
				+ (missionReward > 0 ? "   +" + missionReward + " COINS" : "");
		final ardash.lato.utils.Missions.Mission[] missions = ardash.lato.utils.Missions.todays();
		d.missionTexts = new String[missions.length];
		d.missionCounts = new String[missions.length];
		d.missionDone = new float[missions.length];
		for (int i = 0; i < missions.length; i++) {
			d.missionTexts[i] = missions[i].describe();
			d.missionCounts[i] = missions[i].done ? "DONE" : missions[i].progress + " / " + missions[i].target;
			d.missionDone[i] = missions[i].done ? 1f : missions[i].progress / (float) Math.max(1, missions[i].target);
		}

		// M8: show the next incomplete goal so the player has a concrete target
		d.nextGoal = ardash.lato.meta.Goals.nextGoalHint();
		// O4: "What's new" banner — shown once after first play following a fresh install / update
		if (!com.badlogic.gdx.Gdx.app.getPreferences("lato_meta").getBoolean("whatsNewSeen_1_3", false)) {
			com.badlogic.gdx.Gdx.app.getPreferences("lato_meta").putBoolean("whatsNewSeen_1_3", true).flush();
			d.whatsNew = "NEW in 1.3: Goals system, 40 badges, snap tricks + grind rails!";
		}
		// N6: bank coins line
		d.bankLine = "Banked  +" + gm.getLastRunBankCoins() + " coins  (total " + gm.getTotalCoins() + ")";
		d.grade = gm.getRunGrade(distance);
		d.rankName = d.grade >= 3 ? ardash.lato.utils.Txt.get("rank.gold", "Rank: GOLD")
				: (d.grade == 2 ? ardash.lato.utils.Txt.get("rank.silver", "Rank: SILVER")
						: ardash.lato.utils.Txt.get("rank.bronze", "Rank: BRONZE"));
		final int streak = ardash.lato.utils.LoginStreak.getStreak();
		d.footer = "Gems " + gm.getWallet().gems() + "   |   "
				+ "Total coins " + gm.getTotalCoins()
				+ (streak > 1 ? "   |   " + ardash.lato.utils.Txt.get("streak.label", "Day streak") + " " + streak : "");
		card = new ardash.lato.ui.ResultsCard(d, com.badlogic.gdx.Gdx.graphics.getWidth(),
				com.badlogic.gdx.Gdx.graphics.getHeight());
		getContentTable().add(card);
	}

	@Override
	public Dialog show(Stage stage) {
		final Dialog d = super.show(stage); // default centered fade-in
		if (newBest)
			ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.HIGHSCORE); // celebratory sting for a new record (plays regardless of reduce-motion)
		addButtons(stage);
		offerDoubleCoinsAd(stage); // opt-in "watch ad → double coins" (only if a rewarded ad is actually ready; dormant otherwise)
		// add a subtle pop: scale up from small to full, overshooting slightly (skipped under reduce-motion)
		if (!ardash.lato.Settings.isReduceMotion()) {
			setTransform(true);
			setOrigin(Align.center);
			setScale(0.85f);
			addAction(Actions.scaleTo(1f, 1f, 0.3f, Interpolation.swingOut));
			if (newBest)
				spawnConfetti(stage); // celebrate a new record
		}
		return d;
	}

	/** Play again, menu, garage and missions along the bottom of the card; a tap elsewhere goes to the title. */
	private void addButtons(Stage stage) {
		final String[] names = { "Menu", "Play again", "Garage", "Missions" };
		final int[] after = { GameScreen.AFTER_TITLE, GameScreen.AFTER_PLAY, GameScreen.AFTER_GARAGE,
				GameScreen.AFTER_MISSIONS };
		final float u = stage.getHeight() / 100f, inner = card.getPrefWidth() - 6f * u;
		final float w = (inner - 3f * u) / 4f, left = (stage.getWidth() - inner) * 0.5f;
		final float bottom = (stage.getHeight() - card.getPrefHeight()) * 0.5f + 2.2f * u;
		for (int i = 0; i < names.length; i++) {
			final int choice = after[i];
			final ardash.lato.ui.SettingRow button = new ardash.lato.ui.SettingRow("", "-");
			button.setText(names[i]);
			button.setBounds(left + i * (w + u), bottom, w, 6.5f * u);
			button.getColor().a = 0f;
			button.setTouchable(Touchable.disabled); // not under a finger that is still tapping to jump
			button.addAction(Actions.sequence(Actions.delay(0.4f), Actions.touchable(Touchable.enabled),
					Actions.fadeIn(0.25f)));
			button.addListener(new com.badlogic.gdx.scenes.scene2d.InputListener() {
				@Override
				public boolean touchDown(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y,
						int pointer, int b) {
					ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.UI_TAP); // A6
					getGameScreen().restartRun(choice);
					return true;
				}
			});
			stage.addActor(button);
		}
	}

	/**
	 * If (and only if) an opt-in rewarded ad is actually loaded, show a tappable "watch ad → double
	 * coins" offer near the bottom of the game-over screen. It is a separate stage actor (NOT part of
	 * the touch-disabled dialog) added above the restart handler, so tapping it consumes the touch
	 * instead of restarting the run. Fully dormant whenever ads are disabled/unavailable
	 * ({@link ardash.lato.utils.Ads#isRewardedReady()} is false — the common case).
	 */
	private void offerDoubleCoinsAd(final Stage stage) {
		if (!ardash.lato.utils.Ads.isRewardedReady())
			return;
		final Label adBtn = new ShadowLabel(ardash.lato.utils.Txt.get("gameover.double", "[ Double coins - watch ad ]"),
				A.LabelStyleAsset.SMALL_TEXT.style);
		adBtn.setAlignment(Align.center);
		adBtn.setWidth(stage.getWidth());
		adBtn.setPosition(0f, stage.getHeight() * 0.16f);
		adBtn.setTouchable(Touchable.enabled);
		adBtn.addListener(new com.badlogic.gdx.scenes.scene2d.InputListener() {
			@Override
			public boolean touchDown(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y, int pointer, int button) {
				adBtn.setTouchable(Touchable.disabled); // guard against double taps while the ad opens
				ardash.lato.utils.Ads.showRewarded(ardash.lato.utils.Ads.Reward.DOUBLE_COINS, new ardash.lato.utils.Ads.RewardCallback() {
					@Override
					public void onRewardEarned(ardash.lato.utils.Ads.Reward reward) {
						final int bonus = getGameManager().grantDoubleRunCoins();
						adBtn.setText("+" + bonus + " coins!");
						adBtn.addAction(Actions.sequence(Actions.delay(1.4f), Actions.fadeOut(0.3f), Actions.removeActor()));
					}
					@Override
					public void onUnavailable() {
						adBtn.remove(); // no ad ready / dismissed early — quietly drop the offer, run restarts on next tap
					}
				});
				return true; // consume so the tap doesn't fall through to "tap anywhere to play again"
			}
		});
		stage.addActor(adBtn);
	}

	/**
	 * A one-shot confetti burst for a new-best run: small coloured quads that fall from the top with a
	 * little horizontal drift and fade out, then remove themselves. Lives directly on the stage (above the
	 * dialog), uses the proven FOG_PIX quad + scene2d-Actions pattern — no physics/camera involvement.
	 * Caller gates this on !reduce-motion.
	 */
	private void spawnConfetti(final Stage stage) {
		final float w = stage.getWidth();
		final float h = stage.getHeight();
		final Color[] palette = {
			new Color(1f, 0.84f, 0.25f, 1f),   // gold
			new Color(0.33f, 0.88f, 1f, 1f),   // cyan
			new Color(1f, 0.45f, 0.65f, 1f),   // pink
			new Color(0.55f, 0.95f, 0.5f, 1f), // green
			new Color(1f, 1f, 1f, 1f),         // white
		};
		final int count = 28;
		for (int i = 0; i < count; i++) {
			final Image c = new Image(A.getTextureRegion(ARAsset.FOG_PIX));
			c.setColor(palette[i % palette.length]);
			final float size = MathUtils.random(5f, 11f);
			c.setSize(size, size);
			// start spread across the width, just above the top edge (staggered)
			final float startX = MathUtils.random(w * 0.2f, w * 0.8f);
			c.setPosition(startX, h + MathUtils.random(0f, h * 0.25f));
			c.setTouchable(Touchable.disabled);
			final float fall = h * MathUtils.random(0.9f, 1.3f);
			final float drift = MathUtils.random(-w * 0.12f, w * 0.12f);
			final float dur = MathUtils.random(1.4f, 2.2f);
			c.addAction(Actions.sequence(
				Actions.delay(MathUtils.random(0f, 0.5f)),
				Actions.parallel(
					Actions.moveBy(drift, -fall, dur, Interpolation.pow2In),
					Actions.sequence(Actions.delay(dur * 0.55f), Actions.fadeOut(dur * 0.45f))),
				Actions.removeActor()));
			stage.addActor(c);
		}
	}

}
