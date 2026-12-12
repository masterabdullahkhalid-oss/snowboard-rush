package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ardash.lato.actors3.Spruce;
import ardash.gdx.scenes.scene3d.Actor3D.Tag;

/**
 * T4: Avalanche chute — a wide, fast downhill that the Events.AVALANCHE weather event dresses up with
 * a wall of snow rolling down. Terrain-wise it is simply a steep open corridor: very fast, sparse
 * obstacles (the visual drama is all in WorldOverlay).  Spruces lean to one side as if swept.
 */
public class AvalancheSection extends Section {

	public AvalancheSection() {
		final float drop = MathUtils.random(12f, 20f);
		final float len  = MathUtils.random(60f, 90f);
		// steep entry
		add(new Vector2(0, 0), new Vector2(10f, -4f), Interpolation.pow2In);
		// the chute body
		add(new Vector2(10f + len, -drop), Interpolation.linear);
		// runout flattens gently
		add(new Vector2(10f + len + 20f, -drop - 2f), Interpolation.smooth);

		// a few spruces swept to one side — sparse on purpose (open chute feel)
		for (int i = 0; i < 3; i++) {
			final Spruce s = new Spruce();
			s.translate(15f + i * (len / 3f), 0f, MathUtils.randomBoolean() ? -4f : -6f);
			s.setTag(Tag.BACK);
			surroundingItems.add(s);
		}
	}
}
