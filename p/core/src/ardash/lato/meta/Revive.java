package ardash.lato.meta;

/** One second chance per run, bought with what was earned riding. Pure Java. */
public final class Revive {

	public static final int GEMS = 3, COINS = 400;
	public static final int NOT_OFFERED = 0, FOR_GEMS = 1, FOR_COINS = 2;

	private Revive() {
	}

	/** What a revival would cost the rider now. */
	public static int offer(Wallet wallet, boolean usedThisRun) {
		if (usedThisRun)
			return NOT_OFFERED;
		if (wallet.gems() >= GEMS)
			return FOR_GEMS;
		return wallet.coins() >= COINS ? FOR_COINS : NOT_OFFERED;
	}

	public static boolean pay(Wallet wallet, int offer) {
		if (offer == FOR_GEMS)
			return wallet.spendGems(GEMS);
		return offer == FOR_COINS && wallet.spendCoins(COINS);
	}
}
