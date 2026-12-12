package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ardash.lato.meta.Garage;
import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;

/**
 * The garage: three shelves (boards, riders, trails) with a card per item showing what it does and what it
 * costs. A tap buys, puts on or upgrades.
 */
public class GaragePanel extends Panel {

	private static final String[] TABS = { "Boards", "Riders", "Trails", "Gear" };

	private final Garage garage;
	private final Wallet money;
	private final Color c = new Color(), c2 = new Color();
	private final Rectangle[] card = new Rectangle[6], button = new Rectangle[6], upgrade = new Rectangle[6];
	private int shelf = Garage.BOARD;
	/** tab index → shelf index mapping (Gear is tab 3 → shelf 3; Trails is tab 2 → shelf 2). */
	private static final int[] TAB_TO_SHELF = { Garage.BOARD, Garage.RIDER, Garage.TRAIL, Garage.GEAR };

	public GaragePanel(Garage garage, Wallet wallet, Host host) {
		super(host, wallet);
		this.garage = garage;
		this.money = wallet;
		for (int i = 0; i < 6; i++) {
			card[i] = new Rectangle();
			button[i] = new Rectangle();
			upgrade[i] = new Rectangle();
		}
	}

	@Override
	public String title() {
		return "Garage";
	}

	@Override
	protected String[] tabs() {
		return TABS;
	}

	@Override
	protected String hint() {
		return "Everything here is earned by playing";
	}

	/** Place the cards for the shelf being shown. */
	private void arrange() {
		final float w = getWidth(), h = getHeight();
		final int n = Garage.count(shelf);
		final int columns = n <= 4 ? n : 3, rows = n <= 4 ? 1 : (n + 2) / 3;
		final float gap = 2.5f * u;
		final float cw = Math.min(50f * u, (w - gap * (columns + 1)) / columns);
		final float ch = rows == 1 ? 52f * u : 30f * u;
		final float left = (w - columns * cw - (columns - 1) * gap) * 0.5f;
		final float top = h - 26f * u - (rows == 1 ? 7f * u : 0f);
		for (int i = 0; i < n; i++) {
			final float x = left + (i % columns) * (cw + gap), y = top - ch - (i / columns) * (ch + gap);
			card[i].set(x, y, cw, ch);
			final boolean twin = shelf == Garage.BOARD && garage.owns(shelf, i) && garage.upgradePrice(i) != null;
			final float bw = cw - 3f * u;
			button[i].set(x + 1.5f * u, y + 1.5f * u, twin ? bw * 0.5f - 0.5f * u : bw, 6.2f * u);
			upgrade[i].set(twin ? x + cw * 0.5f + 0.5f * u : 0f, y + 1.5f * u, twin ? bw * 0.5f - 0.5f * u : 0f,
					twin ? 6.2f * u : 0f);
		}
	}

	private void upgradeTapped(int i) {
		if (garage.upgrade(i)) {
			say(Garage.BOARD_NAME[i] + " upgraded to level " + garage.level(i));
			done();
		} else
			refuse(garage.upgradePrice(i));
	}

	private void cardTapped(int i) {
		if (garage.owns(shelf, i)) {
			garage.select(shelf, i);
			done();
		} else if (!garage.forSale(shelf, i)) {
			final String why = (shelf == Garage.GEAR && i == Garage.GEAR_NAME.length - 1)
					? "Win the Yeti Challenge to unlock"
					: (i == Garage.TRAIL_WHITE ? "Complete RIDER letters to get it" : "Found only inside chests");
			say(why);
			host.click(false);
		} else if (garage.buy(shelf, i)) {
			say(name(i) + " is yours");
			done();
		} else
			refuse(garage.price(shelf, i));
	}

	private void done() {
		host.click(true);
		host.lookChanged();
	}

	private void refuse(int[] price) {
		if (price != null) {
			final StringBuilder b = new StringBuilder("You need");
			if (price[0] > money.coins())
				b.append(' ').append(price[0] - money.coins()).append(" more coins");
			if (price[1] > money.gems())
				b.append(' ').append(price[1] - money.gems()).append(" more gems");
			if (price[2] > money.stars())
				b.append(' ').append(price[2] - money.stars()).append(" more stars");
			say(b.toString());
		}
		host.click(false);
	}

	private String name(int item) {
		if (shelf == Garage.BOARD)  return Garage.BOARD_NAME[item];
		if (shelf == Garage.RIDER)  return Garage.RIDER_NAME[item];
		if (shelf == Garage.GEAR)   return Garage.GEAR_NAME[item];
		return Garage.TRAIL_NAME[item];
	}

	@Override
	protected void content(Batch batch) {
		shelf = TAB_TO_SHELF[tab()];
		arrange();
		final float a = alpha;
		for (int i = 0; i < Garage.count(shelf); i++) {
			card(batch, i, a);
			final int which = i;
			area(card[i].x, card[i].y, card[i].width, card[i].height, new Runnable() {
				public void run() {
					cardTapped(which);
				}
			});
			if (upgrade[i].width > 0f)
				area(upgrade[i].x, upgrade[i].y, upgrade[i].width, upgrade[i].height, new Runnable() {
					public void run() {
						upgradeTapped(which);
					}
				});
		}
	}

	private void card(Batch batch, int i, float a) {
		// (a is the page opacity)
		final Rectangle r = card[i];
		final boolean owned = garage.owns(shelf, i), on = garage.selected(shelf) == i;
		card(batch, r.x, r.y, r.width, r.height, on ? GREEN : null);

		final float top = r.y + r.height;
		final int level = shelf == Garage.BOARD ? garage.level(i) : 0;
		text(batch, name(i), r.x + 2f * u, top - 5f * u, 3.4f * u, c.set(1f, 1f, 1f, a));
		if (level > 0)
			text(batch, "L" + level, r.x + 3.5f * u + pen.width(name(i), 3.4f * u), top - 5f * u, 2.6f * u,
					c.set(GOLD.r, GOLD.g, GOLD.b, a));

		if (shelf == Garage.BOARD)
			board(batch, i, level, r, a);
		else if (shelf == Garage.RIDER)
			rider(batch, i, r, a);
		else if (shelf == Garage.GEAR)
			gear(batch, i, r, a);
		else
			trail(batch, i, r, a);

		// the buttons
		if (on)
			pill(batch, button[i], "In use", GREEN, false, a);
		else if (owned)
			pill(batch, button[i], "Use", ICE, true, a);
		else if (!garage.forSale(shelf, i))
			pill(batch, button[i], i == Garage.TRAIL_WHITE ? "Letter reward" : "Chest reward", STAR, false, a);
		else
			price(batch, button[i], garage.price(shelf, i), a);
		if (upgrade[i].width > 0f) {
			final int[] cost = garage.upgradePrice(i);
			final boolean can = garage.canAfford(cost);
			button(batch, upgrade[i].x, upgrade[i].y, upgrade[i].width, upgrade[i].height, "Up " + cost[0],
					can ? GOLD : STAR, can, null);
		}
	}

	private void board(Batch batch, int i, int level, Rectangle r, float a) {
		final float top = r.y + r.height;
		text(batch, Garage.BOARD_ABILITY[i], r.x + 2f * u, top - 8.8f * u, 2.1f * u, c.set(1f, 1f, 1f, 0.65f * a));
		// the board itself, floating on a pool of its own light
		final Color paint = RiderLook.BOARD[i];
		final float bx = r.x + r.width * 0.23f, by = r.y + 14.5f * u + MathUtils.sin(time * 1.8f + i) * 0.5f * u;
		snowboard(batch, bx, by, Math.min(21f * u, r.width * 0.42f), paint, a);
		// what it does, six steps each
		final float left = r.x + r.width * 0.49f, barX = left + 10.5f * u;
		final float step = (r.x + r.width - 2f * u - barX) / 6f;
		float y = top - 12.2f * u;
		for (int s = 0; s < Garage.STATS; s++) {
			text(batch, Garage.STAT_NAME[s], left, y, 1.7f * u, c.set(1f, 1f, 1f, 0.75f * a));
			final int full = MathUtils.ceil(Garage.stat(i, level, s) * 6f - 0.001f);
			for (int k = 0; k < 6; k++) {
				final float sx = barX + k * step;
				pen.roundRect(batch, sx, y + 0.2f * u, step - 0.45f * u, 1.35f * u, 0.4f * u,
						k < full ? c.set(paint.r, paint.g, paint.b, a) : c.set(1f, 1f, 1f, 0.13f * a));
			}
			y -= 2.2f * u;
		}
		if (i == Garage.LEGENDARY && !garage.owns(Garage.BOARD, i) && garage.hasAllParts())
			text(batch, "3 parts found!", r.x + 2f * u, r.y + 10f * u, 2.2f * u, c.set(GOLD.r, GOLD.g, GOLD.b, a));
	}

	/** A snowboard lying slightly nose-up: shadow, rim, painted deck, stripes and two bindings. */
	private void snowboard(Batch batch, float cx, float cy, float length, Color paint, float a) {
		final float cos = MathUtils.cosDeg(20f), sin = MathUtils.sinDeg(20f), wide = length * 0.19f;
		pen.glow(batch, cx, cy, length * 1.5f, length * 0.95f, c.set(paint.r, paint.g, paint.b, 0.40f * a));
		pen.glow(batch, cx, cy - length * 0.27f, length, length * 0.14f, c.set(0f, 0f, 0.04f, 0.6f * a));
		final float half = length * 0.5f - wide * 0.5f;
		final float x0 = cx - cos * half, y0 = cy - sin * half, x1 = cx + cos * half, y1 = cy + sin * half;
		pen.line(batch, x0, y0 - 0.5f * u, x1, y1 - 0.5f * u, wide + 0.7f * u, c.set(0f, 0.01f, 0.05f, 0.6f * a));
		pen.line(batch, x0, y0, x1, y1, wide + 0.5f * u, c.set(1f, 1f, 1f, 0.9f * a));
		pen.line(batch, x0, y0, x1, y1, wide - 0.2f * u, c.set(paint.r, paint.g, paint.b, a));
		pen.line(batch, x0 - sin * wide * 0.22f, y0 + cos * wide * 0.22f, x1 - sin * wide * 0.22f,
				y1 + cos * wide * 0.22f, wide * 0.16f, c.set(1f, 1f, 1f, 0.50f * a));
		pen.line(batch, x0 + sin * wide * 0.24f, y0 - cos * wide * 0.24f, x1 + sin * wide * 0.24f,
				y1 - cos * wide * 0.24f, wide * 0.20f, c.set(0f, 0.02f, 0.10f, 0.28f * a));
		for (int k = -1; k <= 1; k += 2) { // the bindings
			final float mx = cx + cos * length * 0.17f * k, my = cy + sin * length * 0.17f * k;
			pen.line(batch, mx + sin * wide * 0.42f, my - cos * wide * 0.42f, mx - sin * wide * 0.42f,
					my + cos * wide * 0.42f, wide * 0.50f, c.set(0.07f, 0.09f, 0.18f, a));
			pen.line(batch, mx + sin * wide * 0.22f, my - cos * wide * 0.22f, mx - sin * wide * 0.22f,
					my + cos * wide * 0.22f, wide * 0.14f, c.set(1f, 1f, 1f, 0.75f * a));
		}
	}

	private void rider(Batch batch, int i, Rectangle r, float a) {
		text(batch, Garage.RIDER_ABOUT[i], r.x + 2f * u, r.y + r.height - 8.8f * u, 2.1f * u,
				c.set(1f, 1f, 1f, 0.65f * a));
		final float size = Math.min(r.width - 4f * u, r.height - 18f * u);
		final float x = r.x + (r.width - size) * 0.5f, y = r.y + 10f * u;
		final Color jacket = RiderLook.jacket(i);
		pen.glow(batch, r.x + r.width * 0.5f, y + size * 0.5f, size * 1.1f, size * 1.1f,
				c.set(1f, 1f, 1f, 0.45f * a));
		batch.setColor(1f, 1f, 1f, a);
		batch.draw(RiderLook.pose(i, garage.selected(Garage.BOARD), 0), x, y, size, size);
		pen.line(batch, r.x + 5f * u, r.y + 10f * u, r.x + r.width - 5f * u, r.y + 10f * u, 0.7f * u,
				c.set(jacket.r, jacket.g, jacket.b, a));
	}

	private void trail(Batch batch, int i, Rectangle r, float a) {
		text(batch, Garage.TRAIL_ABOUT[i], r.x + 2f * u, r.y + r.height - 8.8f * u, 2.1f * u,
				c.set(1f, 1f, 1f, 0.65f * a));
		final float x0 = r.x + 4f * u, x1 = r.x + r.width - 8f * u, mid = r.y + 16f * u;
		for (int k = 0; k < 22; k++) {
			final float t = k / 21f;
			final float y = mid + MathUtils.sin(t * 7f - time * 3f) * 2.4f * u * t;
			RiderLook.trail(i, time + t * 2f, c);
			c.a = (0.15f + 0.85f * t) * a;
			pen.dot(batch, x0 + (x1 - x0) * t, y, (0.7f + 2.3f * t) * u, c);
		}
		RiderLook.trail(i, time, c);
		c.a = 0.5f * a;
		pen.glow(batch, x1, mid, 10f * u, 10f * u, c);
	}

	private void gear(Batch batch, int i, Rectangle r, float a) {
		text(batch, Garage.GEAR_ABOUT[i], r.x + 2f * u, r.y + r.height - 8.8f * u, 2.1f * u,
				c.set(1f, 1f, 1f, 0.65f * a));
		// stat label
		final int statIdx = Garage.GEAR_STAT[i];
		if (statIdx >= 0) {
			final String bonus = "+" + (int)(Garage.GEAR_BONUS[i] * 100f) + "% " + Garage.STAT_NAME[statIdx];
			text(batch, bonus, r.x + 2f * u, r.y + 10.5f * u, 2.4f * u, c.set(GOLD.r, GOLD.g, GOLD.b, a));
		}
		// animated gear icon (simple circles + cross)
		final float cx = r.x + r.width * 0.5f, cy = r.y + 20f * u + MathUtils.sin(time * 1.5f + i) * 0.4f * u;
		final float sz = Math.min(10f * u, r.width * 0.3f);
		pen.glow(batch, cx, cy, sz * 2.2f, sz * 2.2f, c.set(0.5f + i * 0.08f, 0.7f, 1f, 0.3f * a));
		pen.dot(batch, cx, cy, sz, c.set(0.4f + i * 0.07f, 0.6f, 0.9f, 0.9f * a));
		pen.dot(batch, cx, cy, sz * 0.5f, c.set(0.9f, 0.95f, 1f, a));
	}

	private void pill(Batch batch, Rectangle r, String label, Color color, boolean filled, float a) {
		button(batch, r.x, r.y, r.width, r.height, label, color, filled, null);
	}

	/** The buy button: each currency asked, with its picture. */
	private void price(Batch batch, Rectangle r, int[] cost, float a) {
		final boolean can = garage.canAfford(cost);
		pen.roundRect(batch, r.x, r.y, r.width, r.height, r.height * 0.5f,
				c.set(1f, 1f, 1f, (can ? 0.28f : 0.10f) * a));
		final float h = 2.7f * u, icon = 3.8f * u, space = 2f * u;
		float total = 0f;
		for (int k = 0; k < 3; k++)
			if (cost[k] > 0)
				total += icon + 0.5f * u + pen.width(String.valueOf(cost[k]), h) + space;
		if (total == 0f) {
			centred(batch, "Claim", r.x + r.width * 0.5f, r.y + 2f * u, h, c.set(GOLD.r, GOLD.g, GOLD.b, a));
			return;
		}
		float x = r.x + (r.width - total + space) * 0.5f;
		for (int k = 0; k < 3; k++) {
			if (cost[k] <= 0)
				continue;
			final float cy = r.y + (r.height - icon) * 0.5f;
			batch.setColor(1f, 1f, 1f, a);
			if (k == 0)
				batch.draw(CoinArt.region(0), x, cy, icon, icon);
			else if (k == 1)
				batch.draw(TreasureArt.region(Treasures.GEM), x, cy, icon, icon);
			else
				star(batch, x + icon * 0.5f, cy + icon * 0.5f, icon * 0.45f, c.set(STAR.r, STAR.g, STAR.b, a));
			final String amount = String.valueOf(cost[k]);
			text(batch, amount, x + icon + 0.5f * u, r.y + 2f * u, h, c.set(1f, 1f, 1f, (can ? 1f : 0.6f) * a));
			x += icon + 0.5f * u + pen.width(amount, h) + space;
		}
	}
}
