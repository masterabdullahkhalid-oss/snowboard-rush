package ardash.lato.ui;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;

/**
 * What people have built on the mountain: a chalet, a half-timbered cottage, a log cabin, a hotel, a cafe, a barn
 * and a windmill (whose sails are a picture of their own, so they can turn).
 */
public final class HouseArt {

	public static final int CHALET = 0, COTTAGE = 1, LOG_CABIN = 2, HOTEL = 3, CAFE = 4, BARN = 5, WINDMILL = 6, KINDS = 7;
	/** Side of the square picture in model units (the house actor scales it up). */
	public static final float WIDTH = 3.3f;

	/** Where the two windows glow at night and where the smoke leaves, in percent of the picture. */
	public static final float[][] WINDOW = { { 34, 30, 66, 30 }, { 36, 27, 64, 27 }, { 36, 24, 62, 24 },
			{ 30, 46, 70, 32 }, { 33, 20, 62, 48 }, { 30, 22, 70, 22 }, { 50, 20, 50, 40 } };
	public static final float[][] CHIMNEY = { { 72, 74 }, { 30, 72 }, { 70, 63 }, { 76, 86 }, { 68, 72 }, null, null };
	/** Where the windmill's sails turn, in percent of the picture, and how wide they are. */
	public static final float HUB_X = 50f, HUB_Y = 64f, SAILS = 66f;
	private static Texture sails;

	private static final Texture[] textures = new Texture[KINDS];
	private static Model model;

	private HouseArt() {
	}

	public static Texture texture(int kind) {
		if (textures[kind] == null)
			textures[kind] = paint(kind);
		return textures[kind];
	}

	/** The four sails, centred, to be turned round their middle. */
	public static Texture sails() {
		if (sails == null) {
			final Brush b = new Brush(256);
			for (int i = 0; i < 4; i++) {
				final double a = Math.PI / 2 * i + 0.3;
				final float ux = (float) Math.cos(a), uy = (float) Math.sin(a), nx = -uy, ny = ux;
				b.ink(0x5C3A26).limb(50, 50, 50 + ux * 48, 50 + uy * 48, 1.4f, 1f);
				b.ink(0xF4EEDC, 0.95f).quad(50 + ux * 12, 50 + uy * 12, 50 + ux * 47, 50 + uy * 47,
						50 + ux * 47 + nx * 11, 50 + uy * 47 + ny * 11, 50 + ux * 12 + nx * 8, 50 + uy * 12 + ny * 8);
				for (float t = 16; t <= 46; t += 7.5f) // battens
					b.ink(0x8A6242).limb(50 + ux * t, 50 + uy * t, 50 + ux * t + nx * 10, 50 + uy * t + ny * 10, 0.6f, 0.6f);
			}
			b.ink(0x3A2418).dot(50, 50, 5f);
			b.ink(0xD3A574).dot(50, 50, 2.4f);
			sails = b.finish();
		}
		return sails;
	}

	/** A flat picture standing on its lower edge. */
	public static Model model() {
		if (model == null) {
			final Material material = new Material(TextureAttribute.createDiffuse(texture(CHALET)),
					new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
					IntAttribute.createCullFace(GL20.GL_NONE));
			final float r = WIDTH * 0.5f;
			// the picture reaches a full width below the foot: the knoll of snow the house is built on
			model = new ModelBuilder().createRect(-r, -WIDTH, 0f, r, -WIDTH, 0f, r, WIDTH, 0f, -r, WIDTH, 0f, 0f, 0f, 1f,
					material, Usage.Position | Usage.Normal | Usage.TextureCoordinates);
		}
		return model;
	}

	public static void disposeShared() {
		for (int i = 0; i < textures.length; i++) {
			if (textures[i] != null)
				textures[i].dispose();
			textures[i] = null;
		}
		if (sails != null)
			sails.dispose();
		sails = null;
		if (model != null)
			model.dispose();
		model = null;
	}

	private static Texture paint(int kind) {
		final Brush b = new Brush(512, 1024, 512);
		knoll(b);
		if (kind == CHALET)
			chalet(b);
		else if (kind == COTTAGE)
			cottage(b);
		else if (kind == LOG_CABIN)
			logCabin(b);
		else if (kind == HOTEL)
			hotel(b);
		else if (kind == CAFE)
			cafe(b);
		else if (kind == BARN)
			barn(b);
		else
			windmill(b);
		b.ink(0xF4F7FB).oval(50, 1, 46, 4).oval(26, 3, 14, 3.5f).oval(76, 3, 12, 3); // snow drifted at its foot
		return b.finish();
	}

	/** The rise of snow under a house, melting away downwards so it never ends in an edge. */
	private static void knoll(Brush b) {
		final float row = 100f / 512f; // one pixel row at a time, so no stripes
		for (float d = 0f; d < 26f; d += row) {
			final float half = Math.min(50f, 31f + 4f * (float) Math.sqrt(d) + d * 0.5f);
			final float fade = 0.8f * (float) Math.pow(1f - d / 26f, 2.2);
			for (int soft = 0; soft < 4; soft++) // feathered sides, a hill and not a block
				b.ink(0xDDEAEA, fade * (soft + 1) / 4f).rect(50f - half + soft * 2f, -d - row, 2f, row)
						.rect(50f + half - soft * 2f - 2f, -d - row, 2f, row);
			b.ink(0xDDEAEA, fade).rect(50f - half + 8f, -d - row, half * 2f - 16f, row);
		}
		b.ink(0xEEF2F8).oval(50, 0, 36, 3.2f).oval(30, 0.5f, 13, 4f).oval(72, 0.5f, 12, 3f);
	}

	/** A window: dark frame, warm panes, a sill with snow on it. */
	private static void window(Brush b, float x, float y, float w, float h) {
		b.ink(0x3A2418).rect(x - w / 2 - 1.2f, y - h / 2 - 1.2f, w + 2.4f, h + 2.4f);
		b.ink(0xFFC862).rect(x - w / 2, y - h / 2, w, h);
		b.ink(0xFFE6A8).rect(x - w / 2, y, w, h / 2);
		b.ink(0x4A2E1E).rect(x - 0.5f, y - h / 2, 1f, h).rect(x - w / 2, y - 0.5f, w, 1f);
		b.ink(0xF6F9FF).oval(x, y - h / 2 - 1.6f, w / 2 + 2f, 1.6f);
	}

	private static void door(Brush b, float x, float w, float h) {
		b.ink(0x3A2418).rect(x - w / 2 - 1f, 3, w + 2f, h + 1f);
		b.ink(0x7A3E28).rect(x - w / 2, 3, w, h);
		b.ink(0x8E4C32).rect(x - w / 2 + 1.2f, 3, w / 2 - 1.8f, h - 1.5f);
		b.ink(0xF2C14E).dot(x + w / 2 - 1.8f, 3 + h * 0.45f, 0.8f);
		b.ink(0x2F6B4F).dot(x, 3 + h * 0.72f, 2.6f);
		b.ink(0x7A3E28).dot(x, 3 + h * 0.72f, 1.2f);
		b.ink(0xD8433B).dot(x, 3 + h * 0.72f - 2.3f, 1f);
	}

	/** A pitched roof under a thick soft coat of snow, with icicles along both eaves. */
	private static void roof(Brush b, float left, float right, float eave, float apex, int tile) {
		final float mid = (left + right) / 2f;
		b.ink(tile).tri(left, eave, right, eave, mid, apex);
		b.ink(0x2A1A14, 0.55f).rect(left + 6, eave - 2.2f, right - left - 12, 2.2f); // shade under the eaves
		for (int side = -1; side <= 1; side += 2) {
			final float end = side < 0 ? left : right;
			b.ink(tile).limb(end, eave, mid, apex, 2.2f, 2.2f);
			b.ink(0xDCE7F5).limb(end - side * 0.5f, eave + 2.6f, mid, apex + 2.4f, 2.6f, 3.4f);
			b.ink(0xFBFDFF).limb(end - side * 1.5f, eave + 3.6f, mid, apex + 3.2f, 2.0f, 2.8f);
			for (int i = 1; i < 7; i++) { // lumps in the snow
				final float t = i / 7f;
				b.dot(end + (mid - end) * t, eave + (apex - eave) * t + 3.6f, 2.4f + (i % 3) * 0.6f);
			}
			for (int i = 0; i < 6; i++) { // icicles
				final float x = end - side * (2f + i * 2.3f), y = eave + (apex - eave) * (2f + i * 2.3f)
						/ (mid - left) - 1.2f;
				b.ink(0xCFE8FF, 0.95f).tri(x - 0.7f, y, x + 0.7f, y, x, y - 2.6f - (i % 3) * 1.4f);
			}
		}
	}

	private static void chimney(Brush b, float x, float foot, float top) {
		b.ink(0x6E5650).rect(x - 4, foot, 8, top - foot);
		b.ink(0x866A62).rect(x - 4, foot, 3, top - foot);
		b.ink(0x4D3B37).rect(x - 5, top - 2, 10, 3);
		b.ink(0xFBFDFF).oval(x, top + 1.6f, 6, 2.2f);
	}

	/** Little coloured lamps strung between two points. */
	private static void lamps(Brush b, float x1, float x2, float y) {
		final int[] colour = { 0xFF5B52, 0xFFD25A, 0x5FD0FF, 0x7CE08A };
		for (int i = 0; i <= 14; i++) {
			final float t = i / 14f, x = x1 + (x2 - x1) * t, drop = y - 3f * (float) Math.sin(Math.PI * ((t * 3) % 1));
			b.ink(0x2A1A14).dot(x, drop + 1f, 0.5f);
			b.ink(colour[i % 4], 0.35f).dot(x, drop, 2f);
			b.ink(colour[i % 4]).dot(x, drop, 1f);
		}
	}

	private static void chalet(Brush b) {
		chimney(b, 72, 52, 72);
		b.ink(0x8A5636).rect(18, 3, 64, 45).tri(14, 47, 86, 47, 50, 74);
		for (float y = 7; y < 56; y += 4.5f) // planks
			b.ink(0x6E4229).rect(y > 47 ? 24 : 18, y, y > 47 ? 52 : 64, 0.8f);
		b.ink(0x75706F).rect(18, 3, 64, 9); // stone footing
		for (int i = 0; i < 16; i++)
			b.ink(i % 2 == 0 ? 0x8C8787 : 0x63605F).oval(21 + i * 3.9f, i % 2 == 0 ? 9 : 5.5f, 2.6f, 2.2f);
		window(b, 31, 30, 13, 13);
		window(b, 69, 30, 13, 13);
		door(b, 50, 13, 24);
		b.ink(0x4A2C1C).rect(22, 42, 56, 2.6f).rect(22, 50, 56, 1.6f); // balcony
		for (float x = 23; x <= 76; x += 4.4f)
			b.rect(x, 44, 1.4f, 6.5f);
		window(b, 50, 56, 11, 10);
		roof(b, 8, 92, 47, 80, 0x7C2E26);
		lamps(b, 14, 86, 45);
	}

	private static void cottage(Brush b) {
		chimney(b, 30, 48, 70);
		b.ink(0xEBDCC0).rect(21, 3, 58, 42).tri(18, 44, 82, 44, 50, 70);
		b.ink(0x59382A).rect(21, 24, 58, 2).rect(21, 3, 2, 42).rect(77, 3, 2, 42).rect(48.8f, 26, 2.4f, 19);
		b.limb(23, 26, 34, 44, 0.9f, 0.9f).limb(77, 26, 66, 44, 0.9f, 0.9f).rect(30, 49, 40, 1.8f);
		b.limb(50, 50, 40, 58, 0.8f, 0.8f).limb(50, 50, 60, 58, 0.8f, 0.8f);
		window(b, 36, 35, 10, 11);
		window(b, 64, 35, 10, 11);
		window(b, 33, 15, 11, 11);
		door(b, 57, 12, 20);
		b.ink(0x8A4B30).rect(26, 6, 14, 3);
		for (int i = 0; i < 6; i++)
			b.ink(i % 2 == 0 ? 0xE0473F : 0x3F7A52).dot(27.5f + i * 2.2f, 10, 1.5f);
		b.ink(0x2B2B33).rect(69, 3, 1.2f, 22); // lantern post
		b.ink(0xFFD46A, 0.4f).dot(69.6f, 27, 4.5f);
		b.ink(0xFFE29A).rect(68, 25, 3.4f, 4);
		roof(b, 12, 88, 44, 75, 0xA8392F);
	}

	private static void logCabin(Brush b) {
		chimney(b, 70, 40, 61);
		for (int i = 0; i < 8; i++) { // logs with their round ends
			final float y = 5.5f + i * 4.6f;
			b.ink(i % 2 == 0 ? 0x7B4B2C : 0x8C5A36).rect(24, y - 2.3f, 52, 4.6f);
			b.ink(0x5C3620).rect(24, y - 2.3f, 52, 0.7f);
			b.ink(0x6B4128).dot(23, y, 2.5f).dot(77, y, 2.5f);
			b.ink(0xD3A574).dot(23, y, 1.5f).dot(77, y, 1.5f);
			b.ink(0x8C5A36).dot(23, y, 0.6f).dot(77, y, 0.6f);
		}
		b.ink(0x8C5A36).tri(24, 40, 76, 40, 50, 62);
		window(b, 36, 24, 11, 11);
		door(b, 60, 14, 26);
		window(b, 50, 47, 8, 7);
		for (int row = 0; row < 4; row++) // wood piled by the wall
			for (int i = 0; i < 4 - row; i++) {
				b.ink(0x7B4B2C).dot(81 + i * 4.6f + row * 2.3f, 6 + row * 4, 2.4f);
				b.ink(0xD9AE7E).dot(81 + i * 4.6f + row * 2.3f, 6 + row * 4, 1.4f);
			}
		b.ink(0xFBFDFF).oval(88, 22, 6, 2.4f);
		roof(b, 14, 86, 39, 66, 0x4E3427);
	}

	/** The letters a house needs for its sign, five units high. */
	private static void sign(Brush b, String word, float middle, float foot) {
		final float step = 5.2f, left = middle - word.length() * step / 2f;
		b.ink(0x2A1A14).rect(left - 2f, foot - 1.5f, word.length() * step + 3f, 8.5f);
		for (int i = 0; i < word.length(); i++) {
			final float x = left + i * step + 0.4f;
			b.ink(0xFFD97A);
			switch (word.charAt(i)) {
			case 'H':
				b.rect(x, foot, 1, 5.5f).rect(x + 3, foot, 1, 5.5f).rect(x, foot + 2.3f, 4, 1);
				break;
			case 'O':
				b.rect(x, foot, 1, 5.5f).rect(x + 3, foot, 1, 5.5f).rect(x, foot, 4, 1).rect(x, foot + 4.5f, 4, 1);
				break;
			case 'T':
				b.rect(x + 1.5f, foot, 1, 5.5f).rect(x, foot + 4.5f, 4, 1);
				break;
			case 'E':
				b.rect(x, foot, 1, 5.5f).rect(x, foot, 4, 1).rect(x, foot + 2.3f, 3, 1).rect(x, foot + 4.5f, 4, 1);
				break;
			case 'L':
				b.rect(x, foot, 1, 5.5f).rect(x, foot, 4, 1);
				break;
			case 'C':
				b.rect(x, foot, 1, 5.5f).rect(x, foot, 4, 1).rect(x, foot + 4.5f, 4, 1);
				break;
			case 'A':
				b.rect(x, foot, 1, 5.5f).rect(x + 3, foot, 1, 5.5f).rect(x, foot + 2.3f, 4, 1).rect(x, foot + 4.5f, 4, 1);
				break;
			case 'F':
				b.rect(x, foot, 1, 5.5f).rect(x, foot + 2.3f, 3, 1).rect(x, foot + 4.5f, 4, 1);
				break;
			default:
				break;
			}
		}
	}

	private static void hotel(Brush b) {
		chimney(b, 76, 62, 84);
		b.ink(0xD9B48C).rect(10, 3, 80, 62);
		b.ink(0xC29A72).rect(10, 3, 5, 62);
		b.ink(0x75706F).rect(10, 3, 80, 7);
		for (float y : new float[] { 33, 49 }) { // two floors of rooms, each with its balcony
			for (float x = 20; x <= 80; x += 15)
				window(b, x, y + 5, 8, 9);
			b.ink(0x59382A).rect(10, y - 2.5f, 80, 1.8f).rect(10, y + 3, 80, 1f);
			for (float x = 11; x < 90; x += 4)
				b.rect(x, y - 1, 0.9f, 4.5f);
		}
		window(b, 22, 18, 12, 11);
		window(b, 78, 18, 12, 11);
		door(b, 50, 15, 17);
		sign(b, "HOTEL", 50, 23);
		roof(b, 3, 97, 64, 90, 0x4A5C74);
		window(b, 50, 71, 9, 8);
		lamps(b, 10, 90, 63);
	}

	private static void cafe(Brush b) {
		chimney(b, 68, 52, 70);
		b.ink(0x4F7A74).rect(18, 3, 64, 48);
		b.ink(0x3F625D).rect(18, 3, 4, 48);
		window(b, 33, 20, 22, 16); // the big shop window
		door(b, 65, 14, 25);
		for (int i = 0; i < 12; i++) { // striped awning
			final float x = 17 + i * 5.5f;
			b.ink(i % 2 == 0 ? 0xE0473F : 0xF7EFE0).quad(x + 1.5f, 40, x + 7f, 40, x + 5.5f, 33, x, 33);
			b.dot(x + 2.8f, 33, 2.7f);
		}
		sign(b, "CAFE", 50, 43.5f);
		window(b, 38, 56, 10, 9);
		window(b, 62, 56, 10, 9);
		b.ink(0x4F7A74).tri(18, 51, 82, 51, 50, 66);
		roof(b, 10, 90, 52, 78, 0x7C2E26);
		b.ink(0x6B4128).rect(7, 11, 12, 1.5f).rect(12.4f, 3, 1.2f, 8); // a table outside, with something hot on it
		b.ink(0xF7EFE0).rect(10, 12.5f, 3, 3).rect(14, 12.5f, 3, 3);
	}

	private static void barn(Brush b) {
		b.ink(0x9E3B30).rect(17, 3, 66, 40).tri(17, 42, 83, 42, 50, 68);
		for (float x = 20; x < 83; x += 5.5f)
			b.ink(0x852F27).rect(x, 3, 0.9f, 40);
		b.ink(0xF2E8D8).rect(34, 3, 32, 31);
		b.ink(0x7A2B23).rect(35.5f, 3, 13.5f, 29.5f).rect(51, 3, 13.5f, 29.5f);
		b.ink(0xF2E8D8).limb(36, 4, 48, 31, 0.9f, 0.9f).limb(48, 4, 36, 31, 0.9f, 0.9f).limb(52, 4, 64, 31, 0.9f, 0.9f)
				.limb(64, 4, 52, 31, 0.9f, 0.9f);
		b.ink(0xF2E8D8).dot(50, 47, 7f);
		b.ink(0x3A2418).dot(50, 47, 5.4f);
		window(b, 25, 24, 8, 9);
		window(b, 75, 24, 8, 9);
		roof(b, 10, 90, 41, 74, 0x4E3427);
		for (int i = 0; i < 3; i++) { // bales of hay
			final float x = 82 + (i % 2) * 9f, y = i == 2 ? 14 : 3;
			b.ink(0xD9A94A).rect(i == 2 ? 86 : x - 2, y, 10, 10);
			b.ink(0xB7862F).rect(i == 2 ? 88 : x, y, 1, 10).rect(i == 2 ? 93 : x + 5, y, 1, 10);
		}
	}

	private static void windmill(Brush b) {
		b.ink(0xD9D2C4).quad(31, 3, 69, 3, 60, 62, 40, 62);
		b.ink(0xC4BBAB).quad(31, 3, 39, 3, 44, 62, 40, 62);
		for (int i = 0; i < 18; i++) // old stones showing
			b.ink(0xB3AA9C).oval(38 + (i * 13) % 25, 7 + (i * 7) % 50, 2.4f, 1.3f);
		door(b, 50, 11, 18);
		window(b, 50, 40, 8, 9);
		roof(b, 33, 67, 61, 80, 0x7C2E26);
	}
}
