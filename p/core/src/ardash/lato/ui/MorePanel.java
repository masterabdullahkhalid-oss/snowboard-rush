package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;

/** The rest of the menu as big tiles with their own pictures. Only things that work are listed. */
public class MorePanel extends Panel {

	public static final int COLLECTION = 0, SHOP = 1, GIFT = 2, HELP = 3, SETTINGS = 4, MISSIONS = 5, MODES = 6;
	// U12: dedicated icons for new entries
	public static final int WORD_HUNT = 7, WEEKLY = 8, PRIZE_MACHINE = 9, PETS = 10, VEHICLES = 11, GADGETS = 12;

	/** The player's own rider, shown beside the tiles. */
	public interface Hero {
		TextureRegion pose();

		String name();

		String board();

		int best();

		void change();

		/** Open the full stats/records screen (the "Best" pill on the card is the way in). */
		void records();
	}

	/** One tile. */
	public static class Entry {
		final String name, about;
		final int icon;
		final Color color;
		final Runnable open;

		public Entry(String name, String about, int icon, Color color, Runnable open) {
			this.name = name;
			this.about = about;
			this.icon = icon;
			this.color = color;
			this.open = open;
		}

		/** Whether something waits there (a dot is drawn on the tile). */
		protected boolean waiting() {
			return false;
		}
	}

	private final Entry[] entries;
	private final Hero hero;

	public MorePanel(Wallet wallet, Host host, Hero hero, Entry... entries) {
		super(host, wallet);
		this.hero = hero;
		this.entries = entries;
	}

	@Override
	public String title() {
		return "Menu";
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight(), gap = 3f * u;
		final int columns = 3;
		final float cw = Math.min(37f * u, (w - gap * (columns + 1)) / columns), ch = 33f * u;
		final float top = h - 18f * u, tiles = columns * cw + (columns - 1) * gap;
		final float heroW = 46f * u;
		final boolean roomy = w >= tiles + heroW + 3f * gap;
		final float start = (w - tiles - (roomy ? heroW + gap : 0f)) * 0.5f;
		if (roomy)
			portrait(batch, start, top - 2f * ch - gap, heroW, 2f * ch + gap);
		final float first = start + (roomy ? heroW + gap : 0f);
		for (int i = 0; i < entries.length; i++) {
			final Entry e = entries[i];
			final float x = first + (i % columns) * (cw + gap);
			final float y = top - ch - (i / columns) * (ch + gap), mid = x + cw * 0.5f;
			card(batch, x, y, cw, ch, e.waiting() ? GOLD : null);
			final float my = y + ch - 11f * u;
			medal(batch, mid, my, 16f * u, e.color);
			icon(batch, e.icon, mid, my, 5f * u, e.color);
			centred(batch, e.name, mid, y + 8.2f * u, 3.8f * u, tint(WHITE, 1f));
			centred(batch, e.about, mid, y + 3.4f * u, 1.9f * u, tint(e.color, 1f));
			if (e.waiting()) {
				final float beat = 1f + 0.12f * MathUtils.sin(time * 6f);
				pen.dot(batch, x + cw - 4f * u, y + ch - 4f * u, 5f * u * beat, tint(GOLD, 1f));
				centred(batch, "1", x + cw - 4f * u, y + ch - 5.1f * u, 2.2f * u, tint(NIGHT, 1f));
			}
			area(x, y, cw, ch, new Runnable() {
				public void run() {
					host.click(true);
					e.open.run();
				}
			});
		}
	}

	/** The rider as they are dressed now, the best ride so far, and the way to the garage. */
	private void portrait(Batch batch, float x, float y, float w, float h) {
		card(batch, x, y, w, h, ICE);
		final float mid = x + w * 0.5f, size = w * 0.70f, ry = y + h - size - 3f * u;
		rays(batch, mid, ry + size * 0.5f, w * 0.40f, ICE, 0.05f);
		pen.glow(batch, mid, ry + size * 0.16f, w * 0.9f, 8f * u, tint(SHADE, 0.55f));
		batch.setColor(1f, 1f, 1f, alpha);
		batch.draw(hero.pose(), mid - size * 0.5f, ry + MathUtils.sin(time * 2f) * 0.6f * u, size, size);
		centred(batch, hero.name(), mid, y + 25f * u, 4.4f * u, tint(WHITE, 1f));
		centred(batch, hero.board() + " board", mid, y + 21f * u, 2f * u, tint(ICE, 1f));
		glass(batch, x + 4f * u, y + 13f * u, w - 8f * u, 5.6f * u);
		centred(batch, "Best " + hero.best() + " m", mid, y + 14.6f * u, 2.5f * u, tint(GOLD, 1f));
		// a small chart glyph marks the pill as the way into the full stats screen
		final float bx = x + w - 9f * u, bb = y + 14.0f * u;
		pen.roundRect(batch, bx, bb, 0.7f * u, 1.8f * u, 0.3f * u, tint(GOLD, 0.85f));
		pen.roundRect(batch, bx + 1.1f * u, bb, 0.7f * u, 3.0f * u, 0.3f * u, tint(GOLD, 0.85f));
		pen.roundRect(batch, bx + 2.2f * u, bb, 0.7f * u, 2.3f * u, 0.3f * u, tint(GOLD, 0.85f));
		area(x + 4f * u, y + 13f * u, w - 8f * u, 5.6f * u, new Runnable() {
			public void run() {
				host.click(true);
				hero.records();
			}
		});
		button(batch, x + 6f * u, y + 3.5f * u, w - 12f * u, 7.2f * u, "Change look", ICE, true, new Runnable() {
			public void run() {
				host.click(true);
				hero.change();
			}
		});
	}

	private void icon(Batch batch, int kind, float cx, float cy, float r, Color color) {
		if (kind == MODES) { // a flag-topped peak
			pen.triangle(batch, cx - r * 1.1f, cy - r * 0.8f, cx - r * 0.2f, cy + r * 0.6f, cx + r * 0.7f,
					cy - r * 0.8f, tint(WHITE, 1f));
			pen.triangle(batch, cx - r * 0.1f, cy - r * 0.8f, cx + r * 0.55f, cy + r * 0.15f, cx + r * 1.15f,
					cy - r * 0.8f, tint(color, 1f));
			pen.line(batch, cx - r * 0.2f, cy + r * 0.5f, cx - r * 0.2f, cy + r * 1.15f, r * 0.18f, tint(WHITE, 1f));
			pen.triangle(batch, cx - r * 0.12f, cy + r * 1.2f, cx - r * 0.12f, cy + r * 0.7f, cx + r * 0.55f,
					cy + r * 0.95f, tint(color, 1f));
		} else if (kind == MISSIONS) {
			pen.line(batch, cx - r * 0.55f, cy - r, cx - r * 0.55f, cy + r, r * 0.24f, tint(WHITE, 1f));
			pen.triangle(batch, cx - r * 0.45f, cy + r * 1.05f, cx - r * 0.45f, cy - r * 0.05f, cx + r * 0.95f,
					cy + r * 0.5f, tint(color, 1f));
		} else if (kind == COLLECTION) {
			picture(batch, TreasureArt.region(Treasures.GEM), cx - r * 0.2f, cy - r * 0.9f, r * 1.4f, 0.8f);
			picture(batch, TreasureArt.letter('L'), cx - r, cy - r * 0.6f, r * 1.6f, 1f);
		} else if (kind == SHOP) {
			picture(batch, TreasureArt.region(Treasures.CHEST), cx - r * 1.15f, cy - r * 1.1f, r * 2.3f, 1f);
		} else if (kind == GIFT) {
			pen.panel(batch, cx - r * 0.85f, cy - r * 0.95f, r * 1.7f, r * 1.25f, r * 0.2f, tint(color, 1f),
					tint(color, 0.7f));
			pen.roundRect(batch, cx - r, cy + r * 0.2f, r * 2f, r * 0.5f, r * 0.15f, tint(WHITE, 1f));
			pen.line(batch, cx, cy - r * 0.9f, cx, cy + r * 0.65f, r * 0.32f, tint(GOLD, 1f));
			pen.line(batch, cx, cy + r * 0.75f, cx - r * 0.5f, cy + r * 1.1f, r * 0.26f, tint(GOLD, 1f));
			pen.line(batch, cx, cy + r * 0.75f, cx + r * 0.5f, cy + r * 1.1f, r * 0.26f, tint(GOLD, 1f));
		} else if (kind == HELP) {
			centred(batch, "?", cx, cy - r * 0.95f, r * 1.9f, tint(WHITE, 1f));
		} else if (kind == WORD_HUNT) { // U12: magnifying glass over letters
			pen.dot(batch, cx - r * 0.1f, cy + r * 0.1f, r * 1.0f, tint(WHITE, 0.25f));
			pen.dot(batch, cx - r * 0.1f, cy + r * 0.1f, r * 0.72f, tint(NIGHT, 1f));
			pen.line(batch, cx - r * 0.1f, cy + r * 0.1f, cx - r * 0.1f, cy - r * 0.6f, r * 0.26f, tint(color, 1f));
			centred(batch, "A", cx - r * 0.1f, cy - r * 0.3f, r * 1.0f, tint(WHITE, 1f));
			pen.line(batch, cx + r * 0.6f, cy - r * 0.6f, cx + r * 1.1f, cy - r * 1.1f, r * 0.28f, tint(WHITE, 1f));
		} else if (kind == WEEKLY) { // U12: calendar with a star
			pen.roundRect(batch, cx - r, cy - r * 0.9f, r * 2f, r * 1.8f, r * 0.2f, tint(color, 0.9f));
			pen.line(batch, cx - r * 0.9f, cy + r * 0.3f, cx + r * 0.9f, cy + r * 0.3f, r * 0.12f, tint(WHITE, 0.5f));
			pen.line(batch, cx - r * 0.5f, cy + r * 0.9f, cx - r * 0.5f, cy + r * 0.6f, r * 0.18f, tint(WHITE, 1f));
			pen.line(batch, cx + r * 0.5f, cy + r * 0.9f, cx + r * 0.5f, cy + r * 0.6f, r * 0.18f, tint(WHITE, 1f));
			pen.dot(batch, cx, cy - r * 0.2f, r * 0.5f, tint(GOLD, 1f));
		} else if (kind == PRIZE_MACHINE) { // U12: spinning dial
			pen.dot(batch, cx, cy, r * 1.1f, tint(color, 0.8f));
			pen.dot(batch, cx, cy, r * 0.72f, tint(NIGHT, 1f));
			pen.dot(batch, cx, cy + r * 0.9f, r * 0.28f, tint(GOLD, 1f));
			pen.line(batch, cx, cy, cx + r * 0.6f, cy + r * 0.3f, r * 0.18f, tint(WHITE, 1f));
			pen.line(batch, cx, cy, cx - r * 0.1f, cy + r * 0.65f, r * 0.14f, tint(WHITE, 0.6f));
		} else if (kind == PETS) { // U12: simple paw print
			pen.dot(batch, cx, cy - r * 0.2f, r * 0.7f, tint(color, 1f));
			pen.dot(batch, cx - r * 0.65f, cy + r * 0.6f, r * 0.32f, tint(color, 1f));
			pen.dot(batch, cx + r * 0.65f, cy + r * 0.6f, r * 0.32f, tint(color, 1f));
			pen.dot(batch, cx - r * 1.0f, cy - r * 0.1f, r * 0.26f, tint(color, 1f));
			pen.dot(batch, cx + r * 1.0f, cy - r * 0.1f, r * 0.26f, tint(color, 1f));
		} else if (kind == VEHICLES) { // U12: sled silhouette (two runners + seat)
			pen.line(batch, cx - r * 1.0f, cy - r * 0.4f, cx + r * 1.0f, cy - r * 0.4f, r * 0.18f, tint(WHITE, 1f));
			pen.line(batch, cx - r * 0.7f, cy + r * 0.3f, cx + r * 0.7f, cy + r * 0.3f, r * 0.26f, tint(color, 1f));
			pen.line(batch, cx - r * 0.9f, cy - r * 0.4f, cx - r * 0.7f, cy + r * 0.3f, r * 0.18f, tint(WHITE, 0.7f));
			pen.line(batch, cx + r * 0.9f, cy - r * 0.4f, cx + r * 0.7f, cy + r * 0.3f, r * 0.18f, tint(WHITE, 0.7f));
		} else if (kind == GADGETS) { // U12: gear / cog
			pen.dot(batch, cx, cy, r * 0.9f, tint(color, 0.8f));
			pen.dot(batch, cx, cy, r * 0.46f, tint(NIGHT, 1f));
			for (int k = 0; k < 6; k++) {
				final float a = k * 60f;
				pen.dot(batch, cx + MathUtils.cosDeg(a) * r * 0.9f, cy + MathUtils.sinDeg(a) * r * 0.9f,
						r * 0.28f, tint(color, 1f));
			}
		} else {
			for (int k = 0; k < 8; k++) {
				final float a = k * 45f + time * 12f;
				pen.line(batch, cx, cy, cx + MathUtils.cosDeg(a) * r, cy + MathUtils.sinDeg(a) * r, r * 0.38f,
						tint(WHITE, 1f));
			}
			pen.dot(batch, cx, cy, r * 1.5f, tint(WHITE, 1f));
			pen.dot(batch, cx, cy, r * 0.65f, tint(NIGHT, 1f));
		}
	}
}
