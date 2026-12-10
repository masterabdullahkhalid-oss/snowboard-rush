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
import ardash.lato.meta.Rules;
import ardash.lato.terrain.CollidingTerrainItem;
import ardash.lato.ui.CoinArt;

public class Coin extends PoolableActor3D implements CollidingTerrainItem {
	// (N1) Coins read 15% larger so a trail is legible at speed. Purely visual: the pickup box
	// (bb, a fixed 0.1 m square) and the magnet radius are unchanged, so collection feel is identical.
	private static final float COIN_SCALE = 1.15f;
	private static final float SPIN = 3.4f;      // how fast the coin turns, radians per second
	private boolean hasCollided;
	private float glintT;   // per-coin phase for the idle spin (keeps coins out of step)
	private Rectangle bb;
	private int kind = Rules.COIN_GOLD;
	private boolean pulled;   // caught by the magnet
	private float pullSpeed;

	public Coin() {
		super(CoinArt.model());
		setName("coin");
		translate(0, 0.7f, 0);
		setTag(Tag.CENTER);
		init();
		this.bb = new Rectangle(getX(), getY(), 0.1f, 0.1f);
	}

	/** Gold, ice or aurora ({@link Rules}); call after obtaining from the pool. */
	public void setKind(int k) {
		kind = k;
		materials.get(0).set(TextureAttribute.createDiffuse(CoinArt.texture(k)));
		setScale(baseScale());
	}

	public int getKind() {
		return kind;
	}

	private float baseScale() {
		return COIN_SCALE * CoinArt.scale(kind);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		CollidingTerrainItem.super.act(delta);
		// coin frenzy: coins are magnetised towards the performer (gameplay effect, runs even under reduce-motion)
		if (!hasCollided && getGameManager().isFrenzyActive()) {
			final ardash.lato.actors.Performer p = getGameScreen().performer;
			final float k = Math.min(1f, delta * 4f);
			setPosition(MathUtils.lerp(getX(), p.bb.x, k), MathUtils.lerp(getY(), p.bb.y, k));
		}
		// magnet: a coin that comes near is caught and flies to the rider
		if (!hasCollided && !getGameManager().isFrenzyActive()) {
			final ardash.lato.actors.Performer p = getGameScreen().performer;
			final float dx = p.bb.x - getX(), dy = p.bb.y - getY();
			final float far = (float) Math.sqrt(dx * dx + dy * dy);
			if (!pulled && far < getGameManager().coinReach()) {
				pulled = true;
				pullSpeed = 8f;
			}
			if (pulled && far > 0.001f) {
				pullSpeed += 90f * delta;
				final float step = Math.min(1f, pullSpeed * delta / far);
				setPosition(getX() + dx * step, getY() + dy * step);
			}
		}
		if (!hasCollided) {
			// the coin turns about its upright axis: seen from the front, it narrows and widens again
			glintT += delta;
			final float turn = ardash.lato.Settings.isReduceMotion() ? 1f
					: Math.max(0.42f, Math.abs(MathUtils.cos(glintT * SPIN)));
			// the richer coins also breathe, to catch the eye
			final float size = baseScale() * (kind == Rules.COIN_GOLD || ardash.lato.Settings.isReduceMotion() ? 1f
					: 1f + 0.09f * MathUtils.sin(glintT * 6f));
			setScale(size * turn, size, size);
		}
	}

	/** Always in its own colours: no light and no haze on it. */
	@Override
	public void draw(ModelBatch modelBatch, Environment environment) {
		super.draw(modelBatch, null);
	}

	@Override
	public void reset() {
		super.reset();
		hasCollided = false;
		pulled = false;
		clearActions();        // drop any leftover pickup animation
		setKind(Rules.COIN_GOLD); // also restores the scale (the pickup pop changes it)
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
		
		// TODO update bb only when position changes (and in init())
		bb.setPosition(getX(), getY());
		if (getGameScreen().performer.bb.overlaps(bb)) {
			onCollision();
		}
	}

	public void onCollision() {
		if (hasCollided)
			return;
		hasCollided = true;
		getGameManager().pickUpCoin(kind);
		// fly-to-HUD: send little coins flying into the counter from this coin's screen position
		getGameScreen().onCoinCollected(getX(), getY(), getZ(), kind);
		// juice: a quick pop (grow and rise), then shrink away and recycle the coin
		final float s = baseScale();
		clearActions();
		setScale(s);
		addAction(Actions3D.sequence(
				Actions3D.parallel(
						Actions3D.scaleTo(s * 2f, s * 2f, s * 2f, 0.1f, Interpolation.pow2Out),
						Actions3D.moveBy(0f, 1.2f, 0f, 0.1f, Interpolation.pow2Out)),
				Actions3D.scaleTo(0f, 0f, 0f, 0.1f, Interpolation.pow2In),
				Actions3D.run(new Runnable() {
					@Override
					public void run() {
						remove();
						Pools.free(Coin.this);
					}
				})));
	}
	
}
