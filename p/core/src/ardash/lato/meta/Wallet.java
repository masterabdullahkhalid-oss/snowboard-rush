package ardash.lato.meta;

import static ardash.lato.meta.SaveSchema.GEMS;
import static ardash.lato.meta.SaveSchema.STARS;
import static ardash.lato.meta.SaveSchema.TOTAL_COINS;
import static ardash.lato.meta.SaveSchema.WALLET_COINS;

/**
 * The player's money. Coins are counted twice on purpose: the wallet is what can be spent, the lifetime
 * total only ever grows (stats and the scarf unlocks use it). Gems and stars can be spent.
 */
public final class Wallet {

	private final SaveStore s;

	public Wallet(SaveStore store) {
		s = store;
	}

	public long coins() {
		return SaveSchema.readOr(s, WALLET_COINS, true, 0);
	}

	public long lifetimeCoins() {
		return SaveSchema.readOr(s, TOTAL_COINS, true, 0);
	}

	public int gems() {
		return (int) SaveSchema.readOr(s, GEMS, false, 0);
	}

	public int stars() {
		return (int) SaveSchema.readOr(s, STARS, false, 0);
	}

	public void earnCoins(long n) {
		if (n <= 0)
			return;
		SaveSchema.put(s, WALLET_COINS, true, sum(coins(), n));
		SaveSchema.put(s, TOTAL_COINS, true, sum(lifetimeCoins(), n));
		s.flush();
	}

	/** Take {@code n} coins from the wallet; false (and nothing taken) if there are not that many. */
	public boolean spendCoins(long n) {
		return take(WALLET_COINS, true, coins(), n);
	}

	public void earnGems(int n) {
		add(GEMS, gems(), n);
	}

	public boolean spendGems(int n) {
		return take(GEMS, false, gems(), n);
	}

	public void earnStars(int n) {
		add(STARS, stars(), n);
	}

	public boolean spendStars(int n) {
		return take(STARS, false, stars(), n);
	}

	private void add(String key, int has, int n) {
		if (n <= 0)
			return;
		SaveSchema.put(s, key, false, sum(has, n));
		s.flush();
	}

	private boolean take(String key, boolean isLong, long has, long n) {
		if (n < 0 || n > has)
			return false;
		SaveSchema.put(s, key, isLong, has - n);
		s.flush();
		return true;
	}

	private static long sum(long a, long b) {
		return a > Long.MAX_VALUE - b ? Long.MAX_VALUE : a + b;
	}
}
