package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.math.MathUtils;

import ardash.gdx.scenes.scene3d.pooling.PoolableActor3D;
import ardash.lato.Settings;
import ardash.lato.meta.World;
import ardash.lato.ui.PropArt;

/**
 * Something alive behind the track: it rests, wanders and does its own thing, and reacts when the rider comes
 * past (most run off, a dog runs along, a bear rears up and waves). Only to be looked at, never in the way.
 */
public class Prop extends PoolableActor3D implements TerrainItem {

	private static final int REST = 0, ACTING = 1, WANDER = 2, FLEE = 3, DONE = 4;
	/** Size in the world and the speeds of strolling and running, per kind (see {@link World}). */
	private static final float[] SIZE = { 1.45f, 0.7f, 0.95f, 0.9f, 1.0f, 1.05f, 1.0f, 3f, 1.2f, 1.65f, 1.7f,
			0.95f, 1.0f, 0.75f, 0.38f, 1.1f, 1f, 1f, 1f, 0.75f };
	private static final float[] STROLL = { 0.9f, 1.4f, 1.2f, 0.6f, 0f, 2.6f, 0f, 0f, 1.1f, 0.6f, 0.6f, 1.3f,
			0.4f, 0.55f, 0.35f, 0f, 0f, 0f, 0.7f, 0f };
	private static final float[] RUN = { 9f, 8f, 10f, 5f, 0f, 6f, 0f, 0f, 10f, 0f, 0f, 14f, 3f, 5f, 6f, 0f, 0f, 0f, 0f, 0f };

	private int kind = World.DEER, state, frame = -1;
	private float clock, wait, step, home, z, flight, size = 1f, facing = 1f, slope;
	private boolean noticed;

	public Prop() {
		super(PropArt.model());
		setName("prop");
		setTag(Tag.BACK);
		init();
	}

	/** Call right after obtaining from the pool, before placing it. */
	public void setUp(int prop) {
		kind = prop;
		size = SIZE[prop] * (prop == World.BRIDGE ? 1f : MathUtils.random(0.9f, 1.1f));
		facing = prop == World.BRIDGE || prop == World.FLAG || MathUtils.randomBoolean() ? 1f : -1f;
		frame = -1;
		show(PropArt.STAND);
		setScale(size * facing, size, 1f);
	}

	private void show(int next) {
		if (next == frame)
			return;
		frame = next;
		materials.get(0).set(TextureAttribute.createDiffuse(PropArt.texture(kind, next)));
		if (!materials.get(0).has(ColorAttribute.Diffuse))
			materials.get(0).set(ColorAttribute.createDiffuse(Color.WHITE));
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (!hasParent())
			return;
		clock += delta;
		if (kind == World.FLAG) {
			show((int) (clock * 11f) % PropArt.STEPS);
			settle(delta);
			return;
		}
		if (kind == World.CAMPFIRE) { // it only burns
			show((int) (clock * 10f) % PropArt.STEPS);
			settle(delta);
			setRotation(0f);
			return;
		}
		if (World.isPerson(kind)) {
			live(delta);
			settle(delta);
			setRotation(0f); // people stand upright
			return;
		}
		if (Float.isNaN(home)) { // placed by now
			home = getX();
			z = getZ();
		}
		final float ahead = getX() - getGameScreen().performer.getX();
		if (!noticed && getGameScreen().performer.getState().isStarted() && ahead < 20f && ahead > -3f)
			notice();
		wait -= delta;
		if (state == FLEE)
			flee(delta);
		else if (state == WANDER)
			wander(delta);
		else if (state != DONE)
			idle(delta);
		if (!(kind == World.BIRD && state == FLEE))
			settle(delta);
	}

	/** People get on with their work, stop for a breather, and wave when the rider goes by. */
	private void live(float delta) {
		if (Float.isNaN(home))
			home = getX();
		final float ahead = getX() - getGameScreen().performer.getX();
		if (!noticed && getGameScreen().performer.getState().isStarted() && ahead < 9f && ahead > -4f) {
			noticed = true;
			state = ACTING;
			wait = 2.6f;
		}
		wait -= delta;
		if (state == ACTING) { // waving
			setScale(size * facing, size, 1f);
			show((int) (clock * 5f) % 2 == 0 ? PropArt.ACT : PropArt.STAND);
		} else if (state == REST) {
			show(PropArt.STAND);
			setScale(size * facing, size * (1f + MathUtils.sin(clock * 2.4f) * 0.015f), 1f);
		} else { // at work
			if (kind == World.WALKER) {
				if (getX() > home + 1.4f)
					facing = -1f;
				else if (getX() < home - 1.4f)
					facing = 1f;
				setPosition(getX() + STROLL[kind] * facing * delta, getY());
			}
			setScale(size * facing, size, 1f);
			step += delta * (kind == World.CHOPPER ? 7f : 8f);
			show((int) step % PropArt.STEPS);
		}
		if (wait <= 0f) {
			state = state == WANDER ? REST : WANDER;
			wait = state == REST ? MathUtils.random(0.6f, 1.8f) : MathUtils.random(3f, 7f);
		}
	}

	private float ground(float x) {
		return getGameScreen().waveDrawer.getHeightAt(x);
	}

	/** Feet on the snow and the body leaning with the hill, wherever it has got to. */
	private void settle(float delta) {
		final float half = 0.45f * size, x = getX();
		final float here, behind, ahead;
		try {
			here = ground(x);
			behind = ground(x - half);
			ahead = ground(x + half);
		} catch (RuntimeException e) {
			return; // no terrain there (yet, or any more)
		}
		if (Math.abs(here - getY()) > 2.5f)
			return; // a canyon under it: leave it where it stands
		setPosition(x, here - 0.12f);
		final float rise = ahead - behind;
		final float angle = Math.abs(rise) > 2f * half ? 0f : MathUtils.atan2(rise, 2f * half) * MathUtils.radiansToDegrees;
		slope = MathUtils.lerp(slope, angle, Math.min(1f, delta * 10f));
		setRotation(slope * facing); // the picture is turned before it is mirrored
	}

	/** The rider is coming: what each creature does about it. */
	private void notice() {
		noticed = true;
		if (kind == World.BEAR || kind == World.POLAR_BEAR || kind == World.SNOWMAN) {
			state = ACTING;
			wait = 3f;
			step = 0f;
			show(PropArt.ACT);
		} else if (RUN[kind] > 0f && !Settings.isReduceMotion()) {
			state = FLEE;
			step = 0f;
			flight = 0f;
			facing = kind == World.DOG || kind == World.SKIER ? 1f
					: MathUtils.randomBoolean(0.75f) ? 1f : -1f;
		}
	}

	/** Standing about: breathing, grazing, then maybe a few steps. */
	private void idle(float delta) {
		final float breath = 1f + MathUtils.sin(clock * 2.4f) * 0.018f;
		setScale(size * facing, size * breath, 1f);
		if (kind == World.SNOWMAN && state == ACTING)
			show((int) (clock * 5f) % 2 == 0 ? PropArt.ACT : PropArt.STAND);
		if (wait > 0f)
			return;
		final float roll = MathUtils.random();
		if (roll < 0.2f) {
			state = REST;
			show(PropArt.STAND);
			wait = MathUtils.random(0.5f, 1.2f);
			if (roll < 0.1f)
				facing = -facing; // look round
		} else if (roll < 0.4f || STROLL[kind] == 0f || Settings.isReduceMotion()) {
			state = ACTING;
			show(kind == World.SKIER ? PropArt.STAND : PropArt.ACT);
			wait = MathUtils.random(1.2f, 3f);
		} else {
			state = WANDER;
			facing = getX() > home + 3f ? -1f : getX() < home - 3f ? 1f : MathUtils.randomBoolean() ? 1f : -1f;
			wait = MathUtils.random(1f, 3f);
		}
	}

	private void wander(float delta) {
		if (!move(STROLL[kind] * facing * delta))
			facing = -facing;
		step += delta * (kind == World.HARE ? 12f : 5f + STROLL[kind] * 6f);
		show((int) step % PropArt.STEPS);
		setScale(size * facing, size, 1f);
		if (wait <= 0f) {
			state = REST;
			wait = MathUtils.random(0.6f, 1.6f);
			show(PropArt.STAND);
		}
	}

	private void flee(float delta) {
		flight += delta;
		float speed = RUN[kind];
		if (kind == World.DOG) // keeps the rider company for a while, then drops behind
			speed = flight < 7f ? getGameScreen().performer.getGroundSpeed() * (getX()
					- getGameScreen().performer.getX() > 4f ? 0.85f : 1.12f) : 2f;
		final boolean moved = move(speed * facing * delta);
		step += delta * 18f;
		show(kind == World.PENGUIN ? PropArt.ACT : (int) step % PropArt.STEPS);
		setScale(size * facing, size, 1f);
		if (kind == World.BIRD) { // up and away
			setPosition(getX(), getY() + (2.5f + flight * 3f) * delta);
			z -= 2f * delta;
			setZ(z);
		}
		if (flight > 9f || !moved && kind != World.BIRD) {
			state = DONE;
			show(PropArt.STAND);
		}
	}

	/** Along the snow by {@code dx}; false where the ground drops away or ends. */
	private boolean move(float dx) {
		if (kind == World.BIRD && state == FLEE) {
			setPosition(getX() + dx, getY());
			return true;
		}
		final float nx = getX() + dx;
		final float ground;
		try {
			ground = getGameScreen().waveDrawer.getHeightAt(nx);
		} catch (RuntimeException e) {
			return false; // beyond the terrain made so far
		}
		if (Math.abs(ground - 0.12f - getY()) > 1.2f)
			return false; // a canyon's edge or a step
		setPosition(nx, ground - 0.12f);
		return true;
	}

	private final Color tint = new Color();

	@Override
	public void draw(ModelBatch modelBatch, Environment environment) {
		if (kind == World.CAMPFIRE)
			tint.set(Color.WHITE); // its own light
		else
			Daylight.tint(getStage().dirLightenvironment, tint, 0f);
		((ColorAttribute) materials.get(0).get(ColorAttribute.Diffuse)).color.set(tint);
		super.draw(modelBatch, null);
	}

	@Override
	public void reset() {
		super.reset();
		clearActions();
		setScale(1f);
		setPosition(0f, 0f);
		setTag(Tag.BACK);
		setZ(0f); // depth must not pile up from one use to the next
		setRotation(0f);
	}

	@Override
	public void init() {
		super.init();
		clock = MathUtils.random(0f, 20f);
		wait = MathUtils.random(0f, 1.5f);
		step = MathUtils.random(0f, 4f);
		state = REST;
		noticed = false;
		home = Float.NaN;
		flight = 0f;
		slope = 0f;
		setZ(0f);
		setRotation(0f);
	}
}
