package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.actors.Performer;

/**
 * C13: Trampoline — a wider, more energetic version of BouncePad. The trampoline
 * launches the rider 30% higher than a bounce pad and plays a boing sound cue.
 * Visually it is a wide yellow-green platform with a slight dip in the centre.
 *
 * Zipline is a later pass (needs a cable-riding PlayerState and render art).
 */
public class Trampoline extends Image3D implements TerrainItem {

	public static final float WIDTH  = 6f;
	public static final float HEIGHT = 0.4f;
	/** Upward launch speed (m/s) — roughly 9–10 m apex. */
	public static final float LAUNCH_V = 14.0f;

	private boolean bounced = false;
	private float cooldown  = 0f;
	private final Rectangle bb = new Rectangle();

	public Trampoline() {
		super(WIDTH, HEIGHT, new Color(0.9f, 0.75f, 0.1f, 1f), new ModelBuilder());
		setName("Trampoline");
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
		bb.set(getX(), getY(), WIDTH, HEIGHT);
		final Performer p = getGameScreen().performer;
		final float feet   = p.bb.y;
		final float padTop = getY() + HEIGHT;
		if (p.bb.x + p.bb.width < getX() || p.bb.x > getX() + WIDTH) return;
		if (feet > padTop + 0.6f || feet < padTop - 1.2f) return;
		bounced  = true;
		cooldown = 0.6f;
		p.getBody().setLinearVelocity(p.getBody().getLinearVelocity().x, LAUNCH_V);
		p.jump(0f);
		getGameScreen().gm.addTrickScore(75, "TRAMPOLINE!");
		ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BIG_AIR);
	}
}
