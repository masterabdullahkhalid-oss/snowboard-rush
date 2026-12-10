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

import ardash.lato.meta.World;

/**
 * The living things beside the track, painted as little frame-by-frame pictures that face right and stand on
 * their lower edge. Frames 0..{@link #STEPS}-1 are a step cycle, {@link #STAND} is at rest, {@link #ACT} is what that
 * creature does (grazing, howling, rearing up, sliding on its belly).
 */
public final class PropArt {

	public static final int STEPS = 8, STAND = STEPS, ACT = STEPS + 1, FRAMES = STEPS + 2;
	public static final float WORLD_SIZE = 2.3f;
	private static final Texture[][] textures = new Texture[World.PROPS][FRAMES];
	private static Model model;

	private PropArt() {
	}

	public static Texture texture(int kind, int frame) {
		if (textures[kind][frame] == null) {
			final Brush b = new Brush(256);
			paint(b, kind, frame);
			textures[kind][frame] = b.finish();
		}
		return textures[kind][frame];
	}

	/** A flat picture whose foot is at its origin; give it the texture of its frame. */
	public static Model model() {
		if (model == null) {
			final Material material = new Material(TextureAttribute.createDiffuse(texture(World.DEER, STAND)),
					new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
					IntAttribute.createCullFace(GL20.GL_NONE));
			final float r = WORLD_SIZE * 0.5f, h = WORLD_SIZE;
			model = new ModelBuilder().createRect(-r, 0f, 0f, r, 0f, 0f, r, h, 0f, -r, h, 0f, 0f, 0f, 1f, material,
					Usage.Position | Usage.Normal | Usage.TextureCoordinates);
		}
		return model;
	}

	public static void disposeShared() {
		for (Texture[] frames : textures)
			for (int i = 0; i < frames.length; i++) {
				if (frames[i] != null)
					frames[i].dispose();
				frames[i] = null;
			}
		if (model != null)
			model.dispose();
		model = null;
	}

	private static void paint(Brush b, int kind, int f) {
		switch (kind) {
		case World.DEER:
			deer(b, f);
			break;
		case World.HARE:
			hare(b, f);
			break;
		case World.FOX:
			fox(b, f);
			break;
		case World.GOAT:
			goat(b, f);
			break;
		case World.WOLF:
			wolf(b, f);
			break;
		case World.BEAR:
			bear(b, f, 0x6E4A33, 0x5A3B29, 0x9A7456);
			break;
		case World.POLAR_BEAR:
			bear(b, f, 0xF2F4F8, 0xD3DBE8, 0xE4E9F2);
			break;
		case World.DOG:
			dog(b, f);
			break;
		case World.SHEEP:
			sheep(b, f);
			break;
		case World.PENGUIN:
			penguin(b, f);
			break;
		case World.BIRD:
			bird(b, f);
			break;
		case World.SKIER:
			skier(b, f);
			break;
		case World.SNOWMAN:
			snowman(b, f);
			break;
		case World.DIGGER:
		case World.CHOPPER:
		case World.WALKER:
		case World.CHILD:
			person(b, kind, f);
			break;
		case World.CAMPFIRE:
			campfire(b, f);
			break;
		case World.BRIDGE:
			bridge(b);
			break;
		default:
			flag(b, f);
		}
	}

	/** The sine of frame {@code f} of the cycle. */
	private static float wave(int f) {
		return (float) Math.sin(2 * Math.PI * f / STEPS);
	}

	// ---- four legs ----

	/** One leg in the step cycle: thigh, shin and hoof. {@code off} is where in the cycle this leg is. */
	private static void leg(Brush b, int f, float off, float hipX, float hipY, float stride, float lift, float r,
			int colour, int hoof) {
		float footX = hipX, footY = r * 0.6f;
		if (f < STAND) {
			final double a = 2 * Math.PI * (f / (double) STEPS + off);
			footX += stride * (float) Math.sin(a);
			footY += lift * Math.max(0f, (float) Math.cos(a));
		}
		final float kneeX = (hipX + footX) / 2f + (footY > r ? 3f : 1f), kneeY = (hipY + footY) / 2f + 1f;
		b.ink(colour).limb(hipX, hipY, kneeX, kneeY, r * 1.5f, r).limb(kneeX, kneeY, footX, footY, r, r * 0.75f);
		b.ink(hoof).dot(footX + r * 0.3f, footY, r * 0.9f);
	}

	private static void eye(Brush b, float x, float y, float r) {
		b.ink(0x14141C).dot(x, y, r);
		b.ink(0xFFFFFF).dot(x + r * 0.35f, y + r * 0.35f, r * 0.35f);
	}

	private static void deer(Brush b, int f) {
		final int coat = 0x8A5A3C, dark = 0x6A432C, belly = 0xD9C2A4;
		leg(b, f, 0.5f, 36, 40, 9, 7, 2.1f, dark, 0x2A1C14);
		leg(b, f, 0.0f, 66, 40, 9, 7, 2.1f, dark, 0x2A1C14);
		b.ink(coat).oval(50, 46, 23, 12).dot(66, 47, 11).dot(34, 46, 11.5f);
		b.ink(belly).oval(50, 39, 18, 4.5f);
		b.ink(0xF4EBDD).dot(26, 50, 5.5f); // rump
		b.ink(dark).limb(26, 52, 20, 57, 2.4f, 1.2f);
		leg(b, f, 0.25f, 31, 41, 9, 7, 2.4f, coat, 0x2A1C14);
		leg(b, f, 0.75f, 62, 41, 9, 7, 2.4f, coat, 0x2A1C14);
		final boolean graze = f == ACT;
		final float hx = graze ? 84 : 77, hy = graze ? 20 : 72;
		b.ink(coat).limb(66, 50, hx - 3, hy - 2, 8f, 4.5f).dot(hx, hy, 6.2f);
		b.limb(hx, hy, hx + 10, hy - 3.5f, 5f, 2.8f);
		b.ink(belly).limb(hx + 4, hy - 4.5f, hx + 9.5f, hy - 5f, 2f, 1.6f);
		b.ink(0x1E1410).dot(hx + 11, hy - 3, 1.7f);
		b.ink(dark).limb(hx - 3, hy + 4, hx - 10, hy + 11, 2.4f, 0.8f); // ear
		b.ink(belly).limb(hx - 4, hy + 5, hx - 8.5f, hy + 9.5f, 1f, 0.5f);
		eye(b, hx + 2.5f, hy + 1.5f, 1.4f);
		b.ink(0x5B3D2A); // antlers
		b.limb(hx - 1, hy + 5, hx - 5, hy + 18, 1.4f, 1f).limb(hx - 5, hy + 18, hx - 12, hy + 23, 1f, 0.6f);
		b.limb(hx - 3.5f, hy + 13, hx + 3, hy + 21, 1f, 0.6f).limb(hx + 2, hy + 5, hx + 8, hy + 16, 1.2f, 0.7f);
		b.limb(hx + 6, hy + 12, hx + 13, hy + 15, 0.9f, 0.5f);
	}

	private static void fox(Brush b, int f) {
		final int coat = 0xE0702A, dark = 0xB4511C;
		leg(b, f, 0.5f, 40, 24, 9, 6, 1.9f, dark, 0x2A1810);
		leg(b, f, 0.0f, 64, 24, 9, 6, 1.9f, dark, 0x2A1810);
		final float wag = f < STAND ? 3f * wave(f * 2) : 0f;
		b.ink(coat).limb(34, 30, 20, 34 + wag, 6f, 8.5f).limb(20, 34 + wag, 8, 44 + wag, 8.5f, 4f);
		b.ink(0xFBF6EE).dot(8, 45 + wag, 4.2f).dot(11, 42 + wag, 3.4f);
		b.ink(coat).oval(50, 31, 20, 9).dot(64, 33, 9).dot(36, 31, 8.5f);
		b.ink(0xFBF6EE).limb(62, 26, 70, 36, 4.2f, 3f);
		leg(b, f, 0.25f, 36, 25, 9, 6, 2.2f, coat, 0x2A1810);
		leg(b, f, 0.75f, 61, 25, 9, 6, 2.2f, coat, 0x2A1810);
		final boolean sniff = f == ACT;
		final float hx = sniff ? 80 : 74, hy = sniff ? 20 : 47;
		b.ink(coat).limb(66, 35, hx, hy, 7f, 6f).dot(hx, hy, 8f).limb(hx, hy - 1, hx + 13, hy - 4, 5f, 1.8f);
		b.ink(0xFBF6EE).limb(hx - 1, hy - 5, hx + 11, hy - 5.5f, 3.2f, 1.4f);
		b.ink(0x2A1810).dot(hx + 14, hy - 3.5f, 1.8f);
		b.ink(coat).tri(hx - 7, hy + 4, hx - 5, hy + 18, hx + 1, hy + 7).tri(hx, hy + 7, hx + 6, hy + 17, hx + 7, hy + 4);
		b.ink(0x4A2416).tri(hx - 5.4f, hy + 7, hx - 4.6f, hy + 14, hx - 1.6f, hy + 8);
		eye(b, hx + 3, hy + 1, 1.5f);
	}

	private static void wolf(Brush b, int f) {
		final int coat = 0x7C8494, dark = 0x59606F, light = 0xD6DBE4;
		leg(b, f, 0.5f, 38, 33, 10, 7, 2.3f, dark, 0x23262E);
		leg(b, f, 0.0f, 65, 33, 10, 7, 2.3f, dark, 0x23262E);
		b.ink(coat).limb(31, 40, 17, 34, 5.5f, 6.5f).limb(17, 34, 9, 22, 6.5f, 2.5f);
		b.ink(coat).oval(50, 40, 22, 11).dot(65, 43, 11.5f).dot(35, 39, 10);
		b.ink(light).limb(62, 34, 72, 44, 4.5f, 3f).oval(50, 33, 14, 3.5f);
		leg(b, f, 0.25f, 33, 34, 10, 7, 2.7f, coat, 0x23262E);
		leg(b, f, 0.75f, 62, 34, 10, 7, 2.7f, coat, 0x23262E);
		if (f == ACT) { // howling at the sky
			b.ink(coat).limb(68, 48, 76, 70, 8f, 6f).dot(76, 70, 7.5f).limb(76, 70, 83, 86, 5f, 2f);
			b.ink(light).limb(79, 69, 85, 82, 2.6f, 1.2f);
			b.ink(0x14141C).dot(83.5f, 87.5f, 1.8f);
			b.ink(coat).tri(70, 72, 62, 80, 73, 77);
			b.ink(0x14141C).limb(76.5f, 74, 79, 75.5f, 0.8f, 0.8f); // eyes shut
		} else {
			b.ink(coat).limb(67, 46, 77, 58, 8f, 6.5f).dot(78, 59, 8f).limb(79, 58, 92, 53, 5f, 2.2f);
			b.ink(light).limb(78, 53, 90, 50.5f, 3f, 1.5f);
			b.ink(0x14141C).dot(93, 53.5f, 1.9f);
			b.ink(coat).tri(71, 63, 72, 77, 78, 66).tri(77, 66, 83, 76, 85, 63);
			eye(b, 81.5f, 60.5f, 1.5f);
		}
	}

	private static void goat(Brush b, int f) {
		final int coat = 0xC9C4BC, dark = 0xA19A90;
		leg(b, f, 0.5f, 39, 34, 7, 6, 2.5f, dark, 0x3A332E);
		leg(b, f, 0.0f, 64, 34, 7, 6, 2.5f, dark, 0x3A332E);
		b.ink(coat).oval(50, 42, 22, 13).dot(63, 43, 12).dot(36, 41, 11);
		for (int i = 0; i < 8; i++) // shaggy fringe
			b.limb(32 + i * 5, 35, 31 + i * 5, 28, 2.4f, 0.6f);
		b.limb(28, 48, 22, 55, 3f, 1.5f);
		leg(b, f, 0.25f, 34, 35, 7, 6, 2.9f, coat, 0x3A332E);
		leg(b, f, 0.75f, 60, 35, 7, 6, 2.9f, coat, 0x3A332E);
		final boolean graze = f == ACT;
		final float hx = graze ? 82 : 75, hy = graze ? 24 : 64;
		b.ink(coat).limb(64, 47, hx, hy, 8.5f, 5.5f).dot(hx, hy, 7f).limb(hx, hy, hx + 11, hy - 6, 5.2f, 3.2f);
		b.ink(0x6B625A).dot(hx + 12, hy - 5.5f, 1.8f);
		b.ink(0xEDEAE4).limb(hx + 5, hy - 8, hx + 3, hy - 17, 2f, 0.5f); // beard
		b.ink(0x5E564E).limb(hx - 1, hy + 5, hx - 8, hy + 17, 2.4f, 1.8f).limb(hx - 8, hy + 17, hx - 19, hy + 17, 1.8f, 1.2f)
				.limb(hx - 19, hy + 17, hx - 23, hy + 9, 1.2f, 0.6f);
		b.ink(dark).limb(hx - 3, hy + 2, hx - 12, hy + 3, 2.4f, 1f);
		eye(b, hx + 3, hy + 1.5f, 1.4f);
	}

	private static void dog(Brush b, int f) {
		final int coat = 0xD89448, dark = 0xB27334, white = 0xFBF4E8;
		leg(b, f, 0.5f, 40, 27, 11, 8, 2.4f, dark, 0x5A3A1E);
		leg(b, f, 0.0f, 62, 27, 11, 8, 2.4f, dark, 0x5A3A1E);
		final float wag = 4f + 4f * wave(f * 3);
		b.ink(coat).limb(32, 38, 20 + wag * 0.4f, 52 + wag * 0.4f, 4f, 2.5f);
		b.ink(white).dot(20 + wag * 0.4f, 53 + wag * 0.4f, 3f);
		b.ink(coat).oval(49, 34, 19, 10.5f).dot(61, 36, 10.5f);
		b.ink(white).limb(60, 29, 68, 39, 5f, 4f);
		leg(b, f, 0.25f, 36, 28, 11, 8, 2.8f, coat, white);
		leg(b, f, 0.75f, 58, 28, 11, 8, 2.8f, coat, white);
		b.ink(0xD8433B).limb(63, 44, 73, 41, 2.4f, 2.4f); // red collar
		b.ink(0xF2C14E).dot(71, 38, 2f);
		b.ink(coat).limb(65, 41, 73, 52, 7f, 7f).dot(74, 54, 10).limb(76, 52, 87, 50, 6f, 4.4f);
		b.ink(white).limb(76, 49, 85, 47, 4f, 3f);
		b.ink(0x1E1410).dot(90.5f, 52, 2.4f);
		b.ink(0xE8737C).limb(83, 45, 85, 39 + (f % 2), 2f, 1.8f); // tongue
		b.ink(dark).limb(69, 62, 62, 48, 4.5f, 2.4f);
		eye(b, 77.5f, 57, 1.9f);
	}

	private static void sheep(Brush b, int f) {
		leg(b, f, 0.5f, 39, 28, 5, 4, 2.1f, 0x3C3A46, 0x23222A);
		leg(b, f, 0.0f, 61, 28, 5, 4, 2.1f, 0x3C3A46, 0x23222A);
		leg(b, f, 0.25f, 35, 28, 5, 4, 2.3f, 0x4A4856, 0x23222A);
		leg(b, f, 0.75f, 57, 28, 5, 4, 2.3f, 0x4A4856, 0x23222A);
		b.ink(0xDCE0EA).oval(48, 40, 23, 15);
		for (int i = 0; i < 11; i++) { // curls of wool
			final double a = i * 2 * Math.PI / 11;
			b.ink(0xF6F4F0).dot(48 + 20 * (float) Math.cos(a), 42 + 12 * (float) Math.sin(a), 7.2f);
		}
		b.oval(48, 42, 21, 13);
		final boolean graze = f == ACT;
		final float hx = graze ? 78 : 74, hy = graze ? 24 : 50;
		b.ink(0x4A4856).limb(hx - 3, hy + 3, hx + 6, hy - 7, 7f, 5f);
		b.limb(hx - 4, hy + 5, hx - 12, hy + 2, 2.6f, 1.2f);
		b.ink(0xF6F4F0).dot(hx - 3, hy + 9, 5f).dot(hx + 2, hy + 8, 4f);
		eye(b, hx + 2, hy, 1.7f);
	}

	private static void bear(Brush b, int f, int coat, int dark, int muzzle) {
		if (f == ACT) { // up on its hind legs, waving
			b.ink(dark).limb(42, 28, 38, 5, 8f, 5f).limb(58, 28, 62, 5, 8f, 5f);
			b.ink(coat).oval(50, 45, 18, 24).limb(60, 56, 78, 72, 7f, 5f).limb(40, 54, 26, 40, 7f, 5f);
			b.dot(52, 76, 13).dot(42, 87, 5).dot(62, 87, 5);
			b.ink(muzzle).oval(55, 72, 8, 6).dot(42, 87, 2.4f).dot(62, 87, 2.4f).dot(79, 73, 2.6f);
			b.ink(0x14141C).dot(57, 75, 3f);
			eye(b, 48, 80, 1.7f);
			eye(b, 60, 80, 1.7f);
			return;
		}
		leg(b, f, 0.5f, 38, 33, 7, 5, 4.4f, dark, 0x2C2420);
		leg(b, f, 0.0f, 65, 33, 7, 5, 4.4f, dark, 0x2C2420);
		b.ink(coat).oval(48, 43, 28, 19).dot(63, 46, 17).dot(32, 41, 15).dot(21, 46, 3.5f);
		leg(b, f, 0.25f, 31, 34, 7, 5, 5.2f, coat, 0x2C2420);
		leg(b, f, 0.75f, 59, 34, 7, 5, 5.2f, coat, 0x2C2420);
		b.ink(coat).limb(65, 49, 79, 47, 13f, 11f).dot(78, 58, 4.4f).dot(88, 56, 3.6f);
		b.ink(muzzle).oval(89, 41, 8, 6).dot(78, 58, 2f);
		b.ink(0x14141C).dot(96, 43, 3f);
		eye(b, 84, 50, 1.6f);
	}

	private static void hare(Brush b, int f) {
		final int coat = 0xF4F6FB, shade = 0xCDD6E8;
		if (f < STAND) { // a bounding leap: crouch, stretch, flight, land
			final float rise = Math.max(0f, 16f * (float) Math.sin(Math.PI * f / STEPS));
			final float reach = (float) Math.sin(Math.PI * f / STEPS);
			b.ink(shade).limb(30, 22 + rise, 30 - 20 * reach, 5 + rise, 6f, 3f);
			b.limb(66, 22 + rise, 66 + 18 * reach, 5 + rise * 0.7f, 4f, 2.4f);
			b.ink(coat).limb(34, 27 + rise, 62, 32 + rise, 15f, 11f).dot(19, 30 + rise, 6);
			b.limb(35, 22 + rise, 40 - 22 * reach, 4 + rise, 6.5f, 3f);
			b.limb(62, 26 + rise, 70 + 16 * reach, 4 + rise * 0.6f, 4.5f, 2.6f);
			b.limb(70, 36 + rise, 76, 44 + rise, 10f, 10f);
			b.limb(72, 52 + rise, 54, 66 + rise, 4f, 2f).limb(77, 53 + rise, 64, 72 + rise, 4f, 2f);
			b.ink(0xF0A7B4).limb(70, 54 + rise, 57, 64 + rise, 1.6f, 0.8f);
			eye(b, 80, 46 + rise, 2.2f);
			b.ink(0xF08A98).dot(86, 42 + rise, 1.6f);
			return;
		}
		final boolean nibble = f == ACT;
		b.ink(shade).oval(46, 8, 24, 7);
		b.ink(coat).oval(44, 24, 22, 20).dot(20, 20, 7).limb(56, 24, 62, 8, 9f, 4f);
		b.ink(shade).limb(30, 6, 50, 5, 5f, 4.5f);
		final float hx = nibble ? 74 : 66, hy = nibble ? 24 : 48;
		b.ink(coat).limb(54, 32, hx, hy, 12f, 10f).dot(hx, hy, 13);
		b.limb(hx - 4, hy + 10, hx - (nibble ? 22 : 10), hy + (nibble ? 24 : 38), 4.6f, 2.4f);
		b.limb(hx + 3, hy + 10, hx - (nibble ? 8 : 0), hy + (nibble ? 34 : 40), 4.6f, 2.4f);
		b.ink(0xF0A7B4).limb(hx + 2.4f, hy + 14, hx - (nibble ? 5 : 0.5f), hy + (nibble ? 29 : 35), 1.8f, 0.8f);
		eye(b, hx + 5, hy + 3, 2.4f);
		b.ink(0xF08A98).dot(hx + 12.5f, hy - 2, 1.8f);
	}

	private static void penguin(Brush b, int f) {
		if (f == ACT) { // tobogganing on its belly
			b.ink(0x1F2A44).oval(48, 22, 34, 16).dot(76, 32, 14);
			b.ink(0xFBFCFF).oval(50, 15, 30, 9);
			b.ink(0x1F2A44).limb(42, 28, 20, 40, 5f, 1.8f);
			b.ink(0xF4A12E).tri(87, 34, 99, 30, 86, 27).limb(16, 16, 4, 20, 3f, 2f);
			b.ink(0xFFFFFF).dot(80, 36, 4f);
			eye(b, 81, 36, 2.2f);
			return;
		}
		final float tilt = f < STAND ? 4f * wave(f) : 0f;
		b.ink(0xF4A12E).oval(40 - tilt, 4 + Math.max(0f, 3f * wave(f + 2)), 9, 4)
				.oval(62 - tilt, 4 + Math.max(0f, -3f * wave(f + 2)), 9, 4);
		b.ink(0x1F2A44).limb(50, 28, 50 + tilt, 56, 22f, 17f).dot(52 + tilt * 1.4f, 70, 17);
		b.limb(34 + tilt, 50, 20 + tilt, 24 + tilt, 5f, 2f).limb(68 + tilt, 50, 80 + tilt, 26 - tilt, 5f, 2f);
		b.ink(0xFBFCFF).oval(53 + tilt * 0.5f, 31, 16, 24).dot(59 + tilt * 1.4f, 68, 9);
		b.ink(0xF7C544).dot(55 + tilt, 54, 4.5f);
		b.ink(0xF4A12E).tri(66 + tilt * 1.4f, 72, 82 + tilt * 1.4f, 67, 66 + tilt * 1.4f, 63);
		eye(b, 61 + tilt * 1.4f, 73, 2.4f);
	}

	private static void bird(Brush b, int f) {
		final int coat = 0x2E3A55;
		b.ink(coat).oval(50, 34, 24, 15).dot(70, 46, 12).limb(30, 36, 8, 44, 8f, 2f);
		b.ink(0xE86A4A).oval(58, 30, 13, 9);
		b.ink(0xF4A12E).tri(80, 49, 95, 45, 80, 41);
		eye(b, 73, 49, 2.6f);
		if (f >= STAND) {
			b.ink(0x1E2740).limb(58, 40, 28, 30, 8f, 2f);
			final float peck = f == ACT ? 4f : 0f;
			b.ink(0xF4A12E).limb(48, 22 - peck, 46, 3, 1.6f, 1.6f).limb(60, 22 - peck, 62, 3, 1.6f, 1.6f);
		} else {
			final float tip = 49f + 41f * (float) Math.cos(2 * Math.PI * f / STEPS);
			b.ink(0x1E2740).tri(36, 40, 64, 40, 34, tip).tri(34, tip, 20, (tip + 36f) / 2f, 40, 38);
		}
	}

	private static void skier(Brush b, int f) {
		final float bob = f < STAND ? 1.5f + 1.5f * wave(f * 2) : 0f, pole = f < STAND ? 8f * wave(f) : 0f;
		b.ink(0x1E2748).limb(46, 40 - bob, 34, 24, 6f, 5f).limb(34, 24, 38, 10, 5f, 4f);
		b.limb(52, 40 - bob, 66, 26, 6f, 5f).limb(66, 26, 62, 10, 5f, 4f);
		b.ink(0xD8433B).limb(10, 7, 78, 7, 2f, 2f).limb(78, 7, 90, 13, 2f, 1.4f);
		b.ink(0x2A2F3E).rect(32, 8, 12, 6).rect(56, 8, 12, 6);
		b.ink(0x2398B8).limb(49, 42 - bob, 61, 64 - bob, 10f, 11f);
		b.ink(0xD8433B).limb(58, 66 - bob, 34, 62 - bob + pole * 0.3f, 3.2f, 1.6f); // scarf
		b.ink(0xF0C09A).dot(67, 76 - bob, 9);
		b.ink(0xF2B632).dot(65, 81 - bob, 9.4f).rect(56, 77 - bob, 20, 4).dot(60, 91 - bob, 3.6f);
		b.ink(0x14141C).rect(68, 75 - bob, 9, 3.6f);
		b.ink(0x1B6F88).limb(60, 62 - bob, 76 + pole * 0.4f, 46, 4.4f, 3f);
		b.ink(0x4A5163).limb(76 + pole * 0.4f, 46, 82 - pole, 8, 0.9f, 0.9f).dot(82 - pole, 10, 2.2f);
	}

	private static void snowman(Brush b, int f) {
		final float wave = f == ACT ? 14f : f < STAND ? 2.5f + 2.5f * wave(f) : 0f;
		b.ink(0xD7E0F0).dot(50, 20, 22);
		b.ink(0xFBFDFF).dot(52, 22, 20).dot(50, 48, 15).dot(50, 70, 11.5f);
		b.ink(0x5A3A22).limb(38, 50, 18, 56, 1.8f, 1f).limb(18, 56, 12, 64, 1f, 0.6f);
		b.limb(62, 50, 80, 56 + wave, 1.8f, 1f).limb(80, 56 + wave, 88, 60 + wave, 1f, 0.6f);
		b.ink(0xD8433B).limb(41, 60, 60, 60, 3.6f, 3.6f).limb(58, 59, 66, 44, 3.4f, 2.8f);
		b.ink(0x23293F).rect(39, 79, 22, 3.4f).rect(43, 81, 14, 13);
		b.ink(0xD8433B).rect(43, 82, 14, 3);
		b.ink(0x14141C).dot(46, 73, 1.6f).dot(55, 73, 1.6f).dot(50, 52, 1.8f).dot(50, 45, 1.8f);
		b.ink(0xF08A2A).tri(51, 70, 51, 66, 67, 67);
		for (int i = 0; i < 5; i++)
			b.ink(0x14141C).dot(45 + i * 2.6f, 64 - (i == 2 ? 0.8f : 0f), 0.8f);
	}

	/** A villager facing right: digging snow, splitting wood, carrying something home, or a child with a snowball. */
	private static void person(Brush b, int kind, int f) {
		final int coat = kind == World.DIGGER ? 0xD2483C : kind == World.CHOPPER ? 0x2F7A58
				: kind == World.WALKER ? 0x7A5BB0 : 0xE9A52C;
		final int dark = 0x2E2B3A, skin = 0xE9B38F, wood = 0x7B4B2C;
		final boolean working = f < STEPS;
		final float cycle = working ? f / (float) STEPS : 0f;
		final float stride = kind == World.WALKER && working ? 9f * wave(f) : 0f;
		final float bend = kind == World.DIGGER && working ? Math.max(0f, 10f * wave(f)) : 0f;
		for (int side = -1; side <= 1; side += 2) { // legs and boots
			final float foot = 46 + side * 6 + side * stride;
			b.ink(side < 0 ? 0x24222E : dark).limb(47 + side * 2, 30, foot, 6, 4.4f, 3.6f);
			b.ink(0x4A3426).limb(foot - 1, 4, foot + 4, 3.5f, 3.4f, 2.8f);
		}
		final float nx = 47 + bend * 0.9f, ny = 55 - bend * 0.7f; // neck
		b.ink(coat).limb(47, 31, nx, ny, 9f, 8f);
		b.ink(0xFFFFFF, 0.25f).limb(51, 33, nx + 4, ny - 3, 1.6f, 1.6f);
		b.ink(skin).dot(nx + 2, ny + 11, 8f);
		b.ink(0x2A1A14).dot(nx + 5.6f, ny + 12, 1.1f);
		b.ink(coat).dot(nx + 0.5f, ny + 15, 7.2f).dot(nx + 0.5f, ny + 23, 2.4f); // woolly hat
		b.ink(0xF4F7FB).rect(nx - 7, ny + 13.5f, 15, 2.6f);
		b.ink(0xF4F7FB).limb(nx - 3, ny + 3, nx + 6, ny + 3, 2.4f, 2.4f); // scarf
		float hx, hy;
		if (f == ACT) { // an arm up to wave
			hx = nx + 13;
			hy = ny + 20;
		} else if (!working) {
			hx = nx + 7;
			hy = ny - 19;
		} else if (kind == World.CHOPPER) { // axe up over the head, then down into the block
			final float swing = cycle < 0.6f ? cycle / 0.6f : 1f - (cycle - 0.6f) / 0.25f;
			final float lift = Math.max(0f, Math.min(1f, swing));
			hx = nx + 16 - lift * 12;
			hy = ny - 17 + lift * 38;
		} else if (kind == World.DIGGER) {
			hx = nx + 15;
			hy = ny - 15 + Math.max(0f, -14f * wave(f));
		} else if (kind == World.CHILD) { // throwing
			hx = nx + 8 + 10 * wave(f);
			hy = ny + 4 + 14 * Math.max(0f, wave(f + 2));
		} else {
			hx = nx + 11 - stride * 0.4f;
			hy = ny - 15;
		}
		if (kind == World.CHOPPER) { // the block and the wood already split
			b.ink(wood).rect(70, 3, 14, 12);
			b.ink(0xD9AE7E).oval(77, 15, 7, 2);
			b.ink(wood).limb(86, 5, 97, 5, 3f, 3f).limb(87, 11, 96, 10, 3f, 3f);
			final float ax = hx - nx, ay = hy - (ny - 6), len = (float) Math.hypot(ax, ay);
			final float tx = hx + ax / len * 14, ty = hy + ay / len * 14;
			b.ink(0xA9774A).limb(hx, hy, tx, ty, 1.3f, 1.3f);
			b.ink(0xB9C2CC).limb(tx, ty, tx + ay / len * 7, ty - ax / len * 7, 3f, 2f);
		} else if (kind == World.DIGGER) { // shovel, with the snow it throws
			final float tx = hx + 14, ty = Math.max(4f, hy - 18);
			b.ink(0xA9774A).limb(hx - 5, hy + 5, tx, ty, 1.3f, 1.3f);
			b.ink(0x8C96A5).limb(tx, ty, tx + 7, ty - 1, 3.6f, 2.6f);
			b.ink(0xF4F7FB).oval(84, 4, 13, 6);
			if (working && wave(f) < -0.4f)
				b.dot(tx + 6, ty + 8, 3f).dot(tx + 12, ty + 12, 2f).dot(tx + 2, ty + 13, 1.6f);
		}
		b.ink(coat).limb(nx, ny - 4, (nx + hx) / 2f + 1, (ny - 4 + hy) / 2f, 4f, 3.2f)
				.limb((nx + hx) / 2f + 1, (ny - 4 + hy) / 2f, hx, hy, 3.2f, 2.6f);
		b.ink(dark).dot(hx, hy, 3f); // glove
		if (kind == World.WALKER && f != ACT) { // a parcel carried home
			b.ink(0xC99764).rect(hx - 5, hy - 12, 12, 10);
			b.ink(0xD2483C).rect(hx, hy - 12, 1.6f, 10).rect(hx - 5, hy - 8, 12, 1.4f);
		} else if (kind == World.CHILD) {
			b.ink(0xFBFDFF).dot(hx + 2, hy + 2, 3.2f);
			b.dot(76, 6, 7).dot(76, 16, 4.6f); // a very small snowman in the making
		}
	}

	/** Logs in a ring of stones, with flames that lick about and sparks that climb. */
	private static void campfire(Brush b, int f) {
		for (int i = 5; i >= 1; i--) // the warmth it throws round itself
			b.ink(0xFFB347, 0.055f).oval(50, 20, 12 + i * 7, 9 + i * 5);
		b.ink(0x4A3426).limb(26, 6, 70, 17, 5f, 4f).limb(74, 6, 30, 17, 5f, 4f);
		b.ink(0xC99764).dot(26, 6, 3.4f).dot(74, 6, 3.4f);
		final float a = wave(f), c = wave(f * 3 + 2);
		b.ink(0xF4641E).tri(32, 13, 68, 13, 50 + a * 6, 66 + c * 6).tri(30, 13, 50, 13, 34 - c * 3, 42 + a * 5)
				.tri(50, 13, 70, 13, 66 + a * 3, 45 - c * 5).oval(50, 18, 19, 10);
		b.ink(0xFFA726).tri(38, 13, 62, 13, 50 - c * 5, 50 + a * 6).oval(50, 17, 13, 8);
		b.ink(0xFFE27A).tri(43, 13, 57, 13, 50 + c * 3, 36 + a * 4).oval(50, 15, 8, 6);
		for (int i = 0; i < 4; i++) { // sparks
			final float t = (f / (float) STEPS + i * 0.27f) % 1f;
			b.ink(0xFFD166, 1f - t).dot(40 + i * 7 + wave(f + i * 2) * 4, 48 + t * 44, 1.2f);
		}
		for (int i = 0; i < 5; i++)
			b.ink(i % 2 == 0 ? 0x7E8591 : 0x5F6672).oval(26 + i * 12, 4, 7, 4.6f);
		b.ink(0xEEF2F8).oval(22, 2, 8, 2.4f).oval(80, 2, 8, 2.4f);
	}

	private static void flag(Brush b, int f) {
		b.ink(0x4D3426).limb(40, 2, 40, 86, 1.8f, 1.5f);
		b.ink(0xF2C14E).dot(40, 88, 3);
		final float flap = f < STAND ? 4f * wave(f) : 0f;
		b.ink(0xE0473F).quad(41, 84, 62, 82 + flap, 62, 62 + flap, 41, 62);
		b.tri(62, 82 + flap, 80, 70 - flap, 62, 62 + flap);
		b.ink(0xFFFFFF).dot(54, 72 + flap * 0.6f, 4);
		b.ink(0xF4F7FB).oval(40, 3, 12, 3);
	}

	private static void bridge(Brush b) {
		b.ink(0x6FA4D6).oval(50, 4, 46, 4);
		for (int x = 8; x <= 92; x += 2) {
			final float rise = 4f + 22f * (float) Math.sin(Math.PI * (x - 8) / 84f);
			b.ink(0x5C3A28).dot(x, rise, 3.2f);
			b.ink(0x7B4B2C).dot(x, rise + 15f, 1.4f);
			b.ink(0xF6F9FF).dot(x, rise + 2.8f, 1.5f).dot(x, rise + 16.2f, 0.9f);
			if ((x - 8) % 12 == 0)
				b.ink(0x5C3A28).limb(x, rise, x, rise + 15f, 1.2f, 1.2f);
		}
	}
}
