package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ardash.gdx.scenes.scene3d.Actor3D.Tag;
import ardash.lato.actors3.Spruce;

/**
 * Three smooth rolling humps — good for quick air and grab tricks.
 */
public class Roller extends Section {

	static final float HUMP_DROP  = 4f;  // vertical drop per hump
	static final float HUMP_SPAN  = 20f; // horizontal span per hump

	public Roller() {
		final int humps = MathUtils.random(2, 3);
		Vector2 cursor = new Vector2(0, 0);
		for (int i = 0; i < humps; i++) {
			final Vector2 bottom = new Vector2(cursor.x + HUMP_SPAN * 0.5f,
					cursor.y - MathUtils.random(HUMP_DROP * 0.7f, HUMP_DROP));
			final Vector2 next   = new Vector2(cursor.x + HUMP_SPAN, cursor.y - MathUtils.random(1f, 2f));
			add(new Vector2(cursor), bottom, Interpolation.pow2In);
			add(next, Interpolation.pow2Out);
			cursor.set(next);
		}
		// flat run-out
		add(new Vector2(cursor.x + 15f, cursor.y - 1f), Interpolation.linear);

		Spruce t = new Spruce();
		t.translate(5f, -1, -2f);
		t.setTag(Tag.BACK);
		surroundingItems.add(t);
		Spruce t2 = new Spruce();
		t2.translate(-3f, 0, 1.5f);
		t2.setTag(Tag.FRONT);
		surroundingItems.add(t2);
	}
}
