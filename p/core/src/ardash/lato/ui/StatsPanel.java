package ardash.lato.ui;

import com.badlogic.gdx.graphics.g2d.Batch;

import ardash.lato.meta.Wallet;

/**
 * A dashboard of the player's records and lifetime totals. Decoupled from the game:
 * the caller supplies the already-formatted {value, label} rows through {@link Source},
 * so this panel only lays them out as a tidy grid of tiles.
 */
public class StatsPanel extends Panel {

	/** Supplies the stat rows; each entry is {bigValue, smallLabel}. Read fresh every frame. */
	public interface Source {
		String[][] rows();

		/** Best distance in metres, for the rank banner. */
		int bestForRank();

		/** Open the full rank ladder (the banner is the way in). */
		void openRanks();
	}

	private final Source src;

	public StatsPanel(Wallet wallet, Host host, Source src) {
		super(host, wallet);
		this.src = src;
	}

	@Override
	public String title() {
		return "Stats";
	}

	@Override
	protected void content(Batch batch) {
		final String[][] rows = src.rows();
		if (rows.length == 0)
			return;
		final float w = getWidth(), h = getHeight();
		final int cols = 2;
		final float gap = 2.6f * u;
		final float cw = Math.min(58f * u, (w - 10f * u - gap) / cols);
		final float ch = 10f * u;
		final float gridW = cols * cw + (cols - 1) * gap;
		final float left = (w - gridW) * 0.5f;

		// --- rank banner, seated in the gap between the title and the grid ---
		final int best = src.bestForRank();
		final String[] rn = ardash.lato.meta.Rules.RANK_NAMES;
		final int[] rf = ardash.lato.meta.Rules.RANK_FLOOR;
		final int tier = ardash.lato.meta.Rules.rankTier(best);
		final float bw = Math.min(94f * u, w - 7f * u), bx = (w - bw) * 0.5f, bh = 10f * u, byy = h - 27f * u;
		card(batch, bx, byy, bw, bh, GOLD);
		centred(batch, "RANK  " + rn[tier].toUpperCase(), bx + bw * 0.5f, byy + bh - 2.4f * u, 3.4f * u, tint(GOLD, 1f));
		if (tier < rn.length - 1) {
			final float frac = com.badlogic.gdx.math.MathUtils.clamp(
					(best - rf[tier]) / (float) (rf[tier + 1] - rf[tier]), 0f, 1f);
			centred(batch, (rf[tier + 1] - best) + " m to " + rn[tier + 1], bx + bw * 0.5f, byy + 3.4f * u, 1.8f * u,
					tint(WHITE, 0.72f));
			bar(batch, bx + 6f * u, byy + 1.5f * u, bw - 12f * u, 1.2f * u, frac, GOLD);
		} else {
			centred(batch, "Top rank — a true legend", bx + bw * 0.5f, byy + 3.4f * u, 2.0f * u, tint(WHITE, 0.8f));
		}
		// a chevron marks the banner as the way into the full rank ladder
		centred(batch, "›", bx + bw - 3.6f * u, byy + bh * 0.5f + 1.7f * u, 4f * u, tint(WHITE, 0.55f));
		area(bx, byy, bw, bh, new Runnable() {
			public void run() {
				host.click(true);
				close();
				src.openRanks();
			}
		});

		final float top = h - 33f * u;
		for (int i = 0; i < rows.length; i++) {
			final float x = left + (i % cols) * (cw + gap);
			final float y = top - (i / cols) * (ch + gap) - ch;
			card(batch, x, y, cw, ch, null);
			// big value near the top of the tile, quiet label along the bottom
			centred(batch, rows[i][0], x + cw * 0.5f, y + ch - 2.0f * u, 3.8f * u, tint(GOLD, 1f));
			centred(batch, rows[i][1], x + cw * 0.5f, y + 2.8f * u, 1.8f * u, tint(WHITE, 0.6f));
		}
	}
}
