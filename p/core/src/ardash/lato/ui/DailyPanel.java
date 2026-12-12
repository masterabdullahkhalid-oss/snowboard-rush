package ardash.lato.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.DailyGift;
import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;

/** Seven days of gifts; today's one can be taken. */
public class DailyPanel extends Panel {

	private final DailyGift gift;

	public DailyPanel(DailyGift gift, Wallet wallet, Host host) {
		super(host, wallet);
		this.gift = gift;
	}

	public static long today() {
		return System.currentTimeMillis() / 86_400_000L;
	}

	@Override
	public String title() {
		return "Daily gift";
	}

	@Override
	protected String hint() {
		return "Come back every day. A missed day starts over.";
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight(), gap = 2f * u;
		final float cw = Math.min(19.5f * u, (w - gap * 8f) / 7f), ch = 38f * u;
		final float left = (w - 7f * cw - 6f * gap) * 0.5f, base = h - 26f * u - ch;
		final boolean ready = gift.ready(today());
		final int day = gift.day(today());
		for (int i = 1; i <= DailyGift.DAYS; i++) {
			final boolean taken = i < day || i == day && !ready, now = i == day && ready;
			final float x = left + (i - 1) * (cw + gap), mid = x + cw * 0.5f, y = now ? base + 3f * u : base;
			if (now)
				rays(batch, mid, y + ch * 0.5f, 26f * u, GOLD, 0.06f);
			card(batch, x, y, cw, ch, now ? GOLD : i == DailyGift.DAYS ? VIOLET_RIM : null);
			centred(batch, "Day " + i, mid, y + ch - 7f * u, 2.7f * u, tint(now ? GOLD : WHITE, 1f));
			final float size = cw * (i == DailyGift.DAYS ? 0.84f : 0.68f)
					* (now ? 1.08f + 0.06f * MathUtils.sin(time * 5f) : 1f);
			picture(batch, i == DailyGift.DAYS ? TreasureArt.region(Treasures.CHEST) : CoinArt.region(0),
					mid - size * 0.5f, y + 19f * u - size * 0.5f, size, taken ? 0.35f : 1f);
			if (taken) {
				pen.dot(batch, mid, y + 19f * u, 8f * u, tint(GREEN, 1f));
				pen.line(batch, mid - 2f * u, y + 19f * u, mid - 0.5f * u, y + 17.4f * u, u, tint(NIGHT, 1f));
				pen.line(batch, mid - 0.5f * u, y + 17.4f * u, mid + 2.2f * u, y + 20.6f * u, u, tint(NIGHT, 1f));
			}
			final String what = taken ? "Taken" : i == DailyGift.DAYS ? "Chest" : "+" + DailyGift.coins(i);
			glass(batch, x + 2f * u, y + 3.2f * u, cw - 4f * u, 6f * u);
			centred(batch, what, mid, y + 4.9f * u, 2.6f * u, tint(taken ? GREEN : now ? GOLD : WHITE, 1f));
		}

		// the road through the week
		final float ry = base - 6f * u, first = left + cw * 0.5f, step = cw + gap;
		final int reached = ready ? day - 1 : day;
		pen.line(batch, first, ry, first + 6f * step, ry, 1.2f * u, tint(SHADE, 0.6f));
		if (reached > 1)
			pen.line(batch, first, ry, first + (reached - 1) * step, ry, 1.2f * u, tint(GREEN, 1f));
		for (int i = 0; i < DailyGift.DAYS; i++)
			pen.dot(batch, first + i * step, ry, 3f * u,
					i < reached ? tint(GREEN, 1f) : i == day - 1 ? tint(GOLD, 1f) : tint(CARD_TOP, 1f));

		final float bw = 48f * u;
		button(batch, (w - bw) * 0.5f, ry - 15f * u, bw, 10f * u, ready ? "Take today's gift" : "Come back tomorrow",
				ready ? GOLD : STAR, ready, new Runnable() {
					public void run() {
						final Treasures.Reward r = gift.claim(today(), MathUtils.random(), MathUtils.random());
						if (r != null) ardash.lato.utils.Analytics.dailyClaimed((int) today()); // P10
						host.click(r != null);
						say(r == null ? "Already taken today" : "You got " + r.describe());
					}
				});
	}
}
