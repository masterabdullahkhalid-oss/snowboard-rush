package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;

import ardash.lato.actors3.BouncePad;
import ardash.lato.actors3.Rail;

/**
 * C12: Ski-jump ramp — a classic kicker: gentle inrun, steep uphill launch lip,
 * then open air. A bounce pad sits at the kicker base; a grind rail runs along
 * the inrun so the rider can combo into the jump.
 *
 * Layout (all relative):
 *   0 → 15m  : gentle flat inrun  (Interpolation.linear)
 *  15 → 25m  : steep upward kicker (+8 m height, pow2In)
 *  25 → 40m  : open air landing zone (down −4 m, smooth)
 */
public class SkiJumpRamp extends Section {

	public SkiJumpRamp() {
		// inrun — slight drop to build speed
		add(new Vector2(0, 0),  new Vector2(15, -1f), Interpolation.linear);
		// kicker — steep upward launch lip
		add(new Vector2(15, -1f), new Vector2(25, 7f), Interpolation.pow2In);
		// landing bowl — curves down gently
		add(new Vector2(25, 7f), new Vector2(45, 0f), Interpolation.smooth);

		// grind rail along the inrun
		Rail rail = new Rail(10f);
		rail.setPosition(2f, 0.3f);
		addSurroundingItem(rail);

		// bounce pad at the kicker base
		BouncePad pad = new BouncePad();
		pad.setPosition(13f, -1f + BouncePad.HEIGHT * 0.5f);
		addSurroundingItem(pad);
	}
}
