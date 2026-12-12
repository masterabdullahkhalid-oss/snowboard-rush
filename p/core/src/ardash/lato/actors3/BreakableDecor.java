package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Pool.Poolable;
import com.badlogic.gdx.utils.Pools;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.A;
import ardash.lato.A.SpriteGroupAsset;
import ardash.lato.actors.Performer;
import ardash.lato.meta.Rules;
import ardash.lato.terrain.CollidingTerrainItem;

/**
 * T6: Small breakable decoration (snowman / snow pile).
 * Non-lethal — smashing it awards a coin and a "SMASH!" score popup.
 * Rendered as a small stone sprite tinted white to look like a snow pile.
 */
public class BreakableDecor extends Image3D implements CollidingTerrainItem, Poolable {

	private boolean hasCollided;
	private Rectangle bb;

	public BreakableDecor() {
		super(getRegion(), new ModelBuilder());
		setName("BreakableDecor");
		setTag(Tag.CENTER);
		setScale(0.014f, 0.014f, 1f); // slightly smaller than a stone
		// tint white/icy so it reads as a snow pile
		setColor(new Color(0.90f, 0.95f, 1.00f, 1f));
		reset();
		this.bb = new Rectangle(getX(), getY(), 0.7f, 0.7f);
	}

	private static AtlasRegion getRegion() {
		// reuse a random stone sprite; white tint makes it look like a snow lump
		return A.getRandomAtlasRegion(SpriteGroupAsset.STONE);
	}

	@Override
	public void reset() {
		hasCollided = false;
		setVisible(true);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		CollidingTerrainItem.super.act(delta);
	}

	@Override
	public void detectCollision() {
		if (hasCollided || !isVisible()) return;
		bb.setPosition(getX(), getY());
		final Performer p = getGameScreen().performer;
		if (p.bb.overlaps(bb)) {
			onSmash();
		}
	}

	@Override
	public void onCollision() { onSmash(); }

	private void onSmash() {
		hasCollided = true;
		setVisible(false);
		getGameScreen().gm.pickUpCoin(Rules.COIN_GOLD);
		getGameScreen().gm.addTrickScore(10, "SMASH!");
		getGameScreen().gm.countSmash();
		ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.LAND);
		remove();
		Pools.free(this);
	}
}
