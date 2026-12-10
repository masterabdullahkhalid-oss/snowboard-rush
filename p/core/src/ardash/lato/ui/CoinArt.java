/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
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

import ardash.lato.meta.Rules;

/**
 * The game's three coins, told apart by shape as well as colour:
 * the gold <b>snow coin</b> (round, a snowflake), the blue <b>ice crystal</b> (six sides, a gem) and the
 * violet <b>aurora star</b> (a sunburst with a star). Drawn once into textures and used everywhere:
 * on the slope, flying to the counter, in the HUD. See {@link Rules#coinWorth} for what each is worth.
 */
public final class CoinArt {

	private static final int KINDS = 3;
	private static final float[] WORLD_SIZE = { 0.85f, 1.05f, 1.2f };
	private static final Color[] TINT = { new Color(1f, 0.82f, 0.28f, 1f), new Color(0.45f, 0.86f, 1f, 1f),
			new Color(0.93f, 0.55f, 1f, 1f) };
	private static final int SIZE = 256, SPARKLE = 64;

	private static final Texture[] textures = new Texture[KINDS];
	private static final TextureRegion[] regions = new TextureRegion[KINDS];
	private static Texture sparkleTexture;
	private static TextureRegion sparkle;
	private static Model model;

	public static TextureRegion region() {
		return region(Rules.COIN_GOLD);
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

	/** The colour of a coin's sparks, ring and number. */
	public static Color tint(int kind) {
		return TINT[kind];
	}

	/** How much larger than the gold coin this kind is drawn on the slope. */
	public static float scale(int kind) {
		return WORLD_SIZE[kind] / WORLD_SIZE[0];
	}

	/** A white four-pointed twinkle; tint it with the batch colour. */
	public static TextureRegion sparkle() {
		if (sparkle == null) {
			final Pixmap p = new Pixmap(SPARKLE, SPARKLE, Pixmap.Format.RGBA8888);
			p.setBlending(Pixmap.Blending.None);
			for (int j = 0; j < SPARKLE; j++)
				for (int i = 0; i < SPARKLE; i++) {
					final float x = Math.abs((i + 0.5f) * 2f / SPARKLE - 1f), y = Math.abs((j + 0.5f) * 2f / SPARKLE - 1f);
					final float ray = (float) (Math.sqrt(x) + Math.sqrt(y));
					p.drawPixel(i, j, Color.rgba8888(1f, 1f, 1f, MathUtils.clamp((1f - ray) * 4f, 0f, 1f)));
				}
			sparkleTexture = new Texture(p);
			sparkleTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
			p.dispose();
			sparkle = new TextureRegion(sparkleTexture);
		}
		return sparkle;
	}

	/** A flat gold coin centred on its origin that shows its own colours, whatever the light. */
	public static Model model() {
		if (model == null) {
			final Material material = new Material(TextureAttribute.createDiffuse(texture(Rules.COIN_GOLD)),
					ColorAttribute.createDiffuse(Color.WHITE),
					new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
					IntAttribute.createCullFace(GL20.GL_NONE));
			final float r = WORLD_SIZE[0] * 0.5f;
			model = new ModelBuilder().createRect(-r, -r, 0f, r, -r, 0f, r, r, 0f, -r, r, 0f, 0f, 0f, 1f, material,
					Usage.Position | Usage.Normal | Usage.TextureCoordinates);
		}
		return model;
	}

	/** Free the textures; call once when the application closes. */
	public static void disposeShared() {
		if (model != null)
			model.dispose();
		for (int i = 0; i < KINDS; i++) {
			if (textures[i] != null)
				textures[i].dispose();
			textures[i] = null;
			regions[i] = null;
		}
		if (sparkleTexture != null)
			sparkleTexture.dispose();
		sparkleTexture = null;
		sparkle = null;
		model = null;
	}

	private static Texture paint(int kind) {
		final Pixmap p = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);

		// colours of each medal: outline, bevel (dark to light), groove, face (dark to light), emblem, its shadow
		final Color edge, bevel0, bevel1, groove, face0, face1, emblem, shade;
		if (kind == Rules.COIN_ICE) {
			edge = new Color(0.04f, 0.28f, 0.52f, 1f);
			bevel0 = new Color(0.16f, 0.56f, 0.82f, 1f);
			bevel1 = new Color(0.80f, 0.97f, 1f, 1f);
			groove = new Color(0.05f, 0.36f, 0.62f, 1f);
			face0 = new Color(0.08f, 0.50f, 0.84f, 1f);
			face1 = new Color(0.36f, 0.83f, 0.98f, 1f);
			emblem = new Color(1f, 1f, 1f, 1f);
			shade = new Color(0.03f, 0.30f, 0.56f, 1f);
		} else if (kind == Rules.COIN_AURORA) {
			edge = new Color(0.30f, 0.06f, 0.40f, 1f);
			bevel0 = new Color(0.98f, 0.62f, 0.14f, 1f);
			bevel1 = new Color(1f, 0.95f, 0.62f, 1f);
			groove = new Color(0.40f, 0.08f, 0.52f, 1f);
			face0 = new Color(0.52f, 0.10f, 0.70f, 1f);
			face1 = new Color(0.97f, 0.36f, 0.70f, 1f);
			emblem = new Color(1f, 0.98f, 0.86f, 1f);
			shade = new Color(0.34f, 0.04f, 0.46f, 1f);
		} else {
			edge = new Color(0.62f, 0.36f, 0.03f, 1f);
			bevel0 = new Color(0.80f, 0.50f, 0.06f, 1f);
			bevel1 = new Color(1f, 0.90f, 0.45f, 1f);
			groove = new Color(0.66f, 0.38f, 0.02f, 1f);
			face0 = new Color(0.96f, 0.62f, 0.07f, 1f);
			face1 = new Color(1f, 0.82f, 0.22f, 1f);
			emblem = new Color(1f, 0.99f, 0.93f, 1f);
			shade = new Color(0.64f, 0.35f, 0.02f, 1f);
		}

		final float[] shape = emblem(kind);
		final Color face = new Color(), out = new Color();
		final float px = 2f / SIZE; // one pixel in coin units (-1..1)
		for (int j = 0; j < SIZE; j++) {
			for (int i = 0; i < SIZE; i++) {
				final float x = (i + 0.5f) * px - 1f, y = 1f - (j + 0.5f) * px; // y up
				final float in = inside(kind, x, y); // how far inside the outline
				final float cover = MathUtils.clamp(in / (px * 1.5f), 0f, 1f);
				if (cover <= 0f) {
					p.drawPixel(i, j, Color.rgba8888(edge.r, edge.g, edge.b, 0f));
					continue;
				}
				final float lit = MathUtils.clamp(0.5f + (y - x * 0.6f) * 0.55f, 0f, 1f); // light from top left
				// the raised rim: dark edge, bright bevel
				out.set(edge);
				blend(out, face.set(bevel0).lerp(bevel1, lit), (in - 0.07f) / px);
				// the face, sunk inside a groove
				blend(out, groove, (in - 0.22f) / px);
				final float faceIn = (in - 0.28f) / px;
				face.set(face0).lerp(face1, lit);
				if (kind == Rules.COIN_ICE) { // cut facets
					final int facet = (int) ((MathUtils.atan2(y, x) * MathUtils.radiansToDegrees + 360f) / 60f);
					face.lerp(facet % 2 == 0 ? bevel1 : groove, 0.16f);
				}
				blend(out, face, faceIn);
				// the emblem with its shadow
				blend(out, shade, Math.min(depth(kind, shape, x - 0.028f, y + 0.040f) / px, faceIn));
				face.set(emblem);
				if (kind == Rules.COIN_ICE && x > 0f)
					face.lerp(face1, 0.45f); // the gem's shaded side
				blend(out, face, depth(kind, shape, x, y) / px);
				// a diagonal streak of shine
				final float streak = Math.abs((x + y) * 0.7071f - 0.36f);
				final float shine = MathUtils.clamp(1f - streak / 0.13f, 0f, 1f) * (in > 0.07f ? 0.5f : 0f);
				out.lerp(1f, 1f, 1f, 1f, shine);
				p.drawPixel(i, j, Color.rgba8888(out.r, out.g, out.b, cover));
			}
		}
		final Texture t = new Texture(p, true);
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		p.dispose();
		return t;
	}

	/** The outline of each medal: positive inside. */
	private static float inside(int kind, float x, float y) {
		if (kind == Rules.COIN_ICE) { // six sides, point up
			final float flat = Math.max(Math.abs(x),
					Math.max(Math.abs(x * 0.5f + y * 0.866f), Math.abs(x * 0.5f - y * 0.866f)));
			return 0.86f - flat;
		}
		final float d = (float) Math.sqrt(x * x + y * y);
		if (kind == Rules.COIN_AURORA) { // a sunburst with eight soft points
			final float wave = Math.abs(MathUtils.cos(MathUtils.atan2(y, x) * 4f));
			return 0.86f + 0.13f * wave * wave * wave - d;
		}
		return 0.98f - d;
	}

	/** Line segments of the emblem: the snowflake's arms, or the outline of the gem or star. */
	private static float[] emblem(int kind) {
		if (kind == Rules.COIN_GOLD) { // six arms, each with two pairs of branches
			final float[] flake = new float[6 * 5 * 4];
			int n = 0;
			for (int arm = 0; arm < 6; arm++) {
				final float a = 90f + arm * 60f;
				n = segment(flake, n, 0f, 0f, 0.52f * MathUtils.cosDeg(a), 0.52f * MathUtils.sinDeg(a));
				for (int pair = 0; pair < 2; pair++) {
					final float at = pair == 0 ? 0.24f : 0.39f, length = pair == 0 ? 0.17f : 0.12f;
					final float bx = at * MathUtils.cosDeg(a), by = at * MathUtils.sinDeg(a);
					for (int side = -1; side <= 1; side += 2)
						n = segment(flake, n, bx, by, bx + length * MathUtils.cosDeg(a + side * 52f),
								by + length * MathUtils.sinDeg(a + side * 52f));
				}
			}
			return flake;
		}
		final int corners = kind == Rules.COIN_ICE ? 4 : 10;
		final float[] px = new float[corners], py = new float[corners];
		if (kind == Rules.COIN_ICE) {
			px[0] = 0f;     py[0] = 0.50f;
			px[1] = -0.32f; py[1] = 0f;
			px[2] = 0f;     py[2] = -0.50f;
			px[3] = 0.32f;  py[3] = 0f;
		} else {
			for (int i = 0; i < corners; i++) {
				final float r = i % 2 == 0 ? 0.56f : 0.24f, a = 90f + i * 36f;
				px[i] = r * MathUtils.cosDeg(a);
				py[i] = r * MathUtils.sinDeg(a);
			}
		}
		final float[] outline = new float[corners * 4];
		for (int i = 0; i < corners; i++)
			segment(outline, i * 4, px[i], py[i], px[(i + 1) % corners], py[(i + 1) % corners]);
		return outline;
	}

	/** How far inside the emblem a point is: negative outside. */
	private static float depth(int kind, float[] shape, float x, float y) {
		final float d = distance(shape, x, y);
		if (kind == Rules.COIN_GOLD)
			return 0.058f - d; // thick lines
		boolean in = false; // even-odd rule
		for (int k = 0; k < shape.length; k += 4) {
			if ((shape[k + 1] > y) != (shape[k + 3] > y) && x < shape[k]
					+ (y - shape[k + 1]) / (shape[k + 3] - shape[k + 1]) * (shape[k + 2] - shape[k]))
				in = !in;
		}
		return in ? d : -d;
	}

	/** Paint {@code color} over {@code base} with anti-aliasing: {@code inside} is how many pixels inside. */
	private static void blend(Color base, Color color, float inside) {
		base.lerp(color, MathUtils.clamp(inside + 0.5f, 0f, 1f));
	}

	private static int segment(float[] list, int at, float x1, float y1, float x2, float y2) {
		list[at] = x1;
		list[at + 1] = y1;
		list[at + 2] = x2;
		list[at + 3] = y2;
		return at + 4;
	}

	private static float distance(float[] list, float x, float y) {
		float best = 10f;
		for (int k = 0; k < list.length; k += 4) {
			final float dx = list[k + 2] - list[k], dy = list[k + 3] - list[k + 1];
			final float t = MathUtils.clamp(((x - list[k]) * dx + (y - list[k + 1]) * dy) / (dx * dx + dy * dy), 0f, 1f);
			final float ex = x - list[k] - dx * t, ey = y - list[k + 1] - dy * t;
			best = Math.min(best, ex * ex + ey * ey);
		}
		return (float) Math.sqrt(best);
	}

	private CoinArt() {
	}
}
