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
		final float ch = 11.5f * u;
		final float gridW = cols * cw + (cols - 1) * gap;
		final float left = (w - gridW) * 0.5f;
		final float top = h - 29f * u;
		for (int i = 0; i < rows.length; i++) {
			final float x = left + (i % cols) * (cw + gap);
			final float y = top - (i / cols) * (ch + gap) - ch;
			card(batch, x, y, cw, ch, null);
			// big value near the top of the tile, quiet label along the bottom
			centred(batch, rows[i][0], x + cw * 0.5f, y + ch - 2.3f * u, 4.3f * u, tint(GOLD, 1f));
			centred(batch, rows[i][1], x + cw * 0.5f, y + 2.9f * u, 1.95f * u, tint(WHITE, 0.6f));
		}
	}
}
