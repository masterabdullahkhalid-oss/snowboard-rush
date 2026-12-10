package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Wallet;
import ardash.lato.meta.Journey;
import ardash.lato.meta.Weekly;
import ardash.lato.utils.Missions;

/** Today's three missions and this week's three: what to do, how far along, what it pays. */
public class MissionsPanel extends Panel {

	private static final String[] TABS = { "Daily", "Weekly", "Journey" };
	private static final int FLAG = 0, COIN = 1, SPIN = 2, STAR_ICON = 3, ORB = 4, CHEST = 5;

	private final Weekly weekly;
	private final Journey journey;

	public MissionsPanel(Weekly weekly, Wallet wallet, Host host, Journey journey) {
		super(host, wallet);
		this.weekly = weekly;
		this.journey = journey;
	}

	@Override
	public String title() {
		return "Missions";
	}

	@Override
	protected String[] tabs() {
		return TABS;
	}

	@Override
	protected String hint() {
		if (tab() == 2)
			return "The expedition: one goal after another";
		return tab() == 0 ? "Finish all three for a bonus star" : "A new set every Monday";
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float cw = Math.min(124f * u, w - 8f * u), ch = 14.5f * u, left = (w - cw) * 0.5f;
		final long today = DailyPanel.today();

		if (tab() == 2) {
			expedition(batch, left, cw, ch);
			return;
		}

		int done = 0;
		float y = h - 31f * u - ch;
		if (tab() == 0) {
			for (Missions.Mission m : Missions.todays()) {
				final int icon = m.type == Missions.Type.DISTANCE ? FLAG
						: m.type == Missions.Type.COINS ? COIN : SPIN;
				row(batch, left, y, cw, ch, icon, m.describe(), m.done ? m.target : m.progress, m.target, m.done,
						"+" + Missions.REWARD_COINS, 0);
				done += m.done ? 1 : 0;
				y -= ch + 2.5f * u;
			}
		} else {
			final long week = Weekly.week(today);
			for (int i = 0; i < Weekly.SLOTS; i++) {
				final int kind = Weekly.kind(week, i);
				final int icon = kind == Weekly.DISTANCE || kind == Weekly.SURVIVE ? FLAG
						: kind == Weekly.PERFECT ? STAR_ICON
								: kind == Weekly.ORBS ? ORB : kind == Weekly.CHESTS ? CHEST : SPIN;
				final boolean won = weekly.done(today, i);
				row(batch, left, y, cw, ch, icon, Weekly.describe(kind),
						won ? Weekly.target(kind) : weekly.progress(today, i), Weekly.target(kind), won,
						"+" + Weekly.REWARD_COINS, Weekly.REWARD_STARS);
				done += won ? 1 : 0;
				y -= ch + 2.5f * u;
			}
		}

		// the tally: a star lights up for every mission done, and the time left
		final long rest = 86_400_000L - System.currentTimeMillis() % 86_400_000L;
		final String when = tab() == 0 ? "New in " + (rest / 3_600_000L) + "h " + (rest / 60_000L % 60L) + "m"
				: Weekly.daysLeft(today) + (Weekly.daysLeft(today) == 1 ? " day left" : " days left");
		final float size = 2.5f * u, pill = 22f * u + pen.width(when, size), px = w * 0.5f - pill * 0.5f,
				py = h - 30f * u;
		glass(batch, px, py, pill, 5.2f * u);
		for (int i = 0; i < 3; i++)
			star(batch, px + 5f * u + i * 4.6f * u, py + 2.6f * u, 1.9f * u,
					i < done ? tint(GOLD, 1f) : tint(WHITE, 0.20f));
		text(batch, when, px + 18.5f * u, py + 1.4f * u, size, tint(ICE, 1f));

		final float bw = 40f * u, beat = 1f + 0.025f * MathUtils.sin(time * 4f);
		button(batch, (w - bw * beat) * 0.5f, 11.5f * u, bw * beat, 7.6f * u, "Ride now", GOLD, true, new Runnable() {
			public void run() {
				host.click(true);
				host.ride();
			}
		});
	}

	/** The open stage and the two after it. */
	private void expedition(Batch batch, float left, float cw, float ch) {
		final float w = getWidth(), h = getHeight();
		final int step = journey.step();
		float y = h - 31f * u - ch;
		for (int i = 0; i < 3; i++) {
			final int stage = Math.min(step, Journey.STAGES - 3) + i;
			final boolean won = stage < step, open = stage == step;
			row(batch, left, y, cw, ch, open || won ? FLAG : STAR_ICON, Journey.NAME[stage] + ":  " + Journey.describe(stage),
					won ? Journey.target(stage) : open ? journey.progress() : 0, Journey.target(stage), won,
					String.valueOf(Journey.coins(stage)), Journey.stars(stage));
			y -= ch + 2.5f * u;
		}
		final String where = step >= Journey.STAGES ? "Expedition complete"
				: "Stage " + (step + 1) + " of " + Journey.STAGES;
		final float size = 2.5f * u, pill = pen.width(where, size) + 8f * u;
		glass(batch, w * 0.5f - pill * 0.5f, h - 30f * u, pill, 5.2f * u);
		centred(batch, where, w * 0.5f, h - 28.6f * u, size, tint(ICE, 1f));
		final float bw = 40f * u;
		button(batch, (w - bw) * 0.5f, 11.5f * u, bw, 7.6f * u, "Ride now", GOLD, true, new Runnable() {
			public void run() {
				host.click(true);
				host.ride();
			}
		});
	}

	private void row(Batch batch, float left, float y, float cw, float ch, int icon, String what, int progress,
			int target, boolean done, String pays, int stars) {
		final Color accent = done ? GREEN : icon == FLAG ? ICE : icon == COIN || icon == STAR_ICON ? GOLD : GEM;
		card(batch, left, y, cw, ch, done ? GREEN : null);

		final float mx = left + 9f * u, my = y + ch * 0.5f;
		medal(batch, mx, my, 11f * u, accent);
		icon(batch, icon, mx, my, 3.2f * u, accent);

		final float tx = left + 18f * u, barW = cw - 18f * u - 46f * u;
		final float room = cw - 18f * u - (stars > 0 ? 24f : 18f) * u - 5f * u;
		final float letters = Math.min(2.9f * u, 2.9f * u * room / pen.width(what, 2.9f * u)); // long goals shrink to fit
		text(batch, what, tx, y + ch - 5.8f * u, letters, tint(WHITE, 1f));
		bar(batch, tx, y + 3.2f * u, barW, 2.2f * u, done ? 1f : progress / (float) Math.max(1, target), accent);
		text(batch, progress + "/" + target, tx + barW + 2f * u, y + 3.3f * u, 2.1f * u, tint(WHITE, 0.85f));

		final float rw = (stars > 0 ? 24f : 18f) * u, rx = left + cw - rw - 2.5f * u, ry = y + 3.2f * u,
				rh = ch - 6.4f * u;
		if (done) {
			gradient(batch, rx, ry, rw, rh, 3f * u, GREEN, CARD_FOOT, 0.9f);
			pen.line(batch, rx + rw * 0.38f, ry + rh * 0.52f, rx + rw * 0.47f, ry + rh * 0.34f, u, tint(WHITE, 1f));
			pen.line(batch, rx + rw * 0.47f, ry + rh * 0.34f, rx + rw * 0.64f, ry + rh * 0.70f, u, tint(WHITE, 1f));
		} else {
			glass(batch, rx, ry, rw, rh);
			picture(batch, CoinArt.region(0), rx + 1.6f * u, ry + rh * 0.5f - 2.6f * u, 5.2f * u, 1f);
			text(batch, pays, rx + 7.4f * u, ry + rh * 0.5f - 1.4f * u, 2.8f * u, tint(GOLD, 1f));
			if (stars > 0) {
				star(batch, rx + rw - 5.4f * u, ry + rh * 0.5f, 1.9f * u, tint(GOLD, 1f));
				text(batch, String.valueOf(stars), rx + rw - 3.2f * u, ry + rh * 0.5f - 1.4f * u, 2.8f * u,
						tint(WHITE, 1f));
			}
		}
	}

	private void icon(Batch batch, int kind, float cx, float cy, float r, Color color) {
		if (kind == COIN) {
			picture(batch, CoinArt.region(0), cx - r * 1.15f, cy - r * 1.15f, r * 2.3f, 1f);
		} else if (kind == CHEST) {
			picture(batch, TreasureArt.region(ardash.lato.meta.Treasures.CHEST), cx - r * 1.25f, cy - r * 1.2f,
					r * 2.5f, 1f);
		} else if (kind == STAR_ICON) {
			star(batch, cx, cy, r * 1.2f, tint(WHITE, 1f));
		} else if (kind == ORB) {
			pen.dot(batch, cx, cy, r * 2.1f, tint(color, 1f));
			pen.dot(batch, cx - r * 0.3f, cy + r * 0.3f, r * 0.7f, tint(WHITE, 0.9f));
		} else if (kind == FLAG) {
			pen.line(batch, cx - r * 0.55f, cy - r, cx - r * 0.55f, cy + r, r * 0.24f, tint(WHITE, 1f));
			pen.triangle(batch, cx - r * 0.45f, cy + r * 1.05f, cx - r * 0.45f, cy - r * 0.05f, cx + r * 0.95f,
					cy + r * 0.5f, tint(color, 1f));
		} else {
			float x = cx + MathUtils.cosDeg(40f) * r, y = cy + MathUtils.sinDeg(40f) * r;
			for (int a = 70; a <= 340; a += 30) {
				final float nx = cx + MathUtils.cosDeg(a) * r, ny = cy + MathUtils.sinDeg(a) * r;
				pen.line(batch, x, y, nx, ny, r * 0.26f, tint(WHITE, 1f));
				x = nx;
				y = ny;
			}
			pen.triangle(batch, x - r * 0.48f, y - r * 0.08f, x + r * 0.02f, y + r * 0.62f, x + r * 0.42f,
					y - r * 0.12f, tint(color, 1f));
		}
	}
}
