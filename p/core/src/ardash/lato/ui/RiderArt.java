package ardash.lato.ui;

/**
 * The snowboarder, painted limb by limb: board with bindings, legs with knees, jacket with its light and shade,
 * swinging arms, a face with goggles under a helmet. Faces right; the foot of the picture is the snow.
 */
final class RiderArt {

	static final int RIDE = 0, JUMP = 1, DUCK = 2, CRASH_ASS = 3, CRASH_NOSE = 4,
			GRIND = 5, GRAB_NOSE = 6, GRAB_INDY = 7, GRAB_METHOD = 8,
			VICTORY = 9; // G10: arms raised, used on results card for high-grade runs

	private static final int LINE = 0x141019, PANTS = 0x2E2B3A, PANTS_LIGHT = 0x45415A, BOOT = 0x6B4A33,
			SKIN = 0xE9B38F, GLOVE = 0x23222C;

	private final Brush b;
	private final int jacket, shade, board;

	private RiderArt(Brush b, int jacket, int shade, int board) {
		this.b = b;
		this.jacket = jacket;
		this.shade = shade;
		this.board = board;
	}

	/** A limb with a dark rim, so the rider stays crisp against snow and sky. */
	private void limb(float x1, float y1, float x2, float y2, float r1, float r2, int colour) {
		b.ink(LINE).limb(x1, y1, x2, y2, r1 + 1.1f, r2 + 1.1f);
		b.ink(colour).limb(x1, y1, x2, y2, r1, r2);
	}

	/** The board from tail to nose, with its curled tips and the two bindings. */
	private void deck(float x1, float y1, float x2, float y2) {
		final float dx = x2 - x1, dy = y2 - y1, len = (float) Math.hypot(dx, dy), ux = dx / len, uy = dy / len;
		final float nx = -uy, ny = ux;
		limb(x1, y1, x2, y2, 2.2f, 2.2f, board);
		limb(x1, y1, x1 - ux * 6 + nx * 3.4f, y1 - uy * 6 + ny * 3.4f, 2.2f, 1.2f, board);
		limb(x2, y2, x2 + ux * 6 + nx * 3.4f, y2 + uy * 6 + ny * 3.4f, 2.2f, 1.2f, board);
		b.ink(0xFFFFFF, 0.55f).limb(x1 + nx, y1 + ny, x2 + nx, y2 + ny, 0.5f, 0.5f);
		for (float t = 0.24f; t < 0.8f; t += 0.52f) {
			final float cx = x1 + dx * t + nx * 2.6f, cy = y1 + dy * t + ny * 2.6f;
			b.ink(LINE).limb(cx - ux * 4, cy - uy * 4, cx + ux * 4, cy + uy * 4, 1.6f, 1.6f);
		}
	}

	private void leg(float hx, float hy, float kx, float ky, float fx, float fy, int colour) {
		limb(hx, hy, kx, ky, 6.2f, 4.8f, colour);
		limb(kx, ky, fx, fy + 4, 4.8f, 4f, colour);
		limb(fx - 1, fy + 3, fx + 4, fy + 1.5f, 3.8f, 3f, BOOT);
		b.ink(0xD9C8A8).limb(fx - 3, fy + 6, fx + 2, fy + 6.5f, 0.8f, 0.8f);
	}

	private void arm(float sx, float sy, float ex, float ey, float hx, float hy, int colour) {
		limb(sx, sy, ex, ey, 4.4f, 3.4f, colour);
		limb(ex, ey, hx, hy, 3.4f, 2.8f, colour);
		limb(hx, hy, hx + (hx - ex) * 0.16f, hy + (hy - ey) * 0.16f, 3f, 2.4f, GLOVE);
	}

	private void torso(float hx, float hy, float nx, float ny) {
		limb(hx, hy, nx, ny, 7.4f, 8.6f, jacket);
		b.ink(shade).limb(hx - 3.5f, hy, nx - 4.5f, ny - 3, 3f, 3.6f); // the back is in shade
		b.ink(0xFFFFFF, 0.28f).limb(hx + 3.5f, hy + 4, nx + 4.5f, ny - 3, 1.4f, 1.8f);
		b.ink(LINE, 0.8f).limb(hx + 1, hy + 3, nx + 2, ny - 1, 0.5f, 0.5f); // zip
		b.ink(LINE).limb(hx - 7, hy + 1.5f, hx + 7, hy - 0.5f, 2.2f, 2.2f); // belt
		b.ink(0xE8B949).dot(hx + 2, hy + 0.2f, 1.2f);
	}

	private void head(float x, float y) {
		limb(x - 3, y - 7, x - 1, y - 4, 4f, 4f, shade); // collar
		b.ink(LINE).dot(x, y, 9.1f);
		b.ink(SKIN).dot(x, y, 8f);
		b.ink(SKIN).dot(x + 7.4f, y - 2.4f, 1.9f); // nose
		b.ink(jacket).dot(x - 1.4f, y + 2.8f, 7.8f); // helmet
		b.rect(x - 9.2f, y - 1.5f, 8f, 5f);
		b.ink(shade).limb(x - 8, y + 0.5f, x - 6, y - 4, 2.2f, 1.8f);
		b.ink(0xFFFFFF, 0.35f).limb(x - 5, y + 7.6f, x + 1, y + 8.6f, 1f, 1f);
		b.ink(LINE).limb(x - 8, y + 1.4f, x + 7, y + 1.4f, 1.5f, 1.5f); // strap
		b.ink(LINE).limb(x + 2.6f, y + 1f, x + 8f, y + 0.6f, 3.1f, 2.8f); // goggles
		b.ink(0x59D4F2).limb(x + 3f, y + 1f, x + 7.6f, y + 0.6f, 2.1f, 1.9f);
		b.ink(0xFFFFFF, 0.9f).dot(x + 4f, y + 2f, 0.8f);
		b.ink(0xC4745C).limb(x + 3.4f, y - 5f, x + 6f, y - 4.8f, 0.5f, 0.5f); // mouth
	}

	/** F8: scarf tail — length 0 (none) to 1 (max), drawn behind the rider's head. */
	private void scarf(float len) {
		if (len <= 0f) return;
		final float sx = 46f, sy = 70f; // base at collar, behind rider
		final float tail = 10f + len * 55f; // 10 px at min, 65 px at max combo
		b.ink(0xE83030, 0.9f).limb(sx, sy, sx - tail, sy + tail * 0.3f, 2.4f, 1.2f);
		b.ink(0xFF6060, 0.5f).limb(sx - tail * 0.5f, sy + tail * 0.15f, sx - tail, sy + tail * 0.3f, 1.4f, 0.8f);
	}

	/**
	 * @param pose which of the five
	 * @param sway -1..1, the little give of knees and arms while riding
	 */
	static void paint(Brush brush, int pose, float sway, int jacket, int shade, int board) {
		final RiderArt a = new RiderArt(brush, jacket, shade, board);
		final float s = sway;
		if (pose == RIDE) {
			a.arm(48, 58, 36, 52 + s, 24, 56 + s * 4, shade);
			a.deck(16, 5, 80, 5);
			a.leg(42, 32 + s, 29, 23 + s * 0.5f, 33, 8, PANTS);
			a.leg(50, 32 + s, 68, 25 + s * 0.5f, 62, 8, PANTS_LIGHT);
			a.torso(46, 33 + s * 1.6f, 53, 58 + s * 1.2f);
			a.head(57, 72 + s * 1.2f);
			a.arm(55, 57 + s, 69, 47 + s, 82, 51 - s * 4, jacket);
		} else if (pose == JUMP) {
			a.arm(49, 62, 34, 66, 20, 76, shade);
			a.deck(18, 9, 80, 13);
			a.leg(44, 38, 28, 33, 34, 13, PANTS);
			a.leg(52, 38, 71, 34, 63, 15, PANTS_LIGHT);
			a.torso(48, 39, 53, 63);
			a.head(56, 77);
			a.arm(55, 61, 70, 62, 83, 73, jacket);
		} else if (pose == DUCK) {
			a.arm(50, 39, 36, 30, 22, 30, shade);
			a.deck(16, 5, 80, 5);
			a.leg(40, 19, 25, 18, 33, 8, PANTS);
			a.leg(47, 19, 70, 21, 62, 8, PANTS_LIGHT);
			a.torso(43, 20, 55, 39);
			a.head(63, 50);
			a.arm(57, 38, 70, 28, 84, 31, jacket);
		} else if (pose == CRASH_ASS) { // sitting in the snow, knees up, the board out in front
			a.arm(36, 34, 28, 22, 22, 9, shade);
			a.deck(60, 6, 86, 14);
			a.leg(40, 13, 56, 32, 66, 9, PANTS);
			a.leg(45, 13, 66, 28, 80, 13, PANTS_LIGHT);
			a.torso(39, 14, 39, 39);
			a.head(41, 53);
			a.arm(41, 37, 54, 28, 64, 31, jacket);
		} else if (pose == CRASH_NOSE) { // over the nose
			a.arm(62, 22, 72, 36, 84, 42, shade);
			a.deck(8, 34, 36, 62);
			a.leg(42, 28, 26, 34, 16, 41, PANTS);
			a.leg(46, 30, 40, 48, 28, 51, PANTS_LIGHT);
			a.torso(45, 29, 66, 19);
			a.head(80, 14);
			a.arm(64, 18, 54, 8, 44, 5, jacket);
		} else if (pose == GRIND) { // F1: low crouch, arms wide for rail balance; sway = weight shift
			a.arm(45, 48 + s * 1.8f, 28, 44 + s, 14, 50 + s * 2f, shade);
			a.deck(16, 5, 80, 5);
			a.leg(40, 20 + s * 0.8f, 24, 16 + s * 0.4f, 32, 6, PANTS);
			a.leg(47, 20 + s * 0.8f, 68, 18 + s * 0.4f, 60, 6, PANTS_LIGHT);
			a.torso(42, 21 + s * 1.2f, 52, 42 + s);
			a.head(60, 54 + s * 1.2f);
			a.arm(54, 41 + s, 70, 36 + s, 86, 42 - s * 2f, jacket);
		} else if (pose == GRAB_NOSE) { // F1: front hand reaches to nose; sway = mid-air bob
			a.arm(46, 56 + s, 32, 50 + s * 0.5f, 18, 54 + s, shade);
			a.deck(18, 10, 80, 13);
			a.leg(44, 36 + s * 0.5f, 28, 31, 32, 10, PANTS);
			a.leg(52, 36 + s * 0.5f, 70, 32, 61, 12, PANTS_LIGHT);
			a.torso(48, 37 + s * 0.8f, 53, 61 + s * 0.6f);
			a.head(56, 75 + s);
			a.arm(55, 59 + s * 0.6f, 72, 50 + s * 0.4f, 84, 36, jacket);
		} else if (pose == GRAB_INDY) { // F1: front hand grabs toeside rail; sway = mid-air bob
			a.arm(46, 58 + s, 30, 52 + s * 0.5f, 16, 56 + s, shade);
			a.deck(18, 10, 80, 13);
			a.leg(44, 36 + s * 0.5f, 28, 31, 32, 10, PANTS);
			a.leg(52, 36 + s * 0.5f, 70, 32, 61, 12, PANTS_LIGHT);
			a.torso(48, 37 + s * 0.8f, 53, 61 + s * 0.6f);
			a.head(56, 75 + s);
			a.arm(55, 59 + s * 0.6f, 68, 40, 72, 22, jacket);
		} else if (pose == VICTORY) { // G10: arms raised; sway = triumphant wave
			a.arm(46, 56 + s * 2f, 32, 70 + s * 2.5f, 22, 84 + s * 3f, shade);
			a.deck(16, 5, 80, 5);
			a.leg(42, 32 + s * 0.5f, 29, 23 + s * 0.3f, 33, 8, PANTS);
			a.leg(50, 32 + s * 0.5f, 68, 25 + s * 0.3f, 62, 8, PANTS_LIGHT);
			a.torso(46, 33 + s * 0.8f, 53, 58 + s * 0.6f);
			a.head(57, 72 + s * 0.8f);
			a.arm(55, 57 + s * 2f, 70, 72 + s * 2.5f, 83, 86 + s * 3f, jacket);
		} else { // GRAB_METHOD: F1: back hand reaches to heelside tail; sway = mid-air bob
			a.arm(46, 58 + s, 32, 52 + s * 0.5f, 18, 42 + s, shade);
			a.deck(18, 10, 80, 13);
			a.leg(44, 36 + s * 0.5f, 28, 31, 32, 10, PANTS);
			a.leg(52, 36 + s * 0.5f, 70, 32, 61, 12, PANTS_LIGHT);
			a.torso(48, 37 + s * 0.8f, 53, 61 + s * 0.6f);
			a.head(56, 75 + s);
			a.arm(55, 59 + s * 0.6f, 69, 54 + s * 0.4f, 82, 65, jacket);
		}
	}
}
