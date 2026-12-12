package ardash.lato.actors3;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.actors.Performer;
import ardash.lato.actors.PlayerState;
import ardash.lato.ui.RailArt;

/**
 * C11: Moving rail — oscillates up and down (a conveyor-style kinetic rail). The
 * rider must time the land while the rail is at its lowest point. Physics: the
 * rail top is recalculated each frame; Performer.startGrind re-checks every tick
 * (the existing grind lock uses the rail's current Y, not the entry Y).
 *
 * Full physics integration (body rides the rail's surface) is a later pass; for
 * now the rail translates visually and the AABB detection uses the current position.
 */
public class MovingRail extends Image3D implements TerrainItem {

	public static final float THICK  = Rail.THICK;
	private final float length;
	/** Vertical travel range (peak-to-peak). */
	private static final float TRAVEL = 2.4f;
	/** Oscillation period in seconds. */
	private static final float PERIOD = 2.2f;

	private float phase;
	private final Rectangle bb = new Rectangle();

	public MovingRail(float length) {
		super(length, THICK, new TextureRegion(RailArt.texture()), new ModelBuilder());
		this.length = length;
		phase = MathUtils.random(0f, MathUtils.PI2);
		setName("MovingRail");
		setTag(Tag.CENTER);
	}

	/** The world height of the slide surface right now. */
	public float railTop() {
		return getY() + THICK + offset();
	}

	private float offset() {
		return TRAVEL * 0.5f * MathUtils.sin(phase);
	}

	@Override
	public void act(float delta) {
		phase += delta * MathUtils.PI2 / PERIOD;
		// shift visual position with the sine wave
		setY(getY() - offset() + TRAVEL * 0.5f * MathUtils.sin(phase));
		super.act(delta);
		detectGrind();
	}

	private void detectGrind() {
		final Performer p = getGameScreen().performer;
		if (p.getState() != PlayerState.INAIR)
			return;
		if (p.getBody().getLinearVelocity().y > 0.5f)
			return;
		final float px = p.bb.x;
		if (px < getX() || px > getX() + length)
			return;
		final float top = railTop();
		final float feet = p.bb.y;
		if (feet <= top + 0.3f && feet >= top - 0.8f)
			p.startGrind(getX(), getX() + length, top);
	}
}
