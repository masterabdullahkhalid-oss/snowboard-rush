package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Pool.Poolable;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.actors.Performer;
import ardash.lato.actors.Performer.Demise;
import ardash.lato.actors.Performer.Pose;
import ardash.lato.terrain.CollidingTerrainItem;

/**
 * T3: A fallen tree lying across the slope — wider than a stone, lethal on hit.
 * Drawn as a horizontal brown log (procedural, no extra atlas entry needed).
 */
public class FallenTree extends Image3D implements CollidingTerrainItem, Poolable {

	// log colour: dark brown trunk
	private static final Color LOG_COLOR = new Color(0.35f, 0.20f, 0.08f, 1f);

	private boolean hasCollided;
	private Rectangle bb;

	public FallenTree() {
		// 2.4 m wide × 0.5 m tall horizontal log
		super(2.4f, 0.5f, LOG_COLOR, new ModelBuilder());
		setName("FallenTree");
		setTag(Tag.CENTER);
		setScale(0.02f, 0.02f, 1f);
		reset();
		this.bb = new Rectangle(getX(), getY(), 2.4f, 0.5f);
	}

	@Override
	public void reset() {
		hasCollided = false;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		CollidingTerrainItem.super.act(delta);
	}

	@Override
	public void detectCollision() {
		if (hasCollided) return;
		bb.setPosition(getX(), getY());
		final Performer p = getGameScreen().performer;
		if (p.bb.overlaps(bb)) {
			onCollision();
		}
	}

	public void onCollision() {
		final Performer performer = getGameScreen().performer;
		if (performer.getState().isInAir()) {
			performer.setCauseOfDeath(Demise.LAND_ON_STONE);
		} else {
			performer.setCauseOfDeath(Demise.HIT_STONE);
		}
		performer.crash(Pose.CRASH_NOSE);
		hasCollided = true;
	}
}
