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

import ardash.lato.meta.PowerUps;

/**
 * The power-up orbs: a dark glass disc with a coloured rim and a white sign for each kind. The same picture
 * floats on the slope and shows in the HUD.
 */
public final class PowerArt {

	public static final float WORLD_SIZE = 1.25f;
	private static final int SIZE = 192;
	private static final String[] NAME = { "COIN FRENZY", "SHIELD", "MAGNET", "DOUBLE COINS", "INVINCIBLE",
			"GOLDEN BOARD", "TURBO", "SUPER JUMP", "GLIDER" }; // C6
	private static final Color[] TINT = { new Color(0.33f, 0.88f, 1f, 1f), new Color(0.43f, 0.91f, 0.66f, 1f),
			new Color(1f, 0.43f, 0.43f, 1f), new Color(1f, 0.70f, 0.28f, 1f), new Color(0.77f, 0.55f, 1f, 1f),
			new Color(1f, 0.84f, 0.31f, 1f), new Color(0.66f, 1f, 0.35f, 1f), new Color(0.44f, 0.69f, 1f, 1f),
			new Color(0.55f, 0.85f, 1f, 1f) }; // C6 glider: sky blue

	private static final Texture[] textures = new Texture[PowerUps.COUNT];
	private static final TextureRegion[] regions = new TextureRegion[PowerUps.COUNT];
	private static Model model;

	public static String id(int kind) {
		return NAME[kind].toLowerCase().replace(' ', '_');
	}

	public static String name(int kind) {
		return NAME[kind];
	}

	public static Color tint(int kind) {
		return TINT[kind];
	}

	public static TextureRegion region(int kind) {
		if (regions[kind] == null) {
			textures[kind] = paint(kind);
			regions[kind] = new TextureRegion(textures[kind]);
		}
		return regions[kind];
	}

	public static Texture texture(int kind) {
		region(kind);
		return textures[kind];
	}

	/** A flat orb centred on its origin; give it the texture of its kind. */
	public static Model model() {
		if (model == null) {
			final Material material = new Material(TextureAttribute.createDiffuse(texture(PowerUps.FRENZY)),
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
		for (int i = 0; i < PowerUps.COUNT; i++) {
			if (textures[i] != null)
				textures[i].dispose();
			textures[i] = null;
			regions[i] = null;
		}
	}

	private static Texture paint(int kind) {
		final Pixmap p = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		final Color tint = TINT[kind], out = new Color(), c = new Color();
		final float px = 2f / SIZE;
		for (int j = 0; j < SIZE; j++) {
			for (int i = 0; i < SIZE; i++) {
				final float x = (i + 0.5f) * px - 1f, y = 1f - (j + 0.5f) * px; // y up
				final float d = (float) Math.sqrt(x * x + y * y);
				// a soft coloured halo outside the rim
				float alpha = MathUtils.clamp((1f - d) / 0.2f, 0f, 1f) * 0.55f;
				out.set(tint);
				final float disc = MathUtils.clamp((0.84f - d) / (px * 1.5f), 0f, 1f);
				if (disc > 0f) {
					final float lit = MathUtils.clamp(0.5f + (y - x * 0.5f) * 0.6f, 0f, 1f);
					c.set(tint).lerp(1f, 1f, 1f, 1f, lit * 0.45f); // the rim
					out.lerp(c, disc);
					c.set(0.05f, 0.09f, 0.20f, 1f).lerp(tint.r, tint.g, tint.b, 1f, 0.10f + lit * 0.20f); // glass
					out.lerp(c, MathUtils.clamp((0.70f - d) / px, 0f, 1f));
					// the sign, with its shadow
					c.set(0.01f, 0.03f, 0.09f, 1f);
					out.lerp(c, MathUtils.clamp(sign(kind, (x - 0.03f) / 0.98f, (y + 0.05f) / 0.98f) / px + 0.5f, 0f, 1f));
					c.set(1f, 1f, 1f, 1f).lerp(tint, MathUtils.clamp(0.35f - y, 0f, 0.7f));
					out.lerp(c, MathUtils.clamp(sign(kind, x / 0.98f, y / 0.98f) / px + 0.5f, 0f, 1f));
					alpha = alpha + (1f - alpha) * disc;
				}
				p.drawPixel(i, j, Color.rgba8888(out.r, out.g, out.b, alpha));
			}
		}
		final Texture t = new Texture(p, true);
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		p.dispose();
		return t;
	}

	private static final float[] BOLT = { 0.12f, 0.52f, -0.28f, -0.06f, -0.03f, -0.06f, -0.14f, -0.52f, 0.30f, 0.10f,
			0.03f, 0.10f };
	private static final float[] SHIELD = { -0.36f, 0.34f, 0f, 0.50f, 0.36f, 0.34f, 0.32f, -0.12f, 0f, -0.50f,
			-0.32f, -0.12f };
	private static final float[] STAR = { 0f, 0.55f, 0.13f, 0.18f, 0.52f, 0.17f, 0.21f, -0.07f, 0.32f, -0.45f, 0f,
			-0.22f, -0.32f, -0.45f, -0.21f, -0.07f, -0.52f, 0.17f, -0.13f, 0.18f };
	private static final float[] CROWN = { -0.42f, -0.30f, -0.50f, 0.32f, -0.22f, 0.04f, 0f, 0.46f, 0.22f, 0.04f,
			0.50f, 0.32f, 0.42f, -0.30f };

	private static final float[] ARROW = { 0f, 0.54f, 0.42f, 0.08f, 0.17f, 0.08f, 0.17f, -0.48f, -0.17f, -0.48f,
			-0.17f, 0.08f, -0.42f, 0.08f };

	/** How far inside the sign a point is (coin units); negative outside. */
	private static float sign(int kind, float x, float y) {
		switch (kind) {
		case PowerUps.FRENZY:
			return polygon(BOLT, x, y);
		case PowerUps.SHIELD:
			return polygon(SHIELD, x, y);
		case PowerUps.INVINCIBLE:
			return polygon(STAR, x, y);
		case PowerUps.GOLDEN:
			return polygon(CROWN, x, y);
		case PowerUps.MAGNET: {
			// a horseshoe: half a ring, two legs and their separate tips
			final float ring = y <= -0.08f ? Math.abs((float) Math.sqrt(x * x + (y + 0.08f) * (y + 0.08f)) - 0.29f)
					: Math.min(segment(x, y, -0.29f, -0.08f, -0.29f, 0.12f), segment(x, y, 0.29f, -0.08f, 0.29f, 0.12f));
			final float tips = Math.max(Math.abs(Math.abs(x) - 0.29f) - 0.12f, Math.abs(y - 0.40f) - 0.08f);
			return Math.max(0.12f - ring, -tips);
		}
		case PowerUps.TURBO: { // two chevrons
			float d = 10f;
			for (int i = 0; i < 2; i++) {
				final float cx = -0.30f + i * 0.38f;
				d = Math.min(d, Math.min(segment(x, y, cx, 0.32f, cx + 0.28f, 0f), segment(x, y, cx + 0.28f, 0f, cx, -0.32f)));
			}
			return 0.09f - d;
		}
		case PowerUps.SUPER_JUMP:
			return polygon(ARROW, x, y);
		case PowerUps.GLIDER: { // C6: simple wing silhouette — two arcs meeting at a tip
			final float wing = Math.min(segment(x, y, -0.45f, 0.05f, 0f, -0.30f),
					segment(x, y, 0f, -0.30f, 0.45f, 0.05f));
			return 0.07f - Math.min(wing, Math.abs(y - 0.12f) - 0.08f);
		}
		default: { // "x2"
			float d = Math.min(segment(x, y, -0.50f, -0.28f, -0.18f, 0.06f), segment(x, y, -0.50f, 0.06f, -0.18f, -0.28f));
			final float[] two = { 0.04f, 0.20f, 0.14f, 0.34f, 0.33f, 0.34f, 0.43f, 0.21f, 0.39f, 0.05f, 0.05f, -0.30f,
					0.46f, -0.30f };
			for (int k = 0; k + 3 < two.length; k += 2)
				d = Math.min(d, segment(x, y, two[k], two[k + 1], two[k + 2], two[k + 3]));
			return 0.085f - d;
		}
		}
	}

	/** Signed distance to a filled outline given as x, y pairs. */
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
		final float dx = x2 - x1, dy = y2 - y1;
		final float t = MathUtils.clamp(((x - x1) * dx + (y - y1) * dy) / (dx * dx + dy * dy), 0f, 1f);
		final float ex = x - x1 - dx * t, ey = y - y1 - dy * t;
		return (float) Math.sqrt(ex * ex + ey * ey);
	}

	private PowerArt() {
	}
}
