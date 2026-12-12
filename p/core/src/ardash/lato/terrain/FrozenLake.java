package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ardash.gdx.scenes.scene3d.Actor3D.Tag;
import ardash.lato.actors3.Spruce;

/**
 * A long nearly-flat frozen lake: easy speed-builder, dense coins, calm after chaos.
 */
public class FrozenLake extends Section {

	static final float FLAT_LENGTH = 90f;

	public FrozenLake() {
		// gentle slope in
		final float startDrop = MathUtils.random(1f, 2.5f);
		add(new Vector2(0, 0), new Vector2(10f, -startDrop), Interpolation.pow2);
		// the flat lake surface with the tiniest tilt so the performer keeps rolling
		add(new Vector2(10f + FLAT_LENGTH, -startDrop - MathUtils.random(0.5f, 1.5f)), Interpolation.linear);
		// slope out
		add(new Vector2(10f + FLAT_LENGTH + 15f, -startDrop - 4f), Interpolation.pow2In);

		// two spruce framing the lake edge
		Spruce t1 = new Spruce();
		t1.translate(12f, 0, -3f);
		t1.setTag(Tag.BACK);
		surroundingItems.add(t1);
		Spruce t2 = new Spruce();
		t2.translate(FLAT_LENGTH * 0.5f, 0, 2f);
		t2.setTag(Tag.FRONT);
		surroundingItems.add(t2);
		Spruce t3 = new Spruce();
		t3.translate(FLAT_LENGTH - 10f, 0, -2f);
		t3.setTag(Tag.BACK);
		surroundingItems.add(t3);
	}
}
