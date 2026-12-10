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
import ardash.lato.meta.Treasures;
import ardash.lato.terrain.CollidingTerrainItem;
import ardash.lato.ui.TreasureArt;

/** A gem, letter, key or chest on the slope ({@link Treasures}): pooled, collected by riding into it. */
public class Treasure extends PoolableActor3D implements CollidingTerrainItem {
	private boolean hasCollided;
	private float glintT;
	private int type = Treasures.GEM, set, index;
	private Rectangle bb;

	public Treasure() {
		super(TreasureArt.model());
		setName("treasure");
		translate(0, 0.7f, 0);
		setTag(Tag.CENTER);
		init();
		this.bb = new Rectangle(getX(), getY(), 0.6f, 0.6f);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		CollidingTerrainItem.super.act(delta);
		if (!hasCollided && !ardash.lato.Settings.isReduceMotion()) {
			glintT += delta;
			final float size = 1f + MathUtils.sin(glintT * 3.5f) * 0.08f;
			// a gem and a letter turn like the coins, a key and a chest only breathe
			final float turn = type == Treasures.GEM || type == Treasures.LETTER
					? Math.max(0.5f, Math.abs(MathUtils.cos(glintT * 2.2f))) : 1f;
			setScale(size * turn, size, size);
		}
	}

	@Override
	public void draw(ModelBatch modelBatch, Environment environment) {
		super.draw(modelBatch, null);
	}

	/** Call right after obtaining from the pool; set and index matter for a letter only. */
	public void setUp(int treasure, int letterSet, int letterIndex) {
		type = treasure;
		set = letterSet;
		index = letterIndex;
		materials.get(0).set(TextureAttribute.createDiffuse(type == Treasures.LETTER
				? TreasureArt.letter(Treasures.SETS[set].charAt(index)).getTexture()
				: TreasureArt.region(type).getTexture()));
	}

	@Override
	public void reset() {
		super.reset();
		hasCollided = false;
		clearActions();
		setScale(1f);
		setPosition(0f, 0f);
		translate(0, 0.7f, 0);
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
		getGameManager().collectTreasure(type, set, index);
		getGameScreen().onTreasureCollected(getX(), getY(), getZ(), type, set, index);
		clearActions();
		setScale(1f);
		addAction(Actions3D.sequence(
				Actions3D.parallel(
						Actions3D.scaleTo(2f, 2f, 2f, 0.14f, Interpolation.pow2Out),
						Actions3D.moveBy(0f, 1.4f, 0f, 0.14f, Interpolation.pow2Out)),
				Actions3D.scaleTo(0f, 0f, 0f, 0.12f, Interpolation.pow2In),
				Actions3D.run(new Runnable() {
					@Override
					public void run() {
						remove();
						Pools.free(Treasure.this);
					}
				})));
	}
}
