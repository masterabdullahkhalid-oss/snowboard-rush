/*******************************************************************************
 * Copyright (C) 2020-2023 Andreas Redmer <ar-lato@abga.be>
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

package ardash.lato;

import ardash.lato.meta.PowerUps;
import ardash.lato.meta.SaveSchema;
import ardash.lato.meta.SaveStore;
import ardash.lato.meta.Treasures;
import ardash.lato.meta.Garage;
import ardash.lato.meta.Shop;
import ardash.lato.meta.DailyGift;
import ardash.lato.meta.RunGoal;
import ardash.lato.meta.Weekly;
import ardash.lato.meta.Season;
import ardash.lato.meta.Events;
import ardash.lato.meta.Journey;
import ardash.lato.meta.Revive;
import ardash.lato.meta.Wallet;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.utils.PerformanceCounters;

import ardash.lato.A.SoundAsset;
import ardash.lato.meta.Rules;
import ardash.lato.screens.GameScreen;
import ardash.lato.terrain.TerrainManager;
import ardash.lato.utils.SoundPlayer;
import ardash.lato.weather.EnvColors;
import ardash.lato.weather.SODChangeListener;

public class GameManager implements SODChangeListener {
	/** Cached reference to the coin-drop sound to avoid repeated AssetManager lookups on pickup. */
	private static final Sound COIN_DROP_SOUND = A.getSound(SoundAsset.COINDROP);
	
	public static final boolean DEBUG_VIEW = false;
	public static final boolean DEBUG_GUI = false;
	public static final boolean DEBUG_RUNTIME_VALIDATION = false;
	public static final boolean DEBUG_WEATHER_FASTMODE = false;
//	public static final boolean DEBUG_WEATHER_FASTMODE = true;
	public static final boolean DEBUG_ZOOM_OUT_TO_MAX_SPEED = false;
	public static final boolean DEBUG_PRINT_PERFORMANCE_STATS = false;
	public static final boolean DEBUG_PRINT_POOL_STATS = false;
	
	public final LatoGame game;
	public TerrainManager tm;
	public PerformanceCounters performanceCounters = new PerformanceCounters();

	private float lastHourOfDay = -1;
	private EnvColors lastKnownColorScheme = EnvColors.DAY;
	private int coinsPickedUpThisRound;

	// --- trick / combo scoring (this run) ---
	/** How long (s) after a scored trick a new one still chains the combo multiplier. */
	private static final float COMBO_WINDOW = 2.5f;
	// --- coin frenzy (combo reward): a short window of coin-magnet + double coins ---
	private static final float FRENZY_DURATION = 6f;
	private static final int FRENZY_COMBO_TRIGGER = 5;   // reaching this combo multiplier lights the frenzy
	private final PowerUps powers = new PowerUps();
	// coin pickup "pitch ladder": consecutive quick pickups ring higher, resetting after a short gap
	private int coinStreak;
	private float coinStreakTimer;
	private static final float COIN_CHAIN_WINDOW = 0.6f;
	private int runScore;
	private int perfectLandings;  // flips landed parallel to the slope this run
	private int runTrickCount;   // number of scored tricks this run (for daily missions)
	private int comboCount;      // 0 = no active chain; multiplier = max(1, comboCount)
	private float comboTimer;    // counts down; when it hits 0 the chain is broken
	/** C4: consecutive near-misses this run; resets on landing/crash. */
	private int nearMissChain;
	// --- N7: Power meter (60 coins → 1 charge; charge fires FRENZY) ---
	private static final int POWER_COINS_PER_CHARGE = 60;
	private int powerCoinBank; // coins accumulated toward next charge (resets each charge)
	private int powerCharges;  // full charges ready to fire (capped at 3)
	private static final int POWER_MAX_CHARGES = 3;
	// --- N6: last-run bank display ---
	private int lastRunBankCoins; // coins banked at end of last run (shown on game-over screen)
	// --- B1 M1 goals ---
	private int smashesThisRun;    // BreakableDecor hits this run (Goals.SMASH)
	private int nearMissesThisRun; // near-miss total this run (Goals.NEAR_MISS)
	// --- live speed telemetry (this run) — fed from the real body speed each frame (never faked) ---
	private final Rules.SpeedStats speedStats = new Rules.SpeedStats();

	public GameManager(LatoGame game) {
		this.game = game;
		this.tm = new TerrainManager();
		reset();
		// daily-login streak: count today's visit once when the game manager is first created
		ardash.lato.utils.LoginStreak.recordLogin();
		// R4: free revive on the first run of the day
		hasFreeReviveToday = ardash.lato.utils.Missions.isFirstRunToday();
	}
	
	public void reset() {
//		tm.reset();
		// R2: daily run uses a seeded terrain so everyone gets the same course today
		if (nextMode == ardash.lato.meta.RunGoal.DAILY) {
			com.badlogic.gdx.math.MathUtils.random.setSeed(System.currentTimeMillis() / 86_400_000L);
		}
		this.tm = new TerrainManager();
		coinsPickedUpThisRound = 0;
		runScore = 0;
		runTrickCount = 0;
		perfectLandings = 0;
		comboCount = 0;
		comboTimer = 0f;
		nearMissChain = 0;
		smashesThisRun = 0;
		nearMissesThisRun = 0;
		powerCoinBank = 0;
		powerCharges = 0;
		speedStats.reset();
		powers.clear();
		gemsAtStart = wallet.gems();
		starsAtStart = wallet.stars();
		bestCombo = 0;
		runSeconds = 0f;
		orbsThisRun = 0;
		chestsThisRun = 0;
		weeklyDone = 0;
		events = new Events();
		revived = false;
		journeyPaid = 0;
		final String forced = System.getProperty("lato.probe.event"); // screenshot runs only
		if (forced != null)
			events.start(Integer.parseInt(forced), 0f, 0.5f);
		goal = null;
		goalStars = 0;
		drops = new Treasures.Drops(MathUtils.random(), MathUtils.random(), MathUtils.random());
		tm.setTreasures(drops, treasures);
		coinStreak = 0;
		coinStreakTimer = 0f;
		System.gc();
	}

	// --- live speed telemetry --------------------------------------------------------
	/** Sample the real live speed (m/s) once per frame while riding; tracks max + time-weighted average
	 *  for the results screen. Honest: the caller passes the actual body/game speed, never a faked value. */
	public void sampleSpeed(float metersPerSecond, float delta) {
		speedStats.sample(metersPerSecond, delta);
		runSeconds += delta;
		// speed badges — check cheaply each frame (short-circuits after first unlock)
		try {
			ardash.lato.utils.Achievements.onSpeed(speedStats.maxKmh(), getGameScreen());
		} catch (RuntimeException ignored) {}
		drops.travel(metersPerSecond * delta);
	}

	/** Highest speed reached this run, km/h (rounded). */
	public int getMaxSpeedKmh() {
		return speedStats.maxKmh();
	}

	/** Time-weighted average speed this run, km/h (rounded); 0 before any sampling. */
	public int getAvgSpeedKmh() {
		return speedStats.averageKmh();
	}

	// --- trick / combo scoring -------------------------------------------------------
	/**
	 * Award points for a landed trick / near-miss / big-air. The current combo multiplier is
	 * applied, the chain is extended, and a floating popup is shown on the HUD.
	 * @param base  base points for the event (before the combo multiplier)
	 * @param label short name shown in the popup, e.g. "360" or "Big Air"
	 */
	public void addTrickScore(int base, String label) {
		comboCount = Rules.nextCombo(comboCount);
		// M11: at high speed (>75% of max) every trick earns an extra combo step
		try {
			final float sp = getGameScreen().performer.getSpeedPercentage();
			if (sp > 0.75f) comboCount = Rules.nextCombo(comboCount);
		} catch (RuntimeException ignored) {}
		comboTimer = COMBO_WINDOW;
		// mastering a chain lights a coin frenzy (magnet + double coins) for a short window
		if (comboCount >= FRENZY_COMBO_TRIGGER && !isFrenzyActive())
			startFrenzy();
		final int mult = getComboMultiplier();
		bestCombo = Math.max(bestCombo, mult);
		final int points = base * mult;
		runScore += points;
		runTrickCount++;
		ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.TRICK); // sound hook (silent until audio registered)
		try {
			final GameScreen gs = getGameScreen();
			gs.showTrick(label, points, mult);
			ardash.lato.utils.Achievements.onTrick(label, gs);
		} catch (RuntimeException ignored) {
			// no game screen (e.g. during teardown) — the score is still counted
		}
	}

	/** Decays the active combo chain and the power-up timers. Call once per frame while the run is live. */
	public void tickCombo(float delta) {
		if (comboTimer > 0f) {
			comboTimer -= delta;
			if (comboTimer <= 0f)
				comboCount = 0;
		}
		if (powers.tick(delta) != 0) // a low note when a power-up runs out
			SoundPlayer.playSound(COIN_DROP_SOUND, 0.6f, 0.6f, 0f);
		tm.getPowerSpawner().tick(delta);
		if (coinStreakTimer > 0f)
			coinStreakTimer -= delta; // when it lapses, the next coin restarts the pitch ladder
	}

	/** Start a coin-frenzy window (coin-magnet + double coins) and announce it on the HUD. */
	private void startFrenzy() {
		powers.activate(PowerUps.FRENZY, FRENZY_DURATION);
		try {
			getGameScreen().showTrickPopup(ardash.lato.utils.Txt.get("frenzy.title", "COIN FRENZY!"));
			getGameScreen().coinShower(); // celebratory gold coin rain (coins are worth double now)
		} catch (RuntimeException ignored) {
			// no game screen during teardown — the frenzy still runs
		}
	}

	/** True while a coin frenzy is active (all coins are drawn to the rider and worth double). */
	public boolean isFrenzyActive() {
		return powers.isActive(PowerUps.FRENZY);
	}

	/** Remaining frenzy time as a 0..1 fraction (for the screen-edge glow). */
	public float getFrenzyFraction() {
		return powers.fraction(PowerUps.FRENZY);
	}

	/** The power-ups that are on right now. */
	public PowerUps getPowers() {
		return powers;
	}

	// --- N7: Power meter getters / fire ---
	/** 0..POWER_COINS_PER_CHARGE coins accumulated toward the next charge. */
	public int getPowerCoinBank() { return powerCoinBank; }
	/** 0..POWER_MAX_CHARGES full charges stored. */
	public int getPowerCharges() { return powerCharges; }
	public int getPowerMaxCharges() { return POWER_MAX_CHARGES; }
	public int getPowerCoinsPerCharge() { return POWER_COINS_PER_CHARGE; }
	/** Spend one charge to trigger a FRENZY window (called by tap-to-boost input). */
	public void firePowerCharge() {
		if (powerCharges <= 0) return;
		powerCharges--;
		startFrenzy();
		try { getGameScreen().showTrickPopup("BOOST!"); }
		catch (RuntimeException ignored) {}
	}

	/** The rider picked up a power-up orb of this kind ({@link PowerUps}). */
	public void collectPower(int kind) {
		orbsThisRun++;
		powers.activate(kind, PowerUps.duration(kind));
		ardash.lato.utils.Sfx.play(kind == PowerUps.SHIELD ? ardash.lato.utils.Sfx.Event.SHIELD
				: ardash.lato.utils.Sfx.Event.POWERUP);
		try {
			getGameScreen().showTrickPopup(ardash.lato.utils.Txt.get("powerup." + ardash.lato.ui.PowerArt.id(kind),
					ardash.lato.ui.PowerArt.name(kind) + "!"));
			if (kind == PowerUps.FRENZY)
				getGameScreen().coinShower();
			if (kind == PowerUps.GLIDER)
				getGameScreen().performer.startGlide(); // C6: tell Performer to soar
		} catch (RuntimeException ignored) {
			// no game screen during teardown — the power-up still runs
		}
	}

	public void countPerfectLanding() {
		perfectLandings++;
	}

	public int getPerfectLandings() {
		return perfectLandings;
	}

	/** C4: Register a near-miss; awards chain bonus every 3rd consecutive miss. Call resetNearMissChain() on land/crash. */
	public void countNearMiss() {
		nearMissChain++;
		nearMissesThisRun++;
		int pts = 30;
		String label = "CLOSE";
		if (nearMissChain % 3 == 0) {
			pts = 80;
			label = "CLOSE ×" + nearMissChain + "!";
		}
		addTrickScore(pts, label);
	}

	/** Reset the near-miss chain on landing or crash (new jump resets it too). */
	public void resetNearMissChain() {
		nearMissChain = 0;
	}

	public int getRunScore() {
		return runScore;
	}

	public int getRunTrickCount() {
		return runTrickCount;
	}

	/** How much of the time to land the next trick of a combo is left, 0..1. */
	public float getComboTimeLeft() {
		return Math.max(0f, comboTimer) / COMBO_WINDOW;
	}

	public int getComboMultiplier() {
		return Rules.comboMultiplier(comboCount);
	}

	/**
	 * A 1..3 "star" grade for a finished run, from distance and trick score combined.
	 * Used for the game-over rating reveal.
	 */
	public int getRunGrade(int distance) {
		return Rules.runGrade(distance, runScore);
	}

	public Screen getScreen() {
		return game.getScreen();
	}

	public GameScreen getGameScreen() {
		return (GameScreen)game.getScreen();
	}
	
	@Override
	public void onSODChange(float newSOD, float hourOfDay, float delta, float percentOfDayOver, EnvColors currentColorSchema) {
		this.lastHourOfDay = hourOfDay;
		this.lastKnownColorScheme = currentColorSchema;
	}
	
	public float getLastHourOfDay() {
		return lastHourOfDay;
	}

	public void pickUpCoin(int kind) {
		// rising-pitch ladder: each coin grabbed within the chain window rings a semitone-ish higher,
		// resetting after a short gap — a satisfying ascending run when sweeping a line of coins
		coinStreak = (coinStreakTimer > 0f) ? Math.min(coinStreak + 1, Rules.MAX_COIN_STREAK) : 0;
		coinStreakTimer = COIN_CHAIN_WINDOW;
		final float pitch = Rules.coinPitch(coinStreak); // 1.00 → ~1.84, capped
		SoundPlayer.playSound(COIN_DROP_SOUND, 1f, pitch, 0f);
		if (coinStreak == 5) ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.COIN_LINE); // A3: streak sweep
		if (kind != Rules.COIN_GOLD) // the richer coins ring a second, higher note
			SoundPlayer.playSound(COIN_DROP_SOUND, 0.8f, Math.min(2f, pitch * (kind == Rules.COIN_AURORA ? 1.5f : 1.25f)), 0f);
		ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.COIN);
		coinsPickedUpThisRound += getCoinValue() * Rules.coinWorth(kind);
		// N7: each coin fills the power meter; every POWER_COINS_PER_CHARGE coins = 1 charge
		powerCoinBank++;
		if (powerCoinBank >= POWER_COINS_PER_CHARGE && powerCharges < POWER_MAX_CHARGES) {
			powerCoinBank -= POWER_COINS_PER_CHARGE;
			powerCharges++;
			try {
				getGameScreen().showTrickPopup("POWER CHARGE! " + powerCharges + "/" + POWER_MAX_CHARGES);
				if (powerCharges >= POWER_MAX_CHARGES)
					ardash.lato.utils.Achievements.onPowerFull(getGameScreen());
			} catch (RuntimeException ignored) {}
		}
	}

	/** Per-coin value right now: ×2 during a frenzy, ×2 if the persistent coin-doubler is owned (they stack → ×4). */
	public int getCoinValue() {
		return powers.coinMultiplier(ardash.lato.Settings.isCoinDoublerOwned());
	}

	public int getCoinsPickedUpThisRound() {
		return coinsPickedUpThisRound;
	}

	public EnvColors getLastKnownColorScheme() {
		return lastKnownColorScheme;
	}

	// --- persistence (best distance + lifetime coins) -------------------------------
	private final SaveStore store = new ardash.lato.utils.PrefsStore();
	private final Wallet wallet = new Wallet(store);
	private final Treasures treasures = new Treasures(store, wallet);
	private final Garage garage = new Garage(store, wallet);
	private final Shop shop = new Shop(store, wallet, treasures);
	private final DailyGift dailyGift = new DailyGift(store, wallet, treasures);
	private int gemsAtStart, starsAtStart, bestCombo; // for the results screen
	private float runSeconds;
	private final Weekly weekly = new Weekly(store, wallet);
	private final Journey journey = new Journey(store, wallet);
	private Events events;
	private boolean revived;
	private boolean hasFreeReviveToday;
	private int journeyPaid;
	private int orbsThisRun, chestsThisRun, weeklyDone;
	private int nextMode = RunGoal.ENDLESS;
	private RunGoal goal;
	private int goalStars, seasonBonus;
	private float coinPull, orbFactor = 1f; // what the chosen board does for coins, read once per change
	private Treasures.Drops drops;
	private Treasures.Reward lastReward; // what the last chest or full letter set gave
	private boolean lastRunWasBest = false;
	private int lastRunMissionReward = 0;

	/** Bonus coins the most recent finished run earned from completing daily missions (0 if none). */
	public int getLastRunMissionReward() {
		return lastRunMissionReward;
	}

	public int getBestDistance() {
		return SaveSchema.bestDistance(store);
	}

	public int getBestScore() {
		return SaveSchema.bestScore(store);
	}

	public long getTotalCoins() {
		return wallet.lifetimeCoins();
	}

	// ---- lifetime stats (for the StatsPanel); 0 until the first run completes on this save ----
	public long getLifeRuns()     { return SaveSchema.tallyOf(store, "lifeRuns"); }
	public long getLifeDistance() { return SaveSchema.tallyOf(store, "lifeDist"); }
	public long getLifeTricks()   { return SaveSchema.tallyOf(store, "lifeTricks"); }
	public long getLifePerfect()  { return SaveSchema.tallyOf(store, "lifePerfect"); }
	public long getLifeChests()   { return SaveSchema.tallyOf(store, "lifeChests"); }
	public int  getBestSpeedKmh() { return (int) SaveSchema.tallyOf(store, "bestSpeed"); }

	public Shop getShop() {
		return shop;
	}

	public DailyGift getDailyGift() {
		return dailyGift;
	}

	public Weekly getWeekly() {
		return weekly;
	}

	public SaveStore getStore() {
		return store;
	}

	/** The mode the next run will be ridden in. */
	public void setNextMode(int mode) {
		nextMode = mode;
	}

	/** This run's goal, or null in an endless run. */
	public RunGoal getGoal() {
		return goal;
	}

	/** A quiet ride: no display, and a fall simply starts the next one. */
	public boolean isZen() {
		return nextMode == RunGoal.ZEN;
	}

	/** P10: expose the next mode integer for analytics. */
	public int getNextMode() {
		return nextMode;
	}

	/** The event of today's date, or null. */
	public String season() {
		final java.util.Calendar now = java.util.Calendar.getInstance();
		return Season.on(now.get(java.util.Calendar.MONTH) + 1, now.get(java.util.Calendar.DAY_OF_MONTH));
	}

	public Events getEvents() {
		return events;
	}

	public Journey getJourney() {
		return journey;
	}

	public int getJourneyPaid() {
		return journeyPaid;
	}

	/** How this crash could be undone ({@link Revive}). */
	public int reviveOffer() {
		if (!revived && hasFreeReviveToday)
			return Revive.FOR_GEMS; // reuse FOR_GEMS slot; payRevive checks hasFreeReviveToday first
		return Revive.offer(wallet, revived);
	}

	public boolean payRevive(int offer) {
		if (revived)
			return false;
		if (hasFreeReviveToday) {
			hasFreeReviveToday = false; // consume the free revive
			revived = true;
			return true;
		}
		if (!Revive.pay(wallet, offer))
			return false;
		revived = true;
		return true;
	}

	public int getSeasonBonus() {
		return seasonBonus;
	}

	public int getWeeklyDone() {
		return weeklyDone;
	}

	/** One frame towards the goal; shows what happened when it is decided. */
	public void tickGoal(float delta, int distance) {
		if (goal == null)
			return;
		final int result = goal.update(delta, distance, coinsPickedUpThisRound, runScore);
		if (result == RunGoal.WON) {
			goalStars = RunGoal.reward(store, wallet, goal.mode, System.currentTimeMillis() / 86_400_000L);
			ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.TRICK);
			getGameScreen().showTrickPopup("Goal reached!  +" + RunGoal.REWARD_COINS + " coins");
		} else if (result == RunGoal.LOST) {
			getGameScreen().showTrickPopup("Time up! Keep riding");
		}
	}

	/** The run begins: spend a waiting shield or magnet start. */
	public void useStartItems() {
		goal = nextMode == RunGoal.ENDLESS ? null : RunGoal.of(nextMode, RunGoal.wins(store, nextMode));
		if (shop.use(Shop.START_SHIELD))
			collectPower(PowerUps.SHIELD);
		if (shop.use(Shop.START_MAGNET))
			collectPower(PowerUps.MAGNET);
	}

	public int getRunGems() {
		return Math.max(0, wallet.gems() - gemsAtStart);
	}

	public int getRunStars() {
		return Math.max(0, wallet.stars() - starsAtStart);
	}

	public int getBestCombo() {
		return bestCombo;
	}

	public int getRunSeconds() {
		return (int) runSeconds;
	}

	/** Boards, riders and trails. */
	public Garage getGarage() {
		return garage;
	}

	/** Call after the garage changed what is chosen. */
	public void refreshLoadout() {
		coinPull = garage.coinPull();
		orbFactor = garage.orbMagnetFactor();
	}

	/** How near a coin must be to fly to the rider, in metres: the board's pull or the magnet power-up. */
	public float coinReach() {
		return powers.isActive(PowerUps.MAGNET) ? Math.max(coinPull, PowerUps.MAGNET_RADIUS * orbFactor) : coinPull;
	}

	/** A distance milestone pays out; returns what to add to its message. */
	public String awardMilestone(int metres) {
		final int coins = Rules.milestoneCoins(metres), stars = Rules.milestoneStars(metres);
		wallet.earnCoins(coins);
		wallet.earnStars(stars);
		return (coins > 0 ? "  +" + coins : "") + (stars > 0 ? "  +" + stars + (stars == 1 ? " star" : " stars") : "");
	}

	/** Gems, letters, keys and chests collected so far. */
	public Treasures getTreasures() {
		return treasures;
	}

	/** What the last chest or letter pickup gave (may be empty), or null. */
	public Treasures.Reward getLastReward() {
		return lastReward;
	}

	/** The rider picked up a gem, letter, key or chest. */
	public void collectTreasure(int type, int set, int index) {
		lastReward = null;
		if (type == Treasures.GEM) {
			wallet.earnGems(1);
		} else if (type == Treasures.KEY) {
			treasures.addKey();
			drops.keyCollected();
		} else if (type == Treasures.LETTER) {
			lastReward = treasures.collectLetter(set, index);
		} else {
			lastReward = treasures.openChest(MathUtils.random(), MathUtils.random());
			chestsThisRun++;
		}
		ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.POWERUP);
		SoundPlayer.playSound(COIN_DROP_SOUND, 1f, type == Treasures.GEM ? 1.7f : 1.35f, 0f);
		ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.COIN);
	}

	/** True the first time this milestone is reached on this device, for its postcard. */
	public boolean claimPostcard(int metres) {
		return SaveSchema.firstPostcard(store, metres);
	}

	/** Spendable coins, gems and stars. */
	public Wallet getWallet() {
		return wallet;
	}

	/**
	 * Record a finished run: update the best distance and lifetime coin total, persist them,
	 * and return true if this run set a new best distance.
	 */
	public boolean submitRunResult(int distance, int coins) {
		lastRunWasBest = SaveSchema.raise(store, SaveSchema.BEST_DISTANCE, distance);
		SaveSchema.raise(store, SaveSchema.BEST_SCORE, runScore);
		// R4: first run of the day earns double coins
		final boolean firstRunToday = ardash.lato.utils.Missions.isFirstRunToday();
		ardash.lato.utils.Missions.recordRunToday();
		final int effectiveCoins = firstRunToday ? coins * 2 : coins;
		// daily missions: feed this run's totals; any bonus coins earned are banked with the run's coins
		final int missionReward = ardash.lato.utils.Missions.onRunEnd(distance, effectiveCoins, runTrickCount,
				perfectLandings, runTrickCount, bestCombo, nearMissesThisRun);
		wallet.earnCoins((long) effectiveCoins + missionReward);
		seasonBonus = Season.bonus(season(), coins);
		wallet.earnCoins(seasonBonus);
		final int[] week = new int[Weekly.KINDS];
		week[Weekly.DISTANCE] = distance;
		week[Weekly.PERFECT] = perfectLandings;
		week[Weekly.ORBS] = orbsThisRun;
		week[Weekly.SURVIVE] = distance;
		week[Weekly.CHESTS] = chestsThisRun;
		week[Weekly.SPINS] = runTrickCount;
		weeklyDone = weekly.report(System.currentTimeMillis() / 86_400_000L, week);
		// lifetime tallies for the stats screen (counting starts here; earlier history isn't reconstructed)
		SaveSchema.tally(store, "lifeRuns", 1);
		SaveSchema.tally(store, "lifeDist", distance);
		SaveSchema.tally(store, "lifeTricks", runTrickCount);
		SaveSchema.tally(store, "lifePerfect", perfectLandings);
		SaveSchema.tally(store, "lifeChests", chestsThisRun);
		SaveSchema.peak(store, "bestSpeed", getMaxSpeedKmh());
		// lifetime-milestone badges (reads the totals just written above; unlock persists + toasts best-effort)
		ardash.lato.utils.Achievements.onRunCoins(coins, getGameScreen());
		ardash.lato.utils.Achievements.onNearMiss(nearMissesThisRun, getGameScreen());
		ardash.lato.utils.Achievements.onSmash(smashesThisRun, getGameScreen());
		ardash.lato.utils.Achievements.onCombo(bestCombo, getGameScreen());
		ardash.lato.utils.Achievements.onLifetime(getLifeRuns(), getLifeDistance(), getLifeTricks(),
				getLifePerfect(), getLifeChests(), getGameScreen());
		// per-mode record for the mode just played (Endless rides on the global best distance)
		RunGoal.recordBest(store, nextMode, distance, coins, runScore);
		// mode-mastery rewards: clearing a mode's target banks stars once; mastering all five pays a grand bonus
		for (int m = 0; m < RunGoal.NAME.length; m++)
			if (RunGoal.claimMastery(store, m)) {
				wallet.earnStars(RunGoal.MASTERY_STARS);
				getGameScreen().showTrickPopup(RunGoal.NAME[m] + " mastered!  +" + RunGoal.MASTERY_STARS + " stars");
			}
		if (RunGoal.claimGrandMastery(store)) {
			wallet.earnStars(RunGoal.GRAND_STARS);
			getGameScreen().showTrickPopup("All modes mastered — Grand Master!  +" + RunGoal.GRAND_STARS + " stars");
		}
		journeyPaid = journey.report(distance, runTrickCount, events.survived());
		if (missionReward > 0 && ardash.lato.utils.Missions.allDone()) {
			wallet.earnStars(1); // the day's three missions, once
			ardash.lato.utils.Analytics.missionsComplete(); // P10
			// U6: inaam lamha — big golden banner for completing all daily missions
			try { getGameScreen().showBigReward("MISSIONS COMPLETE!", "+" + missionReward + " coins  +1 star"); }
			catch (Throwable ignored) {}
		}
		lastRunMissionReward = missionReward;
		lastRunBankCoins = effectiveCoins + missionReward; // N6: total coins banked this run
		if (firstRunToday && coins > 0)
			getGameScreen().showTrickPopup("First run today — 2× coins!  +" + effectiveCoins);
		// B1 M1: check goals against this run's totals
		ardash.lato.meta.Goals.onRunEnd(distance, coins, runTrickCount, perfectLandings,
				bestCombo, nearMissesThisRun, smashesThisRun, wallet);
		// analytics: record the finished run for later balancing (no-op on platforms without a tracker)
		ardash.lato.utils.Analytics.runEnd(distance, coins, runScore, getRunGrade(distance), lastRunWasBest);
		// O6: first-session funnel — log first 3 runs for onboarding analysis
		final long totalRuns = getLifeRuns();
		if (totalRuns <= 3)
			com.badlogic.gdx.Gdx.app.log("FUNNEL", "run=" + totalRuns + " dist=" + distance + " coins=" + coins + " grade=" + getRunGrade(distance));
		// online leaderboard: submit the (updated) best distance (no-op until Play Games is wired + signed in)
		ardash.lato.utils.Leaderboard.submitBestDistance(getBestDistance());
		// P5: upload save to cloud after every run (best-effort, no-op if not signed in)
		if (game.cloudSave.isAvailable())
			game.cloudSave.upload(ardash.lato.meta.SaveSchema.toJson(store));
		return lastRunWasBest;
	}

	public boolean wasLastRunBest() {
		return lastRunWasBest;
	}

	/** N6: total coins banked at the end of the last run (run coins + mission reward). */
	public int getLastRunBankCoins() { return lastRunBankCoins; }

	/** B1 M1: call when player smashes a BreakableDecor. */
	public void countSmash() { smashesThisRun++; }
	public int getSmashesThisRun() { return smashesThisRun; }

	// ---- rewarded-ad grants (opt-in; see utils/Ads). Pure bank arithmetic, no gameplay/physics. ----

	/** Add {@code n} coins to the wallet and the lifetime total (e.g. a rewarded "free coins" bonus). Persisted. */
	public void grantBonusCoins(int n) {
		wallet.earnCoins(n);
	}

	/**
	 * Double this run's collected coins by banking them a second time (the "watch ad → double coins"
	 * reward). submitRunResult() has already banked them once, so this adds one more copy.
	 * @return the bonus coins granted (0 if the run collected none)
	 */
	public int grantDoubleRunCoins() {
		final int bonus = coinsPickedUpThisRound;
		grantBonusCoins(bonus);
		return bonus;
	}

	/** How many runs have finished since the last between-runs interstitial (sparing cadence). */
	private int runsSinceInterstitial = 0;
	/** Show an interstitial at most once every N runs — and never mid-gameplay (call between runs only). */
	private static final int INTERSTITIAL_EVERY_N_RUNS = 5;

	/**
	 * Called between runs (at the restart tap). Shows a sparing interstitial only every
	 * {@link #INTERSTITIAL_EVERY_N_RUNS} runs; a no-op when ads are disabled, unconfigured, or the
	 * player removed forced ads (handled inside {@link ardash.lato.utils.Ads#showInterstitial()}).
	 */
	public void onRunRestartMaybeAd() {
		if (++runsSinceInterstitial >= INTERSTITIAL_EVERY_N_RUNS) {
			runsSinceInterstitial = 0;
			ardash.lato.utils.Ads.showInterstitial();
		}
	}

}
