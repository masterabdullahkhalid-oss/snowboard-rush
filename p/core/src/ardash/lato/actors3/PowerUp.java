package ardash.lato.actors3;

import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Pools;

import ardash.gdx.scenes.scene3d.actions.Actions3D;
import ardash.gdx.scenes.scene3d.pooling.PoolableActor3D;
import ardash.lato.meta.PowerUps;
import ardash.lato.terrain.CollidingTerrainItem;
import ardash.lato.ui.PowerArt;

/**
 * A collectible power-up orb: pooled, collides with the performer by AABB like {@link Coin}, and pops
 * when collected. Which power it carries is set with {@link #setKind} ({@link PowerUps}).
 */
public class PowerUp extends PoolableActor3D implements CollidingTerrainItem {
	private boolean hasCollided;
	private float glintT;
	private int kind = PowerUps.FRENZY;
	private Rectangle bb;

	public PowerUp() {
		super(PowerArt.model());
		setName("powerup");
		translate(0, 0.7f, 0);
		setTag(Tag.CENTER);
		init();
		this.bb = new Rectangle(getX(), getY(), 0.6f, 0.6f); // slightly generous so it's easy to grab
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		CollidingTerrainItem.super.act(delta);
		if (!hasCollided && !ardash.lato.Settings.isReduceMotion()) {
			glintT += delta;
			final float size = 1f + MathUtils.sin(glintT * 4f) * 0.09f;
			setScale(size, size, size);
		}
	}

	/** Always in its own colours: no light and no haze on it. */
	@Override
	public void draw(ModelBatch modelBatch, Environment environment) {
		super.draw(modelBatch, null);
	}

	/** Call right after obtaining from the pool. */
	public void setKind(int k) {
		kind = k;
		materials.get(0).set(TextureAttribute.createDiffuse(PowerArt.texture(k)));
	}

	@Override
	public void reset() {
		super.reset();
		hasCollided = false;
		clearActions();
		setScale(1f);
		setPosition(0f, 0f);
		translate(0, 0.7f, 0);
		setKind(PowerUps.FRENZY);
	}

	@Override
	public void init() {
		super.init();
		glintT = MathUtils.random(0f, MathUtils.PI2);
	}

	public void detectCollision() {
		if (hasCollided)
			return;
		bb.setPosition(getX(), getY());
		if (getGameScreen().performer.bb.overlaps(bb)) {
			onCollision();
		}
	}

	public void onCollision() {
		if (hasCollided)
			return;
		hasCollided = true;
		getGameManager().collectPower(kind);
		clearActions();
		setScale(1f);
		addAction(Actions3D.sequence(
				Actions3D.parallel(
						Actions3D.scaleTo(2.2f, 2.2f, 2.2f, 0.16f, Interpolation.pow2Out),
						Actions3D.moveBy(0f, 1.6f, 0f, 0.16f, Interpolation.pow2Out)),
				Actions3D.scaleTo(0f, 0f, 0f, 0.12f, Interpolation.pow2In),
				Actions3D.run(new Runnable() {
					@Override
					public void run() {
						remove();
						Pools.free(PowerUp.this);
					}
				})));
	}
}
