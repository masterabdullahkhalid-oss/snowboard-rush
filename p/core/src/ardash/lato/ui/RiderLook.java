package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.IntMap;

import ardash.lato.A;
import ardash.lato.A.ARAsset;

/**
 * The rider's pictures in any jacket on any board. The art is drawn in flat colours, so the jacket, hood and
 * board can be repainted exactly: the five poses are copied once per combination.
 */
public final class RiderLook {

	private static final ARAsset[] POSES = { ARAsset.P1_RIDE, ARAsset.P1_JUMP, ARAsset.P1_DUCK,
			ARAsset.P1_CRASH_ASS, ARAsset.P1_CRASH_NOSE,
			ARAsset.P1_GRIND, ARAsset.P1_GRAB_NOSE, ARAsset.P1_GRAB_INDY, ARAsset.P1_GRAB_METHOD,
			ARAsset.P1_VICTORY }; // F1 + G10

	/** Jacket and its shade for each rider; the first is the art as drawn. */
	private static final Color[][] JACKET = {
			{ new Color(0xbc6d56ff), new Color(0xa83c40ff) },
			{ new Color(0x2fb7a8ff), new Color(0x167a78ff) },
			{ new Color(0xe9ae2cff), new Color(0xc26a14ff) },
			{ new Color(0x8f6fe0ff), new Color(0x5b3aa8ff) },
			{ new Color(0x3d8ef0ff), new Color(0x2159b0ff) } };
	/** The colour of each snowboard; the first is the art as drawn. */
	public static final Color[] BOARD = { new Color(0x473a2eff), new Color(0x4fd6ffff), new Color(0xff5a2aff),
			new Color(0x35e08aff), new Color(0xd65cffff), new Color(0xffd23eff) };
	/** One sheet of the five poses per rider and board, made when first asked for. */
	private static final IntMap<TextureRegion[]> sheets = new IntMap<TextureRegion[]>();

	public static Color jacket(int rider) {
		return JACKET[rider][0];
	}

	/** Frames of the riding sway, kept after the five poses on each sheet. */
	public static final int SWAY = 6;

	/** The picture of pose {@code index} (0 ride, 1 jump, 2 duck, 3 and 4 the falls). */
	public static TextureRegion pose(int rider, int board, int index) {
		return sheet(rider, board)[index];
	}

	/** The riding picture at a moment of the sway; {@code phase} counts 0..{@link #SWAY}-1 and round again. */
	public static TextureRegion sway(int rider, int board, int phase) {
		return sheet(rider, board)[POSES.length + Math.abs(phase) % SWAY];
	}

	public static TextureRegion pose(int rider, int board, ARAsset asset) {
		for (int i = 0; i < POSES.length; i++)
			if (POSES[i] == asset)
				return pose(rider, board, i);
		throw new IllegalArgumentException("not a rider pose: " + asset);
	}

	private static TextureRegion[] sheet(int rider, int board) {
		final int key = rider * 16 + board;
		TextureRegion[] sheet = sheets.get(key);
		if (sheet == null) {
			sheet = paint(rider, board);
			sheets.put(key, sheet);
		}
		return sheet;
	}

	private static TextureRegion[] paint(int rider, int board) {
		final int count = POSES.length + SWAY;
		final Brush[] brushes = new Brush[count];
		for (int i = 0; i < count; i++) {
			brushes[i] = new Brush(256);
			final float sway = i < POSES.length ? 0f : MathUtils.sin(MathUtils.PI2 * (i - POSES.length) / SWAY);
			RiderArt.paint(brushes[i], i < POSES.length ? i : RiderArt.RIDE, sway, rgb(JACKET[rider][0]),
					rgb(JACKET[rider][1]), rgb(BOARD[board]));
		}
		final TextureRegion[] regions = new TextureRegion[count];
		for (int i = 0; i < count; i++) {
			final AtlasRegion region = new AtlasRegion(brushes[i].finish(), 0, 0, 256, 256);
			// the way display tells the poses apart by it
			region.name = A.getTextureRegion(POSES[i < POSES.length ? i : 0]).name;
			regions[i] = region;
		}
		return regions;
	}

	private static int rgb(Color c) {
		return Color.rgb888(c);
	}

	/** Colour of a trail at a moment (the aurora one drifts through the northern lights). */
	public static Color trail(int trail, float time, Color out) {
		switch (trail) {
		case 1:
			return out.set(1f, 0.80f, 0.20f, 1f);
		case 2:
			return out.set(0.20f, 0.90f, 1f, 1f);
		case 3:
			return out.set(1f, 0.42f, 0.68f, 1f);
		case 4:
			return out.set(1f, 1f, 1f, 1f);
		case 5: {
			final float t = 0.5f + 0.5f * MathUtils.sin(time * 2.2f);
			return out.set(0.25f + 0.45f * t, 1f - 0.55f * t, 0.65f + 0.35f * t, 1f);
		}
		default:
			return out.set(1f, 1f, 1f, 1f);
		}
	}

	public static void disposeShared() {
		for (TextureRegion[] sheet : sheets.values())
			for (TextureRegion region : sheet)
				region.getTexture().dispose();
		sheets.clear();
	}

	private RiderLook() {
	}
}
