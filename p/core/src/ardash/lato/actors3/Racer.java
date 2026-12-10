package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.actors.Performer;
import ardash.lato.ui.PropArt;
import ardash.lato.ui.RiderLook;

/**
 * Somebody else out on the mountain, riding a line just behind the player's: they come past or are passed,
 * lean with the slope, hop a little and clear the canyons. Only to be looked at.
 */
public class Racer extends Image3D {

	private static final float WIDTH = 1.85f, GRAVITY = 14f, HIGHEST = 1.3f;
	/** Jacket and board of the others; never the plain ones the player starts with. */
	private static final int[][] LOOKS = { { 1, 1 }, { 2, 3 }, { 3, 4 } };

	private final boolean skier;
	private final int look;
	/** Where the middle of the rider is, and how fast they would like to go. */
	private float at, pace, fall, spin, hopIn, step, lean, gravity = GRAVITY;
	private boolean flying;

	private Racer(boolean skier, int look, float at, float pace) {
		super(skier ? PropArt.WORLD_SIZE : WIDTH, skier ? PropArt.WORLD_SIZE : WIDTH,
				skier ? new TextureRegion(PropArt.texture(ardash.lato.meta.World.SKIER, 0))
						: RiderLook.sway(LOOKS[look][0], LOOKS[look][1], 0),
				new ModelBuilder());
		this.skier = skier;
		this.look = look;
		this.at = at;
		this.pace = pace;
		setName("racer");
		setTag(Tag.CENTER);
		setZ(-0.35f);
		setOriginX(-getWidth() * 0.5f);
		// mostly their own colours, like the player's rider, with a little of the weather light
		setColor(new Color(0.10f, 0.10f, 0.10f, 1f));
		materials.get(0).set(ColorAttribute.createEmissive(0.84f, 0.84f, 0.84f, 1f));
		hopIn = MathUtils.random(4f, 9f);
	}

	/** One of the others, placed at {@code x} riding at {@code speed}. */
	public static Racer on(float x, float speed) {
		return new Racer(MathUtils.randomBoolean(0.25f), MathUtils.random(LOOKS.length - 1), x, speed);
	}

	/** Paint their pictures before the ride, so the first one to appear does not hold it up. */
	public static void warmUp() {
		for (int[] each : LOOKS)
			RiderLook.sway(each[0], each[1], 0);
		for (int i = 0; i < PropArt.STEPS; i++)
			PropArt.texture(ardash.lato.meta.World.SKIER, i);
	}

	private float ground(float x) {
		return getGameScreen().waveDrawer.getHeightAt(x);
	}

	/** Put them on the snow; false when there is no terrain where they were put. */
	public boolean place() {
		try {
			setPosition(at - getWidth() * 0.5f, ground(at));
			return true;
		} catch (RuntimeException e) {
			return false;
		}
	}

	public float at() {
		return at;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (!hasParent())
			return;
		try {
			ride(delta);
		} catch (RuntimeException e) {
			remove(); // ridden off the end of the terrain
			return;
		}
		final Performer player = getGameScreen().performer;
		if (at < player.getX() - 45f || at > player.getX() + 75f)
			remove();
	}

	private void ride(float delta) {
		float y = getY();
		final float next = at + pace * delta;
		if (flying) {
			fall -= gravity * delta;
			y += fall * delta;
			final float under = ground(next);
			// over snow, never far above it, however fast the slope falls away
			if (getGameScreen().gm.tm.safeX(next) <= next + 0.01f && y > under + HIGHEST) {
				y = under + HIGHEST;
				fall = Math.min(fall, -3f);
			}
			// on snow they always come down onto it; only over a canyon can they drop past
			if (fall < 0f && y <= under && (y > under - 2f || getGameScreen().gm.tm.safeX(next) <= next + 0.01f)) {
				flying = false;
				y = under;
				spin = 0f;
				lean = slopeAt(next);
			} else if (y < under - 25f) {
				remove(); // missed the far side
				return;
			}
		} else {
			// a canyon ahead? take off with just enough to reach the far side
			final float safe = getGameScreen().gm.tm.safeX(next + 2f);
			hopIn -= delta;
			if (safe > next + 2.5f) {
				takeOff((safe + 1f - next) / pace, ground(safe + 1f) - y);
			} else if (hopIn <= 0f && Math.abs(slopeAt(next)) < 14f) { // hops only where it is nearly level
				hopIn = MathUtils.random(7f, 14f);
				fall = MathUtils.random(3.5f, 4.5f); // a small hop, close to the snow
				gravity = GRAVITY;
				flying = true;
			} else {
				final float under = ground(next);
				if (under < y - 1.5f) { // the lip of a drop
					flying = true;
					fall = 0f;
					gravity = GRAVITY;
				} else
					y = under;
			}
		}
		at = next;
		setPosition(at - getWidth() * 0.5f, y);
		if (flying) {
			lean += spin * delta;
			if (spin == 0f)
				lean = MathUtils.lerpAngleDeg(lean, 0f, Math.min(1f, delta * 3f));
		} else
			lean = MathUtils.lerpAngleDeg(lean, slopeAt(at), Math.min(1f, delta * 10f));
		setRotation(lean);
		picture(delta);
	}

	private void takeOff(float seconds, float rise) {
		final float t = Math.max(0.4f, seconds);
		// a long jump is flatter, not higher: nobody goes sailing off into the sky
		gravity = Math.min(GRAVITY, 8f * HIGHEST / (t * t));
		fall = rise / t + 0.5f * gravity * t;
		flying = true;
		if (!skier && t > 1.4f && MathUtils.randomBoolean(0.25f))
			spin = 360f / t; // a flip only over a long gap
	}

	private float slopeAt(float x) {
		final float rise = ground(x + 0.7f) - ground(x - 0.7f);
		return Math.abs(rise) > 2.5f ? 0f : MathUtils.atan2(rise, 1.4f) * MathUtils.radiansToDegrees;
	}

	private void picture(float delta) {
		step += delta * (4f + pace * 0.3f);
		final TextureRegion picture = skier
				? new TextureRegion(PropArt.texture(ardash.lato.meta.World.SKIER, (int) step % PropArt.STEPS))
				: flying ? RiderLook.pose(LOOKS[look][0], LOOKS[look][1], 1)
						: RiderLook.sway(LOOKS[look][0], LOOKS[look][1], (int) step);
		for (Material m : materials) {
			final TextureAttribute diffuse = (TextureAttribute) m.get(TextureAttribute.Diffuse);
			if (diffuse != null)
				diffuse.set(picture);
			if (!m.has(TextureAttribute.Emissive))
				m.set(new TextureAttribute(TextureAttribute.Emissive, picture));
			else
				((TextureAttribute) m.get(TextureAttribute.Emissive)).set(picture);
		}
	}
}
