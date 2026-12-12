package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Wallet;

/**
 * G5: Vehicles stub — Sled, Snowmobile, Yeti Board shown as upcoming unlockables.
 * Full physics + art integration in a later batch (D3 / E-series).
 */
public class VehiclesPanel extends Panel {

	private static final String[] NAME  = { "Classic Sled", "Snowmobile", "Yeti Board" };
	private static final String[] ABOUT = { "Old-school speed", "Engine-powered rush", "Ride the legend" };
	private static final String[] HOW   = { "Collect 50 stars", "Win 10 runs", "Beat the Yeti boss" };
	private static final Color[]  COL   = {
		new Color(0.75f, 0.85f, 1.0f, 1f),
		new Color(0.95f, 0.60f, 0.20f, 1f),
		new Color(0.60f, 0.90f, 0.70f, 1f),
	};

	private final Color c = new Color();

	public VehiclesPanel(Wallet wallet, Host host) { super(host, wallet); }

	@Override public String title()   { return "Vehicles"; }
	@Override protected String hint() { return "New ways to ride — coming soon"; }

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float cw = Math.min(50f * u, (w - 10f * u) / 3f), ch = 52f * u;
		final float gap = 2.5f * u;
		final float left = (w - 3f * cw - 2f * gap) * 0.5f, top = h - 28f * u;

		for (int i = 0; i < NAME.length; i++) {
			final float x = left + i * (cw + gap), y = top - ch;
			card(batch, x, y, cw, ch, null);
			centred(batch, NAME[i], x + cw * 0.5f, y + ch - 6f * u, 3f * u, c.set(1f, 1f, 1f, alpha));
			// animated silhouette
			final float py = y + 30f * u + MathUtils.sin(time * 1.5f + i) * u;
			pen.glow(batch, x + cw * 0.5f, py, cw * 0.9f, cw * 0.4f, c.set(COL[i].r, COL[i].g, COL[i].b, 0.2f));
			pen.line(batch, x + cw * 0.15f, py, x + cw * 0.85f, py, cw * 0.14f,
					c.set(COL[i].r, COL[i].g, COL[i].b, 0.75f * alpha));
			text(batch, ABOUT[i], x + 1.5f * u, y + 12f * u, 1.9f * u, c.set(1f, 1f, 1f, 0.60f * alpha));
			glass(batch, x + 2f * u, y + 1.8f * u, cw - 4f * u, 7f * u);
			centred(batch, HOW[i], x + cw * 0.5f, y + 3.4f * u, 1.9f * u,
					c.set(STAR.r, STAR.g, STAR.b, alpha));
		}
		centred(batch, "Full vehicle physics coming in a future update.", w * 0.5f, top - ch - 7f * u,
				2.3f * u, c.set(1f, 1f, 1f, 0.45f * alpha));
	}
}
