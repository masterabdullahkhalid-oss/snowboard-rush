package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;

import ardash.lato.meta.Rules;
import ardash.lato.meta.Wallet;

/**
 * The rank ladder: all of the lifetime tiers at a glance, highest first, the reached ones lit and the
 * current one crowned, so the player can see the whole journey. Opened from the rank banner on the
 * Stats screen. Which tiers count as reached is decided fresh every frame from the best distance.
 */
public class RanksPanel extends Panel {

	/** Supplies the best distance (m) that decides which tiers are reached. */
	public interface Source {
		int best();
	}

	private final Source src;

	public RanksPanel(Wallet wallet, Host host, Source src) {
		super(host, wallet);
		this.src = src;
	}

	@Override
	public String title() {
		return "Ranks";
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final String[] names = Rules.RANK_NAMES;
		final int[] floor = Rules.RANK_FLOOR;
		final int best = src.best();
		final int cur = Rules.rankTier(best);

		final float rw = Math.min(92f * u, w - 7f * u), rx = (w - rw) * 0.5f;
		final float rowH = 9.4f * u, gap = 1.7f * u, top = h - 16f * u;

		for (int row = 0; row < names.length; row++) {
			final int i = names.length - 1 - row; // tier index, highest tier at the top
			final float ry = top - row * (rowH + gap) - rowH;
			final float mcy = ry + rowH * 0.5f;
			final boolean reached = best >= floor[i];
			final boolean isCur = i == cur;

			card(batch, rx, ry, rw, rowH, isCur ? GOLD : null);
			if (isCur)
				glass(batch, rx, ry, rw, rowH);

			// tier medal carrying its number — gold when earned, a readable steel disc when still locked
			medal(batch, rx + 6.6f * u, mcy, 6.4f * u, reached ? tint(GOLD, 1f) : tint(WHITE, 0.32f));
			// the medal's heart is always dark, so the number is light either way — gold once the tier is earned
			centred(batch, "" + (i + 1), rx + 6.6f * u, mcy + 1.35f * u, 3.0f * u,
					reached ? tint(GOLD, 1f) : tint(WHITE, 0.9f));

			// name on the left, the distance it asks for in the middle
			text(batch, names[i].toUpperCase(), rx + 13f * u, mcy + 1.45f * u, 2.9f * u, tint(WHITE, reached ? 1f : 0.45f));
			final String need = i == 0 ? "START" : km(floor[i]);
			centred(batch, need, rx + rw - 16f * u, mcy + 1.0f * u, 2.0f * u, tint(WHITE, reached ? 0.72f : 0.4f));

			// the current rank is tagged YOU; the gold frame and the gold medals already show what is reached
			if (isCur)
				centred(batch, "YOU", rx + rw - 5.5f * u, mcy + 1.1f * u, 2.1f * u, tint(GOLD, 1f));
		}
	}

	/** Compact distance label: metres under a kilometre, otherwise kilometres with at most one decimal. */
	private static String km(int m) {
		if (m < 1000)
			return m + " M";
		final float k = m / 1000f;
		return (k == Math.floor(k) ? Integer.toString((int) k) : String.format(java.util.Locale.US, "%.1f", k)) + " KM";
	}
}
