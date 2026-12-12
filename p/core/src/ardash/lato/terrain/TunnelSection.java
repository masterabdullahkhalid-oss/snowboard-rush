package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ardash.lato.actors3.Spruce;
import ardash.gdx.scenes.scene3d.Actor3D.Tag;

/**
 * T5: Tunnel / snow bridge — a short dark section under a natural snow arch. The terrain is flat
 * (the arch is cosmetic, drawn by WorldOverlay when this section is active). Two spruce pillars
 * flank the mouth; inside it is pitch-black + a speed boost from the enclosed angle.
 *
 * Visual implementation: GameScreen/WorldOverlay darkens the screen and adds a vignette while
 * {@link #isActive()} returns true (wired in a later pass); the section geometry is simply a
 * compressed flat.
 */
public class TunnelSection extends Section {

	/** How far the tunnel spans — drives the vignette fade in GameScreen. */
	public static final float LENGTH = 40f;

	public TunnelSection() {
		final float entry = MathUtils.random(1f, 2f);
		// slight drop into the tunnel mouth
		add(new Vector2(0, 0), new Vector2(8f, -entry), Interpolation.pow2);
		// compressed flat — the arch forces a slight forward lean (cosmetic)
		add(new Vector2(8f + LENGTH, -entry - 1f), Interpolation.linear);
		// exit ramp
		add(new Vector2(8f + LENGTH + 10f, -entry - 3f), Interpolation.pow2In);

		// mouth pillars (spruce stand-ins until tunnel-arch art is ready)
		Spruce left = new Spruce();
		left.translate(6f, 0f, -1.5f);
		left.setTag(Tag.FRONT);
		surroundingItems.add(left);
		Spruce right = new Spruce();
		right.translate(6f, 0f, 1.5f);
		right.setTag(Tag.FRONT);
		surroundingItems.add(right);
	}
}
