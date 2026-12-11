import java.util.Arrays;
import ardash.lato.meta.PowerUps;
import ardash.lato.meta.SaveSchema;
import ardash.lato.meta.Treasures;
import ardash.lato.meta.Garage;
import ardash.lato.meta.Shop;
import ardash.lato.meta.DailyGift;
import ardash.lato.meta.RunGoal;
import ardash.lato.meta.Weekly;
import ardash.lato.meta.World;
import ardash.lato.meta.Season;
import ardash.lato.meta.Events;
import ardash.lato.meta.Journey;
import ardash.lato.meta.Revive;
import ardash.lato.meta.SaveStore;
import ardash.lato.meta.Wallet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import ardash.lato.meta.Rules;

/**
 * Headless checks for the pure game rules ({@code ardash.lato.meta.Rules}) — no game window, no libGDX.
 * Run with {@code run.bat} (Windows) or {@code ./run.sh}. Exit code 0 = all pass.
 */
public class LogicProbe {

	private static int passed;
	private static int failed;

	private static void check(String name, Object expected, Object actual) {
		if (expected.equals(actual)) {
			passed++;
		} else {
			failed++;
			System.out.println("FAIL " + name + ": expected " + expected + " but got " + actual);
		}
	}

	public static void main(String[] args) {
		// speed
		check("0 m/s", 0, Math.round(Rules.toKmh(0f)));
		check("MIN_SPEED 9.3 m/s -> km/h", 33, Math.round(Rules.toKmh(9.3f)));
		check("MAX_SPEED 29.3 m/s -> km/h", 105, Math.round(Rules.toKmh(29.3f)));

		// distance format
		check("0 m", "0m", Rules.formatDistance(0));
		check("999 m", "999m", Rules.formatDistance(999));
		check("1000 m", "1.00 km", Rules.formatDistance(1000));
		check("1234 m", "1.23 km", Rules.formatDistance(1234));
		check("20000 m", "20.00 km", Rules.formatDistance(20000));

		// speed statistics
		final Rules.SpeedStats s = new Rules.SpeedStats();
		check("avg before samples", 0, s.averageKmh());
		s.sample(10f, 1f);  // 36 km/h for 1 s
		s.sample(20f, 3f);  // 72 km/h for 3 s
		check("max speed", 72, s.maxKmh());
		check("time-weighted average", 63, s.averageKmh());
		s.sample(50f, 0f);  // paused frame: ignored
		check("zero delta ignored", 72, s.maxKmh());
		s.reset();
		check("reset max", 0, s.maxKmh());
		check("reset avg", 0, s.averageKmh());

		// speed colour
		check("slow is cyan", 0x55e0ff, Rules.speedColor(0f));
		check("55 km/h is green", 0x6bf0a0, Rules.speedColor(55f));
		check("75 km/h is amber", 0xffc94d, Rules.speedColor(75f));
		check("top speed is coral", 0xff6b4a, Rules.speedColor(105f));
		check("halfway blends", 0x60e8d0, Rules.speedColor(45f));

		// milestones
		check("coins 49", 0, Rules.coinMilestone(49));
		check("coins 50", 50, Rules.coinMilestone(50));
		check("coins 260", 250, Rules.coinMilestone(260));
		check("coins past last", 10000, Rules.coinMilestone(999999));
		check("distance 499", 0, Rules.distanceMilestone(499));
		check("distance 500", 500, Rules.distanceMilestone(500));
		check("distance 4999", 3000, Rules.distanceMilestone(4999));
		check("distance past last", 20000, Rules.distanceMilestone(999999));

		// next milestone, progress and labels of the ride display
		check("next from 0", 500, Rules.nextDistanceMilestone(0));
		check("next from 500", 1000, Rules.nextDistanceMilestone(500));
		check("next beyond list", 25000, Rules.nextDistanceMilestone(20000));
		check("progress start", 0.0f, Rules.milestoneProgress(0));
		check("progress half way", 0.5f, Rules.milestoneProgress(750));
		check("progress restarts at a milestone", 0.0f, Rules.milestoneProgress(1000));
		check("progress beyond list", 0.2f, Rules.milestoneProgress(21000));
		check("label metres", "640 M", Rules.distanceLabel(640));
		check("label km", "1.23 KM", Rules.distanceLabel(1234));
		check("label whole km", "2 KM", Rules.distanceLabel(2000));

		// tricks and landing
		check("small hop is no flip", 0, Rules.spinCount(120f));
		check("almost upright counts", 1, Rules.spinCount(320f));
		check("two flips", 2, Rules.spinCount(715f));
		check("three flips", 3, Rules.spinCount(1100f));
		check("points 360", 100, Rules.spinPoints(1));
		check("points 720", 300, Rules.spinPoints(2));
		check("points 1080", 600, Rules.spinPoints(3));
		check("name 720", "BACKFLIP 720", Rules.spinName(2));
		check("angle wraps around zero", 8.0f, Rules.angleDifference(4f, 356f));
		check("perfect landing", true, Rules.isPerfectLanding(355f, 3f));
		check("tilted landing", false, Rules.isPerfectLanding(30f, 350f));

		// coins, combo, grade
		check("coin plain", 1, Rules.coinValue(false, false));
		check("coin frenzy", 2, Rules.coinValue(true, false));
		check("coin doubler", 2, Rules.coinValue(false, true));
		check("coin cap x4", 4, Rules.coinValue(true, true));
		check("snow coin worth 1", 1, Rules.coinWorth(Rules.COIN_GOLD));
		check("ice crystal worth 5", 5, Rules.coinWorth(Rules.COIN_ICE));
		check("aurora star worth 10", 10, Rules.coinWorth(Rules.COIN_AURORA));
		int combo = 0;
		check("no combo = x1", 1, Rules.comboMultiplier(combo));
		for (int i = 0; i < 20; i++)
			combo = Rules.nextCombo(combo);
		check("combo capped", 9, Rules.comboMultiplier(combo));
		check("pitch first coin", 1.0f, Rules.coinPitch(0));
		check("pitch top of ladder", true, Math.abs(Rules.coinPitch(Rules.MAX_COIN_STREAK) - 1.84f) < 0.001f);
		check("grade bronze", 1, Rules.runGrade(599, 0));
		check("grade silver", 2, Rules.runGrade(600, 0));
		check("grade gold", 3, Rules.runGrade(1500, 0));
		check("score counts 1/5", 2, Rules.runGrade(500, 500));

		// daily missions: stable per day, and identical to the previous in-game generator
		check("same day, same missions", Arrays.toString(Rules.missionTargets(20797)),
				Arrays.toString(Rules.missionTargets(20797)));
		int mismatches = 0;
		final int[][] original = { { 500, 800, 1200 }, { 20, 35, 50 }, { 3, 5, 8 } };
		for (long day = 20000; day < 22000; day++) {
			final Random r = new Random(day * 2654435761L);
			final int[] now = Rules.missionTargets(day);
			for (int i = 0; i < 3; i++)
				if (now[i] != original[i][r.nextInt(3)])
					mismatches++;
		}
		check("missions unchanged over 2000 days", 0, mismatches);

		saveAndWallet();
		powerUps();
		treasures();
		garage();
		shopAndGift();
		goalsAndWeekly();
		lands();
		seasons();
		events();
		journey();
		revival();

		System.out.println(passed + " passed, " + failed + " failed");
		System.exit(failed == 0 ? 0 : 1);
	}

	/** A save held in memory; values are text, so a damaged one fails to parse just like a real file. */
	private static final class MemoryStore implements SaveStore {
		final Map<String, String> map = new HashMap<String, String>();
		public boolean has(String k) { return map.containsKey(k); }
		public int readInt(String k) { return Integer.parseInt(map.get(k)); }
		public long readLong(String k) { return Long.parseLong(map.get(k)); }
		public void writeInt(String k, int v) { map.put(k, String.valueOf(v)); }
		public void writeLong(String k, long v) { map.put(k, String.valueOf(v)); }
		public void flush() { }
	}

	private static void saveAndWallet() {
		final MemoryStore fresh = new MemoryStore();
		check("fresh install opens quietly", 0, SaveSchema.open(fresh).size());
		check("fresh install version", "2", fresh.map.get("schemaVersion"));
		check("fresh wallet empty", 0L, new Wallet(fresh).coins());

		final MemoryStore old = new MemoryStore();
		old.map.put("totalCoins", "500");
		old.map.put("bestDistance", "320");
		SaveSchema.open(old);
		final Wallet w = new Wallet(old);
		check("old coins become spendable", 500L, w.coins());
		check("old lifetime kept", 500L, w.lifetimeCoins());
		check("old best kept", 320, SaveSchema.bestDistance(old));
		w.earnCoins(40);
		check("earn fills wallet", 540L, w.coins());
		check("earn raises lifetime", 540L, w.lifetimeCoins());
		check("spend works", true, w.spendCoins(200));
		check("spend leaves rest", 340L, w.coins());
		check("spend keeps lifetime", 540L, w.lifetimeCoins());
		check("overspend refused", false, w.spendCoins(341));
		check("negative spend refused", false, w.spendCoins(-5));
		SaveSchema.open(old);
		check("opening again does not refund", 340L, w.coins());

		old.map.put("walletCoins", "garbage");
		check("damaged value reads as 0 until opened", 0L, w.coins());
		check("damaged wallet is reported", 1, SaveSchema.open(old).size());
		check("damaged wallet restored from backup", 340L, w.coins());
		old.map.put("totalCoins", "-9");
		SaveSchema.open(old);
		check("negative total restored", 540L, w.lifetimeCoins());
		old.map.remove("bestDistance");
		SaveSchema.open(old);
		check("lost best restored", 320, SaveSchema.bestDistance(old));
		old.map.put("walletCoins", "x");
		old.map.put("walletCoins_bak", "y");
		SaveSchema.open(old);
		check("damaged value and backup -> 0, no crash", 0L, w.coins());

		check("new best", true, SaveSchema.raise(old, SaveSchema.BEST_DISTANCE, 400));
		check("not a best", false, SaveSchema.raise(old, SaveSchema.BEST_DISTANCE, 399));
		check("best backed up", "400", old.map.get("bestDistance_bak"));
		w.earnGems(3);
		w.earnStars(2);
		check("gems spend", true, w.spendGems(2));
		check("gems left", 1, w.gems());
		check("stars short", false, w.spendStars(3));

		old.map.put("schemaVersion", "7");
		SaveSchema.open(old);
		check("newer version left alone", "7", old.map.get("schemaVersion"));
	}

	private static void powerUps() {
		final PowerUps p = new PowerUps();
		check("nothing on", 0, p.timedCount());
		check("rock without cover crashes", -1, p.absorbRockHit());
		check("plain coin x1", 1, p.coinMultiplier(false));

		p.activate(PowerUps.MAGNET, 8f);
		p.activate(PowerUps.DOUBLE, 10f);
		check("two timed on", 2, p.timedCount());
		check("double coins x2", 2, p.coinMultiplier(false));
		p.tick(3f);
		p.activate(PowerUps.MAGNET, 8f);
		check("same kind refreshes, not adds", true, Math.abs(p.secondsLeft(PowerUps.MAGNET) - 8f) < 0.001f);
		p.activate(PowerUps.GOLDEN, 8f);
		check("third replaces the one nearest its end", false, p.isActive(PowerUps.DOUBLE));
		check("still two timed", 2, p.timedCount());
		check("golden doubles coins", 2, p.coinMultiplier(false));

		p.clear();
		p.activate(PowerUps.FRENZY, 8f);
		p.activate(PowerUps.GOLDEN, 8f);
		check("frenzy x golden = 4", 4, p.coinMultiplier(false));
		check("never above 4", 4, p.coinMultiplier(true));

		p.clear();
		p.activate(PowerUps.SHIELD, 0f);
		p.activate(PowerUps.INVINCIBLE, 5f);
		p.activate(PowerUps.MAGNET, 8f);
		check("shield takes no timed place", 2, p.timedCount());
		check("invincible takes the hit first", PowerUps.INVINCIBLE, p.absorbRockHit());
		check("and the shield is kept", true, p.isActive(PowerUps.SHIELD));
		check("invincible runs out", 1 << PowerUps.INVINCIBLE, p.tick(5.1f));
		check("then the shield takes it", PowerUps.SHIELD, p.absorbRockHit());
		check("shield is used up", -1, p.absorbRockHit());
		check("ring drains", true, p.fraction(PowerUps.MAGNET) > 0.3f && p.fraction(PowerUps.MAGNET) < 0.4f);

		final PowerUps.Spawner s = new PowerUps.Spawner();
		check("no orb at the very start", -1, s.pick(0f, 0f));
		s.tick(9f);
		check("a losing roll", -1, s.pick(0.06f, 0f));
		final int first = s.pick(0f, 0f);
		check("first orb", PowerUps.FRENZY, first);
		s.tick(24f);
		check("not within 25 s", -1, s.pick(0f, 0f));
		s.tick(2f);
		check("not the same kind within 60 s", PowerUps.SHIELD, s.pick(0f, 0f));
		s.tick(35f);
		check("back after 60 s", PowerUps.FRENZY, s.pick(0f, 0f));
		boolean valid = true;
		for (int i = 0; i < 200; i++) {
			s.tick(26f);
			final int kind = s.pick(0f, (i % 97) / 97f);
			valid &= kind >= 0 && kind < PowerUps.COUNT;
		}
		check("every pick is a real kind", true, valid);

		p.clear();
		check("normal speed and jump", true, p.speedBoost() == 1f && p.jumpHeightFactor() == 1f);
		p.activate(PowerUps.TURBO, 5f);
		p.activate(PowerUps.SUPER_JUMP, 8f);
		check("super jump height", true, p.jumpHeightFactor() == PowerUps.SUPER_JUMP_HEIGHT);
		p.tick(0.5f);
		check("turbo winds up", true, Math.abs(p.speedBoost() - 1.1f) < 0.001f);
		p.tick(0.6f);
		check("turbo full", true, Math.abs(p.speedBoost() - 1.2f) < 0.001f);
		for (int i = 0; i < 300; i++)
			p.tick(1f / 60f);
		check("turbo gone after its time", true, p.speedBoost() == 1f && !p.isActive(PowerUps.TURBO));
	}

	private static void treasures() {
		float sum = 0f;
		for (float w : Treasures.LOOT_WEIGHT)
			sum += w;
		check("loot odds add up to 1", true, Math.abs(sum - 1f) < 0.0001f);
		check("loot low roll is coins", Treasures.LOOT_COINS, Treasures.lootKind(0f));
		check("loot top roll is the trail", Treasures.LOOT_TRAIL, Treasures.lootKind(0.995f));

		final MemoryStore store = new MemoryStore();
		SaveSchema.open(store);
		final Wallet w = new Wallet(store);
		final Treasures t = new Treasures(store, w);
		check("no key, no chest", true, t.openChest(0f, 0f) == null);
		t.addKey();
		check("coin chest minimum", 60, t.openChest(0f, 0f).coins);
		check("key used up", 0, t.keys());
		t.addKey();
		check("coin chest maximum", 150, t.openChest(0f, 0.999f).coins);
		check("chest coins reach the wallet", 210L, w.coins());
		t.addKey();
		check("gem chest 3..8", 8, t.openChest(0.5f, 0.999f).gems);
		t.addKey();
		check("star chest", 1, t.openChest(0.80f, 0f).stars);
		t.addKey();
		check("letter chest gives a letter", 0, t.openChest(0.90f, 0f).letterSet);
		check("one letter held", 1, Integer.bitCount(t.letters(0)));

		Treasures.Reward last = null;
		while (t.currentSet() == 0) {
			final int missing = t.missingLetter(0.5f);
			check("missing letter is really missing", 0, t.letters(0) & 1 << missing);
			last = t.collectLetter(0, missing);
		}
		check("SNOW pays 300", 300, last.coins);
		check("SNOW pays 2 gems", 2, last.gems);
		check("then RIDER", 1, t.currentSet());
		check("a letter twice is only a consolation", 20, t.collectLetter(0, 0).coins);
		for (int i = 0; i < 5; i++)
			last = t.collectLetter(1, i);
		check("RIDER gives the snow trail", Treasures.TRAIL_SNOW_WHITE, last.trail);
		for (int i = 0; i < 9; i++)
			last = t.collectLetter(2, i);
		check("ADVENTURE pays 1500", 1500, last.coins);
		check("ADVENTURE gives a board part", 1, t.boardParts());
		check("all sets start again", 0, t.letters(0) + t.letters(1) + t.letters(2));

		check("postcard once", true, SaveSchema.firstPostcard(store, 500));
		check("not twice", false, SaveSchema.firstPostcard(store, 500));
		check("next milestone", true, SaveSchema.firstPostcard(store, 1000));

		final Treasures.Drops d = new Treasures.Drops(0.5f, 0.5f, 0.5f);
		check("nothing at the start", -1, d.pick(false, 0.5f));
		int gems = 0, letters = 0, keys = 0;
		for (int m = 0; m < 12000; m += 20) { // 12 km, one section every 20 m
			d.travel(20f);
			final int type = d.pick(false, 0.5f);
			if (type == Treasures.GEM)
				gems++;
			else if (type == Treasures.LETTER)
				letters++;
			else if (type == Treasures.KEY)
				keys++;
		}
		check("about a gem per 400 m", true, gems >= 25 && gems <= 31);
		check("about a letter per 600 m", true, letters >= 17 && letters <= 21);
		check("about a key per 1.5 km", true, keys >= 7 && keys <= 9);
		final Treasures.Drops e = new Treasures.Drops(0.9f, 0.9f, 0.9f);
		e.keyCollected();
		e.travel(100f);
		check("chest not at once", -1, e.pick(true, 0.5f));
		e.travel(60f);
		check("chest within 500 m of its key", Treasures.CHEST, e.pick(true, 0.5f));
		e.travel(100f);
		check("one chest at a time", true, e.pick(true, 0.5f) != Treasures.CHEST);
	}

	private static void garage() {
		final MemoryStore store = new MemoryStore();
		SaveSchema.open(store);
		final Wallet w = new Wallet(store);
		final Garage g = new Garage(store, w);
		check("first board is owned", true, g.owns(Garage.BOARD, 0));
		check("first board is in use", 0, g.selected(Garage.BOARD));
		check("first board changes nothing", true, g.jumpFactor() == 1f && g.speedCapFactor() == 1f
				&& g.spinFactor() == 1f && g.landingTolerance() == 0f && g.coinPull() == 0f);
		check("no money, no board", false, g.buy(Garage.BOARD, 1));
		check("nor can it be chosen", false, g.select(Garage.BOARD, 1));
		w.earnCoins(100000);
		check("buy the second board", true, g.buy(Garage.BOARD, 1));
		check("it is put on", 1, g.selected(Garage.BOARD));
		check("500 coins taken", 99500L, w.coins());
		check("not twice", false, g.buy(Garage.BOARD, 1));
		check("upgrade costs 20%", 100, g.upgradePrice(1)[0]);
		check("three upgrades", true, g.upgrade(1) && g.upgrade(1) && g.upgrade(1));
		check("then full", true, g.upgradePrice(1) == null && !g.upgrade(1));
		check("100+175+250 taken", 98975L, w.coins());
		check("the first board has no upgrades", true, g.upgradePrice(0) == null);
		check("board 3 also needs gems", false, g.buy(Garage.BOARD, 3));
		check("coins untouched when gems are short", 98975L, w.coins());

		for (int b = 0; b < Garage.BOARD_NAME.length; b++)
			for (int s = 0; s < Garage.STATS; s++)
				check("stat stays within 0..1", true, Garage.stat(b, 99, s) >= 0f && Garage.stat(b, 99, s) <= 1f);
		for (int b = 0; b < Garage.BOARD_NAME.length; b++) {
			final MemoryStore each = new MemoryStore();
			SaveSchema.open(each);
			final Wallet rich = new Wallet(each);
			rich.earnCoins(10000000);
			rich.earnGems(10000);
			final Garage max = new Garage(each, rich);
			max.buy(Garage.BOARD, b);
			while (max.upgrade(b)) {
			}
			check("jump at most +10%", true, max.jumpFactor() <= 1.1001f);
			check("speed at most +6%", true, max.speedCapFactor() <= 1.0601f);
			check("spin at most +25%", true, max.spinFactor() <= 1.2501f);
			check("landing at most 12 degrees", true, max.landingTolerance() <= 12.001f);
		}

		check("the last board by parts needs three", false, g.hasAllParts());
		final Treasures t = new Treasures(store, w);
		store.writeInt(Treasures.BOARD_PARTS, 3);
		check("three parts make it free", 0, g.price(Garage.BOARD, Garage.LEGENDARY)[0]);
		check("claim it", true, g.buy(Garage.BOARD, Garage.LEGENDARY));
		check("it brings a gold trail", Garage.TRAIL_GOLD, g.trailInUse());

		check("a rider costs stars", false, g.buy(Garage.RIDER, 1));
		w.earnStars(3);
		check("three stars buy her jacket", true, g.buy(Garage.RIDER, 1));
		check("stars taken", 0, w.stars());

		check("reward trails are not sold", false, g.buy(Garage.TRAIL, Garage.TRAIL_AURORA));
		check("rose trail sold", true, g.buy(Garage.TRAIL, Garage.TRAIL_ROSE));
		check("a chosen trail beats the gold one", Garage.TRAIL_ROSE, g.trailInUse());
		store.writeInt(Treasures.TRAILS, 16 | Treasures.TRAIL_SNOW_WHITE);
		check("letter reward unlocks snow white", true, g.owns(Garage.TRAIL, Garage.TRAIL_WHITE));
		check("a new reader sees the same", Garage.TRAIL_ROSE, new Garage(store, w).selected(Garage.TRAIL));
		check("parts count unchanged", 3, t.boardParts());

		check("5 km pays a star", 1, Rules.milestoneStars(5000));
		check("500 m pays nothing", 0, Rules.milestoneCoins(500));
	}

	private static void shopAndGift() {
		final MemoryStore store = new MemoryStore();
		SaveSchema.open(store);
		final Wallet w = new Wallet(store);
		final Treasures t = new Treasures(store, w);
		final Shop shop = new Shop(store, w, t);
		check("nothing without money", true, shop.buy(Shop.KEY, 0f, 0f) == null && t.keys() == 0);
		w.earnCoins(500);
		check("key bought", true, shop.buy(Shop.KEY, 0f, 0f) != null && t.keys() == 1 && w.coins() == 300);
		check("shield stored", true, shop.buy(Shop.START_SHIELD, 0f, 0f) != null && shop.held(Shop.START_SHIELD) == 1);
		check("shield used once", true, shop.use(Shop.START_SHIELD) && !shop.use(Shop.START_SHIELD));
		check("a key is not a start item", false, shop.use(Shop.KEY));
		check("chest needs gems", true, shop.buy(Shop.CHEST, 0f, 0f) == null);
		w.earnGems(6);
		final long before = w.coins();
		check("chest opens at once", true, shop.buy(Shop.CHEST, 0f, 0f) != null && w.coins() > before);
		check("the pocket key stays", 1, t.keys());
		w.earnCoins(100000);
		for (int i = 0; i < 20; i++)
			shop.buy(Shop.START_MAGNET, 0f, 0f);
		check("at most nine stored", Shop.MOST, shop.held(Shop.START_MAGNET));

		final DailyGift gift = new DailyGift(store, w, t);
		check("a gift on the first day", true, gift.ready(100) && gift.day(100) == 1);
		check("day one pays 20", 20, gift.claim(100, 0f, 0f).coins);
		check("once a day", true, gift.claim(100, 0f, 0f) == null);
		check("next day is day two", 2, gift.day(101));
		for (int d = 101; d <= 105; d++)
			gift.claim(d, 0f, 0f);
		check("seventh day", 7, gift.day(106));
		check("seventh day is a chest", true, gift.claim(106, 0f, 0f).coins >= 60);
		check("then day one again", 1, gift.day(107));
		gift.claim(107, 0f, 0f);
		check("a missed day starts over", 1, gift.day(110));
		check("a clock set back gives nothing", false, gift.ready(90));
	}

	private static void goalsAndWeekly() {
		final MemoryStore store = new MemoryStore();
		SaveSchema.open(store);
		final Wallet w = new Wallet(store);

		RunGoal g = RunGoal.of(RunGoal.TIME, 0);
		check("time trial asks 500 m", 500, g.target);
		check("with 48 seconds", 48, g.limit);
		check("not yet", RunGoal.PLAYING, g.update(10f, 120, 0, 0));
		check("won in time", RunGoal.WON, g.update(10f, 500, 0, 0));
		check("decided only once", RunGoal.PLAYING, g.update(100f, 900, 0, 0));
		g = RunGoal.of(RunGoal.TIME, 0);
		check("too slow loses", RunGoal.LOST, g.update(49f, 500, 0, 0));
		check("trick show won by score", RunGoal.WON, RunGoal.of(RunGoal.TRICK, 0).update(1f, 0, 0, 200));
		check("coin rush grows with wins", 56, RunGoal.of(RunGoal.COLLECT, 2).target);
		check("top level holds", RunGoal.of(RunGoal.TRICK, 20).target, RunGoal.of(RunGoal.TRICK, 99).target);
		check("endless never ends by goal", RunGoal.PLAYING, RunGoal.of(RunGoal.ENDLESS, 0).update(1f, 9999, 99, 999));

		check("first win of the day gives a star", 1, RunGoal.reward(store, w, RunGoal.TIME, 500));
		check("second does not", 0, RunGoal.reward(store, w, RunGoal.TIME, 500));
		check("coins every win", 200L, w.coins());
		check("wins counted", 2, RunGoal.wins(store, RunGoal.TIME));

		// --- mode mastery: per-mode records, the mastered flag, and the one-time star rewards ---
		final MemoryStore ms = new MemoryStore();
		SaveSchema.open(ms);
		check("fresh: time not mastered", false, RunGoal.mastered(ms, RunGoal.TIME));
		check("fresh: nothing to claim", false, RunGoal.claimMastery(ms, RunGoal.TIME));
		RunGoal.recordBest(ms, RunGoal.TIME, 1200, 0, 0);
		check("1200 m masters time trial", true, RunGoal.mastered(ms, RunGoal.TIME));
		check("the record is kept", 1200, RunGoal.best(ms, RunGoal.TIME));
		RunGoal.recordBest(ms, RunGoal.TIME, 900, 0, 0);
		check("a weaker run does not lower it", 1200, RunGoal.best(ms, RunGoal.TIME));
		check("first mastery pays", true, RunGoal.claimMastery(ms, RunGoal.TIME));
		check("it pays only once", false, RunGoal.claimMastery(ms, RunGoal.TIME));
		check("one of five mastered", 1, RunGoal.masteredCount(ms));
		check("no grand reward yet", false, RunGoal.claimGrandMastery(ms));
		RunGoal.recordBest(ms, RunGoal.TRICK, 0, 0, 500); // trick mastery is by score
		RunGoal.recordBest(ms, RunGoal.COLLECT, 0, 50, 0); // coin rush by coins
		RunGoal.recordBest(ms, RunGoal.ZEN, 2000, 0, 0); // zen by distance
		SaveSchema.raise(ms, SaveSchema.BEST_DISTANCE, 3000); // endless rides on the global best
		check("all five mastered", 5, RunGoal.masteredCount(ms));
		check("grand reward pays", true, RunGoal.claimGrandMastery(ms));
		check("grand pays only once", false, RunGoal.claimGrandMastery(ms));

		final Weekly weekly = new Weekly(store, w);
		check("a week starts on Monday", true, Weekly.week(4) != Weekly.week(3) && Weekly.week(4) == Weekly.week(10));
		check("seven days on a Monday", 7, Weekly.daysLeft(4));
		for (long wk = 0; wk < 12; wk++)
			check("three different weekly missions " + wk, true, Weekly.kind(wk, 0) != Weekly.kind(wk, 1)
					&& Weekly.kind(wk, 1) != Weekly.kind(wk, 2) && Weekly.kind(wk, 0) != Weekly.kind(wk, 2));
		final long day = 1000;
		final int[] run = new int[Weekly.KINDS];
		for (int k = 0; k < Weekly.KINDS; k++)
			run[k] = Weekly.target(k) / 2 + 1;
		final long coins = w.coins();
		final int stars = (int) w.stars();
		int survive = 0;
		for (int i = 0; i < 3; i++)
			if (Weekly.kind(Weekly.week(day), i) == Weekly.SURVIVE)
				survive = 1;
		check("half way pays nothing", 0, weekly.report(day, run));
		check("second half completes", 3 - survive, weekly.report(day, run));
		check("paid once", 0, weekly.report(day, run));
		check("coins paid", coins + (3 - survive) * 150L, w.coins());
		check("stars paid", stars + (3 - survive) * 2, (int) w.stars());
		check("a new week is blank", 0, weekly.progress(day + 7, 0));
		check("and unpaid", false, weekly.done(day + 7, 0));
	}

	private static void lands() {
		check("starts on the peaks", World.PEAKS, World.biomeAt(0f));
		check("forest after a kilometre", World.FOREST, World.biomeAt(1000f));
		check("then the village", World.VILLAGE, World.biomeAt(2500f));
		check("and round again", World.PEAKS, World.biomeAt(4000f));
		final World world = new World();
		check("nothing at the start", World.NONE, world.propAt(10f, 0f));
		int placed = 0;
		float last = 0f;
		boolean roomy = true, right = true;
		for (float m = 0f; m < 10000f; m += 7f) {
			final int p = world.propAt(m, (m * 0.0137f) % 1f);
			if (p == World.NONE)
				continue;
			roomy &= m - last >= World.ROOM;
			right &= p >= 0 && p < World.PROPS;
			right &= World.biomeAt(m) != World.FOREST || p == World.DEER || p == World.HARE || p == World.FOX
					|| p == World.BEAR || p == World.WOLF || p == World.BIRD || p == World.CAMPFIRE;
			last = m;
			placed++;
		}
		check("never crowded", true, roomy);
		check("the right animals", true, right);
		check("about one every forty metres", true, placed > 210 && placed < 270);
	}

	private static void seasons() {
		check("no event today in early December", true, Season.on(12, 10) == null);
		check("winter festival crosses the new year", Season.NAME[0], Season.on(1, 3));
		check("and starts mid December", Season.NAME[0], Season.on(12, 15));
		check("spooky nights", Season.NAME[3], Season.on(10, 31));
		check("a fifth more", 20, Season.bonus(Season.NAME[1], 100));
		check("nothing without an event", 0, Season.bonus(null, 100));
		check("zen has no goal", RunGoal.PLAYING, RunGoal.of(RunGoal.ZEN, 0).update(99f, 9999, 99, 999));
		check("zen stays zen", RunGoal.ZEN, RunGoal.of(RunGoal.ZEN, 3).mode);
	}

	private static void events() {
		final Events e = new Events();
		check("quiet before 400 m", Events.NONE, e.update(1f, 100f, 0.2f));
		check("still no event", Events.NONE, e.kind());
		e.update(1f, 400f, 0.2f);
		check("the first one in the peaks is an avalanche", Events.AVALANCHE, e.kind());
		check("it fades in", true, e.strength() < 0.1f);
		check("not over half way", Events.NONE, e.update(6f, 450f, 0.2f));
		check("ridden out", Events.AVALANCHE, e.update(7f, 500f, 0.2f));
		check("counted", 1, e.survived());
		e.update(1f, 800f, 0.2f);
		check("room before the next", Events.NONE, e.kind());
		e.update(1f, 3200f, 0.2f);
		check("an ice cave in the frozen canyon", Events.CAVE, e.kind());
	}

	private static void journey() {
		final MemoryStore s = new MemoryStore();
		final Wallet w = new Wallet(s);
		final Journey j = new Journey(s, w);
		check("starts at the first stage", 0, j.step());
		check("1200 m is not enough", 0, j.report(1200, 0, 0));
		check("kept", 1200, j.progress());
		check("2000 m in all pays", 100, j.report(900, 0, 0));
		check("next stage", 1, j.step());
		check("count starts again", 0, j.progress());
		j.report(700, 0, 0);
		j.report(600, 0, 0);
		check("best run is not added up", 700, j.progress());
		check("one long run does it", 150, j.report(1100, 0, 0));
		check("coins in the wallet", 250L, w.coins());
		check("a text for every stage", true, Journey.describe(Journey.STAGES - 1).contains("200"));
	}

	private static void revival() {
		final MemoryStore s = new MemoryStore();
		final Wallet w = new Wallet(s);
		check("a poor rider gets no offer", Revive.NOT_OFFERED, Revive.offer(w, false));
		w.earnCoins(500);
		check("coins will do", Revive.FOR_COINS, Revive.offer(w, false));
		w.earnGems(3);
		check("gems first", Revive.FOR_GEMS, Revive.offer(w, false));
		check("once a run", Revive.NOT_OFFERED, Revive.offer(w, true));
		check("paid", true, Revive.pay(w, Revive.FOR_GEMS));
		check("gems gone", 0, w.gems());
		check("nothing to pay for no offer", false, Revive.pay(w, Revive.NOT_OFFERED));
	}
}
