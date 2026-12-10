package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.IntMap;

import ardash.lato.meta.Treasures;

/**
 * Pictures of the treasures: a cut gem, a gold key, a wooden chest and letter tiles in the game's own
 * lettering. Drawn once; used on the slope and on the screen.
 */
public final class TreasureArt {

	public static final float WORLD_SIZE = 1.3f;
	private static final int SIZE = 192;
	private static final Color GEM = new Color(0.31f, 0.94f, 0.75f, 1f), GOLD = new Color(1f, 0.82f, 0.28f, 1f),
			WOOD = new Color(1f, 0.64f, 0.30f, 1f), TILE = new Color(1f, 0.55f, 0.45f, 1f);
	private static final Color INK = new Color(0.07f, 0.09f, 0.18f, 1f);

	/** Textures by kind; letter tiles by 1000 + character. */
	private static final IntMap<TextureRegion> cache = new IntMap<TextureRegion>();
	private static Model model;

	public static Color tint(int type) {
		return type == Treasures.GEM ? GEM : type == Treasures.KEY ? GOLD : type == Treasures.CHEST ? WOOD : TILE;
	}

	/** The gem, key or chest; for a letter use {@link #letter}. */
	public static TextureRegion region(int type) {
		TextureRegion r = cache.get(type);
		if (r == null) {
			r = paint(type, ' ');
			cache.put(type, r);
		}
		return r;
	}

	public static TextureRegion letter(char ch) {
		TextureRegion r = cache.get(1000 + ch);
		if (r == null) {
			r = paint(Treasures.LETTER, ch);
			cache.put(1000 + ch, r);
		}
		return r;
	}

	/** A flat picture centred on its origin; give it the texture of its kind. */
	public static Model model() {
		if (model == null) {
			final Material material = new Material(TextureAttribute.createDiffuse(region(Treasures.GEM).getTexture()),
					ColorAttribute.createDiffuse(Color.WHITE),
					new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
					IntAttribute.createCullFace(GL20.GL_NONE));
			final float r = WORLD_SIZE * 0.5f;
			model = new ModelBuilder().createRect(-r, -r, 0f, r, -r, 0f, r, r, 0f, -r, r, 0f, 0f, 0f, 1f, material,
					Usage.Position | Usage.Normal | Usage.TextureCoordinates);
		}
		return model;
	}

	public static void disposeShared() {
		if (model != null)
			model.dispose();
		model = null;
		for (TextureRegion r : cache.values())
			r.getTexture().dispose();
		cache.clear();
	}

	/** One pixel being painted: layers go on top of each other, each with its soft edge. */
	private static final class Dab {
		final Color color = new Color();
		float alpha;
		float x, y;

		/** Cover with {@code c} where {@code inside} (picture units) is positive. */
		void put(Color c, float inside) {
			put(c.r, c.g, c.b, inside);
		}

		void put(float r, float g, float b, float inside) {
			final float a = MathUtils.clamp(inside * SIZE / 2f + 0.5f, 0f, 1f);
			if (a <= 0f)
				return;
			final float out = a + alpha * (1f - a);
			color.r = (r * a + color.r * alpha * (1f - a)) / out;
			color.g = (g * a + color.g * alpha * (1f - a)) / out;
			color.b = (b * a + color.b * alpha * (1f - a)) / out;
			alpha = out;
		}
	}

	private static TextureRegion paint(int type, char ch) {
		final Pixmap p = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		final Dab d = new Dab();
		final Color tint = tint(type);
		for (int j = 0; j < SIZE; j++) {
			for (int i = 0; i < SIZE; i++) {
				d.x = (i + 0.5f) * 2f / SIZE - 1f;
				d.y = 1f - (j + 0.5f) * 2f / SIZE; // y up
				final float far = (float) Math.sqrt(d.x * d.x + d.y * d.y);
				d.color.set(tint);
				d.alpha = MathUtils.clamp((1f - far) / 0.35f, 0f, 1f) * 0.5f; // soft halo
				if (type == Treasures.GEM)
					gem(d);
				else if (type == Treasures.KEY)
					key(d);
				else if (type == Treasures.CHEST)
					chest(d);
				else
					tile(d, Lettering.of(ch));
				p.drawPixel(i, j, Color.rgba8888(d.color.r, d.color.g, d.color.b, d.alpha));
			}
		}
		final Texture t = new Texture(p, true);
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		p.dispose();
		return new TextureRegion(t);
	}

	private static final float[] STONE = { -0.62f, 0.20f, -0.34f, 0.56f, 0.34f, 0.56f, 0.62f, 0.20f, 0f, -0.66f };

	private static void gem(Dab d) {
		final float in = polygon(STONE, d.x, d.y);
		d.put(0.03f, 0.30f, 0.28f, in + 0.07f);
		d.put(GEM, in);
		if (d.y > 0.20f) { // the crown: three facets
			if (Math.abs(d.x) < 0.20f + (0.56f - d.y) * 0.4f)
				d.put(0.80f, 1f, 0.95f, in);
		} else {
			final float edge = (0.20f - d.y) / 0.86f; // facets of the pavilion narrow to the point
			if (d.x < -0.22f * (1f - edge))
				d.put(0.16f, 0.70f, 0.60f, in);
			else if (d.x > 0.22f * (1f - edge))
				d.put(0.10f, 0.55f, 0.55f, in);
		}
		d.put(1f, 1f, 1f, 0.035f - segment(d.x, d.y, -0.32f, 0.44f, -0.44f, 0.28f)); // glint
	}

	private static void key(Dab d) {
		final float bow = 0.115f - Math.abs((float) Math.sqrt((d.x + 0.28f) * (d.x + 0.28f)
				+ (d.y - 0.24f) * (d.y - 0.24f)) - 0.24f);
		float in = Math.max(bow, 0.095f - segment(d.x, d.y, -0.10f, 0.06f, 0.46f, -0.50f));
		in = Math.max(in, 0.075f - segment(d.x, d.y, 0.44f, -0.48f, 0.60f, -0.32f));
		in = Math.max(in, 0.075f - segment(d.x, d.y, 0.24f, -0.28f, 0.40f, -0.12f));
		d.put(0.45f, 0.26f, 0.02f, in + 0.07f);
		d.put(GOLD, in);
		d.put(1f, 0.96f, 0.70f, Math.min(in - 0.03f, d.y - d.x * 0.5f - 0.05f));
	}

	private static void chest(Dab d) {
		final float body = box(d.x, d.y + 0.24f, 0.56f, 0.30f, 0.06f);
		final float lid = Math.min(box(d.x, d.y - 0.08f, 0.58f, 0.40f, 0.30f), d.y - 0.04f);
		final float all = Math.max(body, lid);
		d.put(0.20f, 0.09f, 0.02f, all + 0.07f);
		d.put(0.55f, 0.30f, 0.12f, body);
		d.put(0.72f, 0.42f, 0.17f, lid);
		d.put(0.86f, 0.55f, 0.24f, Math.min(lid - 0.05f, d.y - 0.28f));
		for (float x = -0.36f; x <= 0.37f; x += 0.72f) // two gold bands
			d.put(GOLD, Math.min(all, 0.07f - Math.abs(d.x - x)));
		d.put(GOLD, Math.min(all, 0.05f - Math.abs(d.y - 0.02f))); // the seam
		d.put(0.45f, 0.26f, 0.02f, box(d.x, d.y + 0.04f, 0.15f, 0.17f, 0.05f));
		d.put(1f, 0.90f, 0.45f, box(d.x, d.y + 0.04f, 0.11f, 0.13f, 0.04f));
		d.put(INK, 0.045f - segment(d.x, d.y, 0f, 0f, 0f, -0.08f)); // keyhole
	}

	private static void tile(Dab d, Lettering.Glyph glyph) {
		final float square = box(d.x, d.y, 0.62f, 0.66f, 0.16f);
		d.put(0.35f, 0.08f, 0.06f, square + 0.07f);
		d.put(0.93f, 0.36f, 0.30f, square);
		d.put(1f, 0.95f, 0.86f, square - 0.09f);
		// the letter, centred on the tile
		final float h = 0.74f, w = glyph.width * Lettering.SQUEEZE * h;
		final float left = -w * 0.5f - Lettering.SLANT * h * 0.5f, bottom = -h * 0.5f;
		float best = 10f;
		for (float[] s : glyph.strokes)
			for (int k = 0; k + 3 < s.length; k += 2) {
				final float ax = left + (s[k] * Lettering.SQUEEZE + s[k + 1] * Lettering.SLANT) * h,
						ay = bottom + s[k + 1] * h;
				final float bx = left + (s[k + 2] * Lettering.SQUEEZE + s[k + 3] * Lettering.SLANT) * h,
						by = bottom + s[k + 3] * h;
				best = Math.min(best, segment(d.x, d.y, ax, ay, bx, by));
			}
		d.put(INK, 0.075f - best);
	}

	/** Positive inside a rounded rectangle of the given half sizes. */
	private static float box(float x, float y, float halfW, float halfH, float radius) {
		final float dx = Math.abs(x) - (halfW - radius), dy = Math.abs(y) - (halfH - radius);
		final float ox = Math.max(dx, 0f), oy = Math.max(dy, 0f);
		return radius - (float) Math.sqrt(ox * ox + oy * oy) - Math.min(Math.max(dx, dy), 0f);
	}

	private static float polygon(float[] v, float x, float y) {
		float best = 10f;
		boolean in = false;
		for (int i = 0; i < v.length; i += 2) {
			final int j = (i + 2) % v.length;
			best = Math.min(best, segment(x, y, v[i], v[i + 1], v[j], v[j + 1]));
			if ((v[i + 1] > y) != (v[j + 1] > y) && x < v[i] + (y - v[i + 1]) / (v[j + 1] - v[i + 1]) * (v[j] - v[i]))
				in = !in;
		}
		return in ? best : -best;
	}

	private static float segment(float x, float y, float x1, float y1, float x2, float y2) {
		final float dx = x2 - x1, dy = y2 - y1, len = dx * dx + dy * dy;
		final float t = len <= 0f ? 0f : MathUtils.clamp(((x - x1) * dx + (y - y1) * dy) / len, 0f, 1f);
		final float ex = x - x1 - dx * t, ey = y - y1 - dy * t;
		return (float) Math.sqrt(ex * ex + ey * ey);
	}

	private TreasureArt() {
	}
}
