package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.RunGoal;
import ardash.lato.meta.SaveStore;
import ardash.lato.meta.Wallet;

/** The ways to ride: endless, or a run with something to win. */
public class ModesPanel extends Panel {

	private static final Color[] ACCENT = { new Color(0.45f, 0.86f, 1f, 1f), new Color(1f, 0.55f, 0.40f, 1f),
			new Color(0.72f, 0.55f, 1f, 1f), new Color(1f, 0.82f, 0.28f, 1f), new Color(0.43f, 0.91f, 0.66f, 1f) };

	/** What choosing a mode does. */
	public interface Choice {
		void ride(int mode);
	}

	private final SaveStore store;
	private final Choice choice;

	public ModesPanel(SaveStore store, Wallet wallet, Host host, Choice choice) {
		super(host, wallet);
		this.store = store;
		this.choice = choice;
	}

	@Override
	public String title() {
		return "Game modes";
	}

	@Override
	protected String hint() {
		final java.util.Calendar now = java.util.Calendar.getInstance();
		final String event = ardash.lato.meta.Season.on(now.get(java.util.Calendar.MONTH) + 1,
				now.get(java.util.Calendar.DAY_OF_MONTH));
		return event != null ? event + " is on: a fifth more coins from every run"
				: "Every win makes the next target a step harder";
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight(), gap = 3f * u;
		final int n = RunGoal.NAME.length;
		final float cw = Math.min(36f * u, (w - gap * (n + 1)) / n), ch = 63f * u;
		final float left = (w - n * cw - (n - 1) * gap) * 0.5f, y = h - 19f * u - ch;
		final int mastered = RunGoal.masteredCount(store);
		centred(batch, mastered + " / " + n + " MODES MASTERED", w * 0.5f, h - 16f * u, 2.3f * u,
				tint(GOLD, mastered >= n ? 1f : 0.82f));
		for (int i = 0; i < RunGoal.NAME.length; i++) {
			final int mode = i;
			final float x = left + i * (cw + gap), mid = x + cw * 0.5f, my = y + ch - 14f * u;
			card(batch, x, y, cw, ch, null);
			rays(batch, mid, my, 13f * u, ACCENT[i], 0.07f);
			medal(batch, mid, my, 18f * u, ACCENT[i]);
			icon(batch, mode, mid, my, 5.4f * u, ACCENT[i]);
			if (RunGoal.mastered(store, mode)) { // a gold star pinned to the medal once the mode is mastered
				final float sx = mid + 7.5f * u, sy = my + 7.5f * u;
				star(batch, sx, sy, 3.9f * u, tint(NIGHT, 0.85f));
				star(batch, sx, sy, 3.1f * u, tint(GOLD, 1f));
			}
			centred(batch, RunGoal.NAME[i], mid, y + 33f * u, 3.6f * u, tint(WHITE, 1f));
			centred(batch, RunGoal.ABOUT[i], mid, y + 28.5f * u, 1.9f * u, tint(ACCENT[i], 1f));

			final int wins = RunGoal.wins(store, mode);
			glass(batch, x + 2.5f * u, y + 14f * u, cw - 5f * u, 11f * u);
			if (mode == RunGoal.ZEN) {
				centred(batch, "No score, no menus", mid, y + 20.5f * u, 2f * u, tint(WHITE, 1f));
				final int zbest = RunGoal.best(store, mode);
				centred(batch, zbest > 0 ? "Longest " + zbest + " m" : "A fall starts anew", mid, y + 16.5f * u,
						1.8f * u, zbest > 0 ? tint(GOLD, 0.9f) : tint(WHITE, 0.65f));
			} else if (mode == RunGoal.ENDLESS) {
				final int best = ardash.lato.meta.SaveSchema.bestDistance(store);
				if (best > 0) {
					centred(batch, "Best " + best + " m", mid, y + 20.5f * u, 2.2f * u, tint(WHITE, 1f));
					centred(batch, "Rank: " + ardash.lato.meta.Rules.RANK_NAMES[ardash.lato.meta.Rules.rankTier(best)],
							mid, y + 16.5f * u, 1.8f * u, tint(GOLD, 0.9f));
				} else {
					centred(batch, "No finish line", mid, y + 20.5f * u, 2.2f * u, tint(WHITE, 1f));
					centred(batch, "Best distance counts", mid, y + 16.5f * u, 1.8f * u, tint(WHITE, 0.65f));
				}
			} else {
				centred(batch, RunGoal.of(mode, wins).ask(), mid, y + 20.5f * u, 2.1f * u, tint(WHITE, 1f));
				final int rec = RunGoal.best(store, mode);
				final String recLabel = rec <= 0 ? "+" + RunGoal.REWARD_COINS + " coins"
						: "Best " + rec + (mode == RunGoal.TRICK ? " pts" : mode == RunGoal.COLLECT ? "" : " m");
				centred(batch, recLabel + "   Won " + wins, mid, y + 16.5f * u, 1.9f * u, tint(GOLD, 1f));
			}
			button(batch, x + 3f * u, y + 3.5f * u, cw - 6f * u, 8f * u, "Ride", mode == RunGoal.ENDLESS || mode == RunGoal.ZEN ? ICE : GOLD, true,
					new Runnable() {
						public void run() {
							host.click(true);
							choice.ride(mode);
						}
					});
		}
	}

	private void icon(Batch batch, int mode, float cx, float cy, float r, Color color) {
		if (mode == RunGoal.COLLECT) {
			picture(batch, CoinArt.region(0), cx - r * 1.15f, cy - r * 1.15f, r * 2.3f, 1f);
		} else if (mode == RunGoal.TIME) { // a stopwatch
			pen.dot(batch, cx, cy - r * 0.1f, r * 2f, tint(WHITE, 1f));
			pen.dot(batch, cx, cy - r * 0.1f, r * 1.55f, tint(NIGHT, 1f));
			pen.line(batch, cx, cy + r * 0.85f, cx, cy + r * 1.15f, r * 0.35f, tint(WHITE, 1f));
			final float a = 90f - time * 90f;
			pen.line(batch, cx, cy - r * 0.1f, cx + MathUtils.cosDeg(a) * r * 0.6f,
					cy - r * 0.1f + MathUtils.sinDeg(a) * r * 0.6f, r * 0.2f, tint(color, 1f));
		} else if (mode == RunGoal.TRICK) {
			star(batch, cx, cy, r * 1.15f, tint(WHITE, 1f));
			star(batch, cx, cy, r * 0.55f, tint(color, 1f));
		} else if (mode == RunGoal.ZEN) { // a quiet moon over still water
			pen.dot(batch, cx, cy + r * 0.3f, r * 1.4f, tint(WHITE, 1f));
			pen.dot(batch, cx + r * 0.4f, cy + r * 0.55f, r * 1.15f, tint(NIGHT, 1f));
			pen.line(batch, cx - r, cy - r * 0.6f, cx + r, cy - r * 0.6f, r * 0.22f, tint(color, 1f));
			pen.line(batch, cx - r * 0.55f, cy - r * 1.05f, cx + r * 0.55f, cy - r * 1.05f, r * 0.2f, tint(color, 1f));
		} else { // endless: a loop that never closes
			float px = cx, py = cy;
			for (int i = 1; i <= 32; i++) {
				final float a = i * 360f / 32f;
				final float x = cx + MathUtils.sinDeg(a) * r * 1.2f, y = cy + MathUtils.sinDeg(a * 2f) * r * 0.55f;
				pen.line(batch, px, py, x, y, r * 0.28f, tint(WHITE, 1f));
				px = x;
				py = y;
			}
		}
	}
}
