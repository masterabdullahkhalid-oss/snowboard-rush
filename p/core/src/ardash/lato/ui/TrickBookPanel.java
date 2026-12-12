package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Wallet;

/**
 * C9: Trick Book — reference panel showing all unlocked tricks with
 * their names, how to perform them, and base point values.
 */
public class TrickBookPanel extends Panel {

	private static final String[] NAME = {
		"Ollie", "Method Grab", "Nose Grab", "Indy Grab",
		"180 Spin", "360 Spin", "540 Spin", "720 Spin",
		"Grind", "Combo x3", "Combo x5", "Perfect Landing"
	};
	private static final String[] HOW = {
		"Tap jump on flat or slope",
		"Hold grab while in air",
		"Hold grab (nose) while in air",
		"Hold grab (indy) while in air",
		"Half rotation in air",
		"Full spin in air",
		"Spin 1.5 rotations",
		"Double spin in air",
		"Land on a rail from the air",
		"3 tricks without crashing",
		"5 tricks without crashing",
		"Land on downslope perfectly"
	};
	private static final int[] POINTS = { 10, 40, 35, 45, 25, 60, 90, 130, 30, 80, 150, 70 };
	private static final Color[] COL = {
		new Color(0.7f, 0.9f, 1.0f, 1f), new Color(0.9f, 0.5f, 1.0f, 1f),
		new Color(1.0f, 0.7f, 0.3f, 1f), new Color(0.4f, 1.0f, 0.6f, 1f),
		new Color(0.7f, 0.9f, 1.0f, 1f), new Color(0.9f, 0.5f, 1.0f, 1f),
		new Color(1.0f, 0.7f, 0.3f, 1f), new Color(0.4f, 1.0f, 0.6f, 1f),
		new Color(1.0f, 0.85f, 0.2f, 1f), new Color(1.0f, 0.4f, 0.4f, 1f),
		new Color(1.0f, 0.4f, 0.4f, 1f), new Color(0.4f, 1.0f, 0.4f, 1f)
	};

	private final Color tmp = new Color();

	public TrickBookPanel(Wallet wallet, Host host) { super(host, wallet); }

	@Override public String title()   { return "Trick Book"; }
	@Override protected String hint() { return "All tricks and their base points"; }

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float rowH = 9.5f * u;
		final float gap  = 1.5f * u;
		float gy = h - 2.5f * u - rowH;

		for (int i = 0; i < NAME.length; i++) {
			if (gy + rowH < 0) break;
			final float rx = 2f * u;
			final float rw = w - 4f * u;

			// row card
			card(batch, rx, gy, rw, rowH, COL[i]);

			// trick name
			text(batch, NAME[i], rx + 1.8f * u, gy + rowH * 0.58f, 2.8f * u, COL[i]);

			// how-to description
			tmp.set(0.75f, 0.75f, 0.75f, 1f);
			text(batch, HOW[i], rx + 1.8f * u, gy + rowH * 0.18f, 2.1f * u, tmp);

			// points badge on right
			tmp.set(1f, 0.88f, 0.3f, 1f);
			centred(batch, "+" + POINTS[i], rx + rw - 4.5f * u, gy + rowH * 0.37f, 2.5f * u, tmp);

			gy -= (rowH + gap);
		}
	}
}
