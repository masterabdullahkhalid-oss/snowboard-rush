package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Wallet;

/**
 * G8: Gadgets stub — equippable one-shot items used at the start of a run.
 * Full equip/use logic in a later batch.
 */
public class GadgetsPanel extends Panel {

	private static final String[] NAME  = { "Rocket Start", "Coin Doubler", "Shield", "Super Jump", "Time Freeze" };
	private static final String[] ABOUT = {
		"+30% speed for 5 s at run start", "All coins ×2 for 20 s",
		"Survive one crash", "Jump height +80% for 15 s", "Freeze stones for 8 s"
	};
	private static final int[] COINS = { 150, 300, 200, 250, 350 };
	private static final Color[] COL  = {
		new Color(1.0f, 0.4f, 0.2f, 1f),
		new Color(1.0f, 0.85f, 0.2f, 1f),
		new Color(0.4f, 0.8f, 1.0f, 1f),
		new Color(0.6f, 1.0f, 0.4f, 1f),
		new Color(0.7f, 0.5f, 1.0f, 1f),
	};

	private final Color c = new Color();

	public GadgetsPanel(Wallet wallet, Host host) { super(host, wallet); }

	@Override public String title()   { return "Gadgets"; }
	@Override protected String hint() { return "One-shot boosts equipped before each run"; }

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final int cols = 3, rows = 2;
		final float gap = 2.5f * u;
		final float cw = Math.min(42f * u, (w - gap * (cols + 1)) / cols), ch = 30f * u;
		final float left = (w - cols * cw - (cols - 1) * gap) * 0.5f, top = h - 26f * u;

		for (int i = 0; i < NAME.length; i++) {
			final float x = left + (i % cols) * (cw + gap);
			final float y = top - ch - (i / cols) * (ch + gap);
			card(batch, x, y, cw, ch, null);
			centred(batch, NAME[i], x + cw * 0.5f, y + ch - 5.5f * u, 2.5f * u, c.set(1f, 1f, 1f, alpha));
			// icon
			final float ix = x + cw * 0.5f, iy = y + ch * 0.5f + u;
			pen.glow(batch, ix, iy, cw * 0.7f, cw * 0.5f, c.set(COL[i].r, COL[i].g, COL[i].b, 0.2f));
			pen.dot(batch, ix, iy, cw * 0.14f + MathUtils.sin(time * 2f + i) * 0.5f * u, c.set(COL[i].r, COL[i].g, COL[i].b, 0.9f * alpha));
			text(batch, ABOUT[i], x + 1.5f * u, y + 9.5f * u, 1.5f * u, c.set(1f, 1f, 1f, 0.55f * alpha));
			glass(batch, x + 1.5f * u, y + 1.8f * u, cw - 3f * u, 6f * u);
			centred(batch, COINS[i] + " coins", x + cw * 0.5f, y + 3.1f * u, 2f * u,
					c.set(GOLD.r, GOLD.g, GOLD.b, alpha));
		}
	}
}
