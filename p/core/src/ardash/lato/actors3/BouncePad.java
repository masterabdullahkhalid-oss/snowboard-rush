package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Rectangle;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.actors.Performer;
import ardash.lato.actors.PlayerState;
import ardash.lato.screens.GameScreen;

/**
 * C5: Bounce pad — a springy air cushion. When the rider steps on it,
 * it launches them upward with extra height for tricks.
 */
public class BouncePad extends Image3D implements TerrainItem {

	public static final float WIDTH  = 3.5f;
	public static final float HEIGHT = 0.5f;
	/** Upward launch speed (m/s) — approx 6-7 m apex. */
	public static final float LAUNCH_V = 11.0f;

	private boolean bounced  = false;
	private float cooldown   = 0f;
	private final Rectangle bb = new Rectangle();

	public BouncePad() {
		super(WIDTH, HEIGHT, new Color(0.3f, 0.9f, 0.2f, 1f), new ModelBuilder());
		setName("BouncePad");
		setTag(Tag.CENTER);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		cooldown = Math.max(0f, cooldown - delta);
		if (cooldown <= 0f) bounced = false;
		detectBounce();
	}

	private void detectBounce() {
		if (bounced) return;
		final GameScreen gs = getGameScreen();
		if (gs == null) return;
		final Performer p = gs.performer;
		if (p == null) return;
		final PlayerState st = p.getState();
		if (st == PlayerState.CRASHED || st == PlayerState.DROPPED) return;

		bb.set(getX(), getY(), WIDTH, HEIGHT);
		final float feet = p.bb.y;
		final float padTop = getY() + HEIGHT;
		if (p.bb.x + p.bb.width < getX() || p.bb.x > getX() + WIDTH) return;
		if (feet > padTop + 0.6f || feet < padTop - 1.2f) return;

		bounced  = true;
		cooldown = 0.6f;
		p.getBody().setLinearVelocity(p.getBody().getLinearVelocity().x, LAUNCH_V);
		p.jump(0f);
		gs.gm.addTrickScore(50, "BOUNCE!");
	}
}
