package ardash.lato.actors3;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.actors.Performer;
import ardash.lato.actors.PlayerState;
import ardash.lato.ui.RailArt;

/**
 * A grind rail: a steel beam the rider can land on from the air and slide along. While the rider is above it
 * and coming down within its span, it hands the rider over to {@link Performer#startGrind} - the performer owns
 * the grinding state and driving (validated first in phys-test). The rail itself is only a beam to look at and a
 * span to test against; it does nothing while the rider is on the ground or rising.
 */
public class Rail extends Image3D implements TerrainItem {

	/** The beam's thickness; its top (the slide surface) is {@link #getY()} + THICK. */
	public static final float THICK = 0.25f;

	private final float length;

	public Rail(float length) {
		super(length, THICK, new TextureRegion(RailArt.texture()), new ModelBuilder());
		this.length = length;
		setName("Rail");
		setTag(Tag.CENTER);
	}

	public float length() {
		return length;
	}

	/** The world height of the slide surface. */
	public float railTop() {
		return getY() + THICK;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		detectGrind();
	}

	/** Catch the rider when airborne, coming down, and over the beam's span near its top. */
	private void detectGrind() {
		final Performer p = getGameScreen().performer;
		if (p.getState() != PlayerState.INAIR)
			return;
		if (p.getBody().getLinearVelocity().y > 0.5f)
			return; // only while descending onto it, never on the way up
		final float px = p.bb.x;
		if (px < getX() || px > getX() + length)
			return;
		final float railTop = railTop();
		final float feet = p.bb.y;
		if (feet <= railTop + 0.3f && feet >= railTop - 0.8f)
			p.startGrind(getX(), getX() + length, railTop);
	}
}
