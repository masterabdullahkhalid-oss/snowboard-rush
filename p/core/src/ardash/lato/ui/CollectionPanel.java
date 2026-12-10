package ardash.lato.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;
import ardash.lato.utils.Achievements;
import ardash.lato.utils.ScreenshotUtil;

/** What the rider has gathered: letter sets, badges and postcards. */
public class CollectionPanel extends Panel {

	private static final String[] TABS = { "Letters", "Badges", "Postcards" };
	private static final int ON_PAGE = 6;

	private final Treasures treasures;

	/** The newest postcards, loaded when the page opens and freed when it closes. */
	private final Array<Texture> cards = new Array<Texture>();
	private final Array<String> names = new Array<String>();

	public CollectionPanel(Treasures treasures, Wallet wallet, Host host) {
		super(host, wallet);
		this.treasures = treasures;
	}

	@Override
	public String title() {
		return "Collection";
	}

	@Override
	protected String[] tabs() {
		return TABS;
	}

	@Override
	protected String hint() {
		return tab() == 0 ? "Letters appear about every 600 m" : tab() == 1 ? "Each badge is worth a star"
				: "A postcard is taken at every new 500 m mark";
	}

	@Override
	public void open() {
		forget();
		for (int metres = 500; metres <= 15000 && cards.size < ON_PAGE; metres += 500) {
			final FileHandle file = ScreenshotUtil.thumbnail(metres);
			if (!file.exists())
				continue;
			try {
				final Texture t = new Texture(file);
				t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
				cards.add(t);
				names.add(metres + " m");
			} catch (RuntimeException damaged) {
				Gdx.app.error("Lato", "postcard unreadable: " + file, damaged);
			}
		}
		super.open();
	}

	@Override
	public void close() {
		super.close();
		forget();
	}

	/** Free the pictures. */
	public void forget() {
		for (Texture t : cards)
			t.dispose();
		cards.clear();
		names.clear();
	}

	@Override
	protected void content(Batch batch) {
		if (tab() == 0)
			letters(batch);
		else if (tab() == 1)
			badges(batch);
		else
			postcards(batch);
	}

	private static final int[][] SET_PAY = { { 300, 2, 0 }, { 600, 5, 0 }, { 1500, 15, 3 } };

	private void letters(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float cw = Math.min(128f * u, w - 8f * u), ch = 18.5f * u, left = (w - cw) * 0.5f;
		float y = h - 26f * u - ch;
		for (int set = 0; set < Treasures.SETS.length; set++) {
			final String word = Treasures.SETS[set];
			final int owned = treasures.letters(set), have = Integer.bitCount(owned);
			final boolean now = set == treasures.currentSet();
			card(batch, left, y, cw, ch, now ? ICE : null);
			final float room = cw - 49f * u, tile = Math.min(10f * u, room / word.length() - 0.8f * u);
			for (int i = 0; i < word.length(); i++) {
				final float tx = left + 4f * u + i * (tile + 0.8f * u), ty = y + 6.2f * u;
				final boolean got = (owned & 1 << i) != 0;
				final String letter = word.substring(i, i + 1);
				if (got) {
					pen.glow(batch, tx + tile * 0.5f, ty + tile * 0.5f, tile * 1.9f, tile * 1.9f, tint(GOLD, 0.4f));
					gradient(batch, tx, ty, tile, tile, 1.8f * u, LIGHT_GOLD, DEEP_GOLD, 1f);
				} else { // an empty slot of ice waiting for its letter
					pen.roundRect(batch, tx, ty, tile, tile, 1.8f * u, tint(ICE, 0.35f));
					pen.roundRect(batch, tx + 0.35f * u, ty + 0.35f * u, tile - 0.7f * u, tile - 0.7f * u, 1.5f * u,
							tint(CARD_FOOT, 1f));
				}
				centred(batch, letter, tx + tile * 0.5f, ty + tile * 0.24f, tile * 0.52f,
						got ? tint(NIGHT, 1f) : tint(ICE, 0.55f));
			}
			bar(batch, left + 4f * u, y + 2.4f * u, room - 2f * u, 1.6f * u, have / (float) word.length(),
					have == word.length() ? GREEN : ICE);
			// what the finished word pays
			final float rx = left + cw - 41f * u;
			glass(batch, rx, y + 3f * u, 37f * u, ch - 6f * u);
			text(batch, have + " of " + word.length(), rx + 3f * u, y + ch - 7.4f * u, 2.5f * u, tint(WHITE, 1f));
			float px = rx + 3f * u;
			px = pay(batch, CoinArt.region(0), SET_PAY[set][0], px, y + 4.4f * u);
			px = pay(batch, TreasureArt.region(Treasures.GEM), SET_PAY[set][1], px, y + 4.4f * u);
			if (SET_PAY[set][2] > 0) {
				star(batch, px + 1.8f * u, y + 6.2f * u, 1.9f * u, tint(GOLD, 1f));
				text(batch, String.valueOf(SET_PAY[set][2]), px + 4.2f * u, y + 5.1f * u, 2.3f * u, tint(GOLD, 1f));
			}
			if (set == 1)
				text(batch, "+ trail", px, y + 5.1f * u, 2.1f * u, tint(WHITE, 0.9f));
			y -= ch + 2.8f * u;
		}
	}

	private float pay(Batch batch, TextureRegion icon, int amount, float x, float y) {
		picture(batch, icon, x, y, 3.8f * u, 1f);
		final String value = String.valueOf(amount);
		text(batch, value, x + 4.3f * u, y + 0.7f * u, 2.3f * u, tint(WHITE, 1f));
		return x + 6.3f * u + pen.width(value, 2.3f * u);
	}

	private void badges(Batch batch) {
		final float w = getWidth(), h = getHeight(), gap = 2f * u;
		final int cols = 5; // a fuller trophy wall: 14 badges + the tally tile = 3 rows of 5
		final float cw = Math.min(29f * u, (w - gap * (cols + 1)) / cols), ch = 21.5f * u;
		final float left = (w - cols * cw - (cols - 1) * gap) * 0.5f, top = h - 22.5f * u;
		int earned = 0;
		for (int i = 0; i <= Achievements.BADGES.length; i++) {
			final float x = left + (i % cols) * (cw + gap), y = top - ch - (i / cols) * (ch + gap), mid = x + cw * 0.5f;
			final float my = y + ch - 7f * u;
			if (i == Achievements.BADGES.length) { // the tally closes the shelf
				card(batch, x, y, cw, ch, VIOLET_RIM);
				centred(batch, earned + "/" + Achievements.BADGES.length, mid, my - 1.6f * u, 4.6f * u, tint(GOLD, 1f));
				centred(batch, "Earned", mid, y + 4.8f * u, 2.0f * u, tint(WHITE, 1f));
				bar(batch, x + 3f * u, y + 2.3f * u, cw - 6f * u, 1.4f * u,
						earned / (float) Achievements.BADGES.length, GOLD);
				break;
			}
			final String[] b = Achievements.BADGES[i];
			final boolean got = Achievements.isUnlocked(b[0]);
			if (got)
				earned++;
			card(batch, x, y, cw, ch, got ? GOLD : null);
			final Color metal = got ? GOLD : STEEL;
			// ribbon tails, then the medal
			pen.triangle(batch, mid - 3.5f * u, my - 1.4f * u, mid - 4.3f * u, my - 6.4f * u, mid - 0.4f * u, my - 4.2f * u,
					tint(got ? DEEP_GOLD : CARD_TOP, 1f));
			pen.triangle(batch, mid + 3.5f * u, my - 1.4f * u, mid + 4.3f * u, my - 6.4f * u, mid + 0.4f * u, my - 4.2f * u,
					tint(got ? DEEP_GOLD : CARD_TOP, 1f));
			if (got)
				rays(batch, mid, my, 8f * u, GOLD, 0.08f);
			medal(batch, mid, my, 9.8f * u, metal);
			emblem(batch, b[0], mid, my, 2.7f * u, got);
			centred(batch, b[1], mid, y + 4.5f * u, 1.95f * u, tint(WHITE, got ? 1f : 0.8f));
			centred(batch, got ? "Earned" : b[2], mid, y + 1.9f * u, 1.5f * u, tint(got ? GREEN : ICE, got ? 1f : 0.75f));
		}
	}

	/** What the badge is about, drawn on its medal. */
	private void emblem(Batch batch, String id, float cx, float cy, float r, boolean got) {
		final Color ink = got ? GOLD : STEEL;
		if (id.startsWith("dist")) {
			final String far = id.equals("dist500") ? "500" : id.equals("dist2000") ? "2K" : "5K";
			centred(batch, far, cx, cy - r * 0.55f, r * 1.1f, tint(ink, 1f));
		} else if (id.startsWith("coins")) {
			final float size = r * 2.2f;
			picture(batch, CoinArt.region(0), cx - size * 0.5f, cy - size * 0.5f, size, got ? 1f : 0.55f);
		} else if (id.startsWith("runs") || id.startsWith("tricks") || id.startsWith("perfect")
				|| id.startsWith("chests")) {
			final String n = id.replaceAll("\\D+", ""); // the milestone number
			centred(batch, n, cx, cy - r * 0.55f, r * 1.05f, tint(ink, 1f));
		} else if (id.startsWith("totalDist")) {
			centred(batch, id.endsWith("50k") ? "50K" : "10K", cx, cy - r * 0.5f, r * 0.82f, tint(ink, 1f));
		} else if (id.equals("firstSpin")) {
			float x = cx + MathUtils.cosDeg(40f) * r, y = cy + MathUtils.sinDeg(40f) * r;
			for (int a = 70; a <= 340; a += 30) {
				final float nx = cx + MathUtils.cosDeg(a) * r, ny = cy + MathUtils.sinDeg(a) * r;
				pen.line(batch, x, y, nx, ny, r * 0.30f, tint(ink, 1f));
				x = nx;
				y = ny;
			}
			pen.triangle(batch, x - r * 0.5f, y - r * 0.08f, x + r * 0.02f, y + r * 0.65f, x + r * 0.45f,
					y - r * 0.12f, tint(ink, 1f));
		} else { // up, up
			for (int k = 0; k < 2; k++) {
				final float y = cy - r * 0.55f + k * r * 0.75f;
				pen.line(batch, cx - r * 0.8f, y, cx, y + r * 0.65f, r * 0.30f, tint(ink, 1f));
				pen.line(batch, cx, y + r * 0.65f, cx + r * 0.8f, y, r * 0.30f, tint(ink, 1f));
			}
		}
	}

	private void postcards(Batch batch) {
		final float w = getWidth(), h = getHeight(), gap = 3f * u;
		final float cw = Math.min(44f * u, (w - gap * 4f) / 3f), ph = cw * 0.545f, ch = ph + 6f * u;
		final float left = (w - 3f * cw - 2f * gap) * 0.5f, top = h - 26f * u;
		int next = 500;
		for (int i = 0; i < ON_PAGE; i++) {
			final float x = left + (i % 3) * (cw + gap), y = top - ch - (i / 3) * (ch + gap), mid = x + cw * 0.5f;
			card(batch, x, y, cw, ch, i == 0 && cards.size == 0 ? GOLD : null);
			if (i < cards.size) {
				batch.setColor(1f, 1f, 1f, alpha);
				batch.draw(cards.get(i), x + u, y + 5f * u, cw - 2f * u, ph);
				centred(batch, names.get(i), mid, y + 1.5f * u, 2.6f * u, tint(WHITE, 1f));
				continue;
			}
			while (names.contains(next + " m", false))
				next += 500;
			// an empty frame showing what is still to be won
			final float fy = y + 5f * u, fh = ph;
			gradient(batch, x + u, fy, cw - 2f * u, fh, 2f * u, FRAME_TOP, CARD_FOOT, 1f);
			pen.triangle(batch, x + cw * 0.12f, fy, x + cw * 0.38f, fy + fh * 0.55f, x + cw * 0.64f, fy,
					tint(ICE, 0.16f));
			pen.triangle(batch, x + cw * 0.40f, fy, x + cw * 0.66f, fy + fh * 0.40f, x + cw * 0.90f, fy,
					tint(ICE, 0.11f));
			pen.dot(batch, x + cw * 0.78f, fy + fh * 0.74f, 3.4f * u, tint(WHITE, 0.30f));
			final float ly = fy + fh * 0.52f; // the padlock
			pen.line(batch, mid - 1.3f * u, ly, mid - 1.3f * u, ly + 2.2f * u, 0.7f * u, tint(WHITE, 0.75f));
			pen.line(batch, mid + 1.3f * u, ly, mid + 1.3f * u, ly + 2.2f * u, 0.7f * u, tint(WHITE, 0.75f));
			pen.line(batch, mid - 1.3f * u, ly + 2.2f * u, mid + 1.3f * u, ly + 2.2f * u, 0.7f * u,
					tint(WHITE, 0.75f));
			pen.roundRect(batch, mid - 2.4f * u, ly - 3f * u, 4.8f * u, 3.8f * u, u, tint(WHITE, 0.85f));
			centred(batch, "Reach " + next + " m", mid, y + 1.5f * u, 2.4f * u, tint(ICE, 0.9f));
			next += 500;
		}
		if (cards.size == 0) {
			final float bw = 34f * u;
			button(batch, (w - bw) * 0.5f, 11.5f * u, bw, 8f * u, "Ride now", GOLD, true, new Runnable() {
				public void run() {
					host.click(true);
					host.ride();
				}
			});
		}
	}

	private static final Color LIGHT_GOLD = new Color(1f, 0.92f, 0.55f, 1f), DEEP_GOLD = new Color(0.93f, 0.62f, 0.10f, 1f),
			STEEL = new Color(0.55f, 0.66f, 0.86f, 1f), FRAME_TOP = new Color(0.16f, 0.30f, 0.50f, 1f);
}
