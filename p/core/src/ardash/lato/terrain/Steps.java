package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ardash.gdx.scenes.scene3d.Actor3D.Tag;
import ardash.lato.actors3.Spruce;

/**
 * Staircase terrain: 3 flat platforms descending. Jump between steps for air time.
 */
public class Steps extends Section {

	static final float STEP_FLAT   = 18f;
	static final float STEP_DROP   = 5f;
	static final float EDGE_SPAN   = 4f;

	public Steps() {
		final int numSteps = MathUtils.random(2, 3);
		Vector2 cursor = new Vector2(0, 0);
		// short approach
		add(cursor, new Vector2(8f, -1.5f), Interpolation.pow2);
		cursor.set(8f, -1.5f);
		for (int i = 0; i < numSteps; i++) {
			// flat step
			final Vector2 flatEnd = new Vector2(cursor.x + STEP_FLAT, cursor.y);
			add(flatEnd, Interpolation.linear);
			// sharp drop to next step
			final float drop = MathUtils.random(STEP_DROP * 0.8f, STEP_DROP * 1.2f);
			final Vector2 dropEnd = new Vector2(flatEnd.x + EDGE_SPAN, flatEnd.y - drop);
			add(dropEnd, Interpolation.pow2In);
			cursor.set(dropEnd);
		}
		// runout
		add(new Vector2(cursor.x + 12f, cursor.y - 1f), Interpolation.pow2Out);

		Spruce t = new Spruce();
		t.translate(2f, -1, -2f);
		t.setTag(Tag.BACK);
		surroundingItems.add(t);
	}
}
