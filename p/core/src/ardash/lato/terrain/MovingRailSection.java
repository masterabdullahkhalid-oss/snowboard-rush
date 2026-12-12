package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;

import ardash.lato.actors3.MovingRail;
import ardash.lato.actors3.Trampoline;

/**
 * C11/C13 combo section: a trampoline launch into a moving rail. The rider
 * must time the bounce and the oscillating rail to chain a trick.
 */
public class MovingRailSection extends Section {

	public MovingRailSection() {
		// flat approach
		add(new Vector2(0, 0), new Vector2(20f, -1f), Interpolation.linear);
		// mild downhill after the rail
		add(new Vector2(20f + 35f, -4f), Interpolation.pow2In);
		// landing runout
		add(new Vector2(20f + 60f, -6f), Interpolation.smooth);

		// trampoline launcher at the start (C13)
		Trampoline tramp = new Trampoline();
		tramp.setPosition(5f, -1f + 0.05f);
		addSurroundingItem(tramp);

		// moving rail in mid-air zone (C11)
		MovingRail rail = new MovingRail(12f);
		rail.setPosition(14f, 1.8f); // elevated — rider must time the bounce to reach it
		addSurroundingItem(rail);
	}
}
