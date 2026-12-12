package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Wallet;

/**
 * G3: Pet companion stub — three pets shown with lock status.
 * Pets follow the rider and give small passive bonuses. Full behaviour in a later batch.
 */
public class PetPanel extends Panel {

	private static final String[] NAME  = { "Husky", "Arctic Fox", "Snow Owl" };
	private static final String[] ABOUT = { "Finds hidden coins on the slope",
			"Warns of stones ahead (small flash)", "Spots letter tiles from farther away" };
	private static final int[] UNLOCK_STARS = { 5, 10, 20 };
	private static final Color[] PET_COLOR = {
		new Color(0.75f, 0.80f, 0.95f, 1f),
		new Color(0.95f, 0.75f, 0.40f, 1f),
		new Color(0.70f, 0.90f, 1.00f, 1f),
	};

	private final Color c = new Color();

	public PetPanel(Wallet wallet, Host host) {
		super(host, wallet);
	}

	@Override public String title()   { return "Pets"; }
	@Override protected String hint() { return "Companions that run alongside you"; }

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float cw = Math.min(50f * u, (w - 10f * u) / 3f), ch = 52f * u;
		final float gap = 2.5f * u;
		final float left = (w - 3f * cw - 2f * gap) * 0.5f;
		final float top  = h - 28f * u;

		for (int i = 0; i < NAME.length; i++) {
			final float x = left + i * (cw + gap), y = top - ch;
			final boolean unlocked = false; // placeholder — full unlock in later batch
			card(batch, x, y, cw, ch, unlocked ? GREEN : null);
			centred(batch, NAME[i], x + cw * 0.5f, y + ch - 6f * u, 3f * u, c.set(1f, 1f, 1f, alpha));
			// animated pet blob
			final float py = y + 32f * u + MathUtils.sin(time * 2f + i) * u;
			final Color col = PET_COLOR[i];
			pen.glow(batch, x + cw * 0.5f, py, cw * 0.7f, cw * 0.7f, c.set(col.r, col.g, col.b, 0.25f));
			pen.dot(batch, x + cw * 0.5f, py, cw * 0.28f, c.set(col.r, col.g, col.b, 0.9f * alpha));
			// ears
			pen.dot(batch, x + cw * 0.37f, py + cw * 0.17f, cw * 0.09f, c.set(col.r * 0.8f, col.g * 0.8f, col.b * 0.8f, alpha));
			pen.dot(batch, x + cw * 0.63f, py + cw * 0.17f, cw * 0.09f, c.set(col.r * 0.8f, col.g * 0.8f, col.b * 0.8f, alpha));
			text(batch, ABOUT[i], x + 1.5f * u, y + 11.5f * u, 1.8f * u, c.set(1f, 1f, 1f, 0.60f * alpha));
			// unlock button
			glass(batch, x + 2f * u, y + 1.8f * u, cw - 4f * u, 7f * u);
			centred(batch, unlocked ? "Active" : UNLOCK_STARS[i] + " stars",
					x + cw * 0.5f, y + 3.4f * u, 2.4f * u,
					c.set(unlocked ? GREEN.r : STAR.r, unlocked ? GREEN.g : STAR.g, unlocked ? GREEN.b : STAR.b, alpha));
		}
		centred(batch, "Pets follow you on the slope and give passive bonuses.",
				w * 0.5f, top - ch - 7f * u, 2.3f * u, c.set(1f, 1f, 1f, 0.5f * alpha));
	}
}
