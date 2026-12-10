package ardash.lato.ui;

import com.badlogic.gdx.graphics.g2d.Batch;

import ardash.lato.meta.PowerUps;
import ardash.lato.meta.Wallet;
import ardash.lato.utils.Tutorial;

/** How to ride, what the orbs do, and who made the game. */
public class HelpPanel extends Panel {

	private static final String[] TABS = { "Riding", "Orbs", "Credits" };
	private static final String[][] RIDING = {
			{ "Tap", "Jump" },
			{ "Hold in the air", "Spin, then let go to land" },
			{ "Land flat", "Land along the slope for a perfect" },
			{ "Canyons, rocks", "Jump over them" },
			{ "Gems, keys", "Ride into them. A key opens a chest" } };
	private static final String[] ORB = { "Frenzy: coins fly to you and count double", "Shield: survives one rock",
			"Magnet: pulls nearby coins", "Double coins", "Invincible: no rock can stop you",
			"Golden board: double coins in style", "Turbo: faster", "Super jump: higher" };
	private static final String[] CREDITS = { "Snowboard Rush is built on Lato by Andreas Redmer and contributors",
			"Free software: GNU General Public License version 3",
			"Source code: github.com/masterabdullahkhalid-oss/snowboard-rush",
			"Sounds from free CC0 collections", "Nothing here is bought with real money" };

	public HelpPanel(Wallet wallet, Host host) {
		super(host, wallet);
	}

	@Override
	public String title() {
		return "Help";
	}

	@Override
	protected String[] tabs() {
		return TABS;
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float cw = Math.min(128f * u, w - 8f * u), left = (w - cw) * 0.5f;
		if (tab() == 0) {
			float y = h - 38f * u;
			for (String[] row : RIDING) {
				card(batch, left, y, cw, 9f * u, null);
				text(batch, row[0], left + 3f * u, y + 3.2f * u, 2.8f * u, tint(ICE, 1f));
				text(batch, row[1], left + 48f * u, y + 3.3f * u, 2.4f * u, tint(WHITE, 1f));
				y -= 10.5f * u;
			}
			button(batch, (w - 40f * u) * 0.5f, y + u, 40f * u, 7.5f * u, "Show the tips again", ICE, true,
					new Runnable() {
						public void run() {
							Tutorial.reset();
							host.click(true);
							say("Tips will show on your next ride");
						}
					});
		} else if (tab() == 1) {
			final float half = (cw - 2f * u) * 0.5f;
			for (int i = 0; i < PowerUps.COUNT; i++) {
				final float x = left + (i % 2) * (half + 2f * u), y = h - 40f * u - (i / 2) * 12.5f * u;
				card(batch, x, y, half, 11f * u, null);
				picture(batch, PowerArt.region(i), x + u, y + u, 9f * u, 1f);
				text(batch, ORB[i], x + 11f * u, y + 4.4f * u, 2.1f * u, tint(WHITE, 1f));
			}
		} else {
			float y = h - 38f * u;
			for (String line : CREDITS) {
				centred(batch, line, w * 0.5f, y, 2.8f * u, tint(WHITE, 0.9f));
				y -= 8f * u;
			}
		}
	}
}
