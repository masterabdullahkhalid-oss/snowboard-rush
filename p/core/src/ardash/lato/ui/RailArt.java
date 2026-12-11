package ardash.lato.ui;

import com.badlogic.gdx.graphics.Texture;

/**
 * The look of a grind rail, painted in code: a steel beam seen edge-on - dark underside shading up to a bright
 * top line, so the thin bar reads as a rounded rail catching the light. One shared texture, stretched along the
 * rail's length and across its thickness.
 */
public final class RailArt {

	private static Texture tex;

	private RailArt() {
	}

	public static Texture texture() {
		if (tex == null) {
			final Brush b = new Brush(128);
			b.ink(0x1e2630).rect(0, 0, 100, 20); // dark underside
			b.ink(0x33404f).rect(0, 17, 100, 34); // lower body
			b.ink(0x47566a).rect(0, 48, 100, 28); // upper body
			b.ink(0x74859a).rect(0, 73, 100, 16); // shoulder catching light
			b.ink(0xcedbe9).rect(0, 88, 100, 10); // bright top line
			tex = b.finish();
		}
		return tex;
	}

	public static void disposeShared() {
		if (tex != null) {
			tex.dispose();
			tex = null;
		}
	}
}
