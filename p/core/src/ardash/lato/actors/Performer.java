/*******************************************************************************
 * Copyright (C) 2020-2023 Andreas Redmer <ar-lato@abga.be>
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/

package ardash.lato.actors;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.ParticleEffect;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.BodyDef.BodyType;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.Fixture;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.utils.Disposable;
import com.bitfire.postprocessing.effects.Zoomer;
import com.bitfire.postprocessing.filters.RadialBlur.Quality;
import com.github.czyzby.kiwi.util.gdx.asset.Disposables;

import ardash.gdx.graphics.g3d.ParticleEmitter;
import ardash.gdx.graphics.g3d.ParticleEmitter.ParticleEmitterType;
import ardash.gdx.scenes.scene3d.Actor3D;
import ardash.gdx.scenes.scene3d.Camera3D;
import ardash.gdx.scenes.scene3d.Group3D;
import ardash.gdx.scenes.scene3d.actions.Actions3D;
import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.A;
import ardash.lato.A.ARAsset;
import ardash.lato.A.MusicAsset;
import ardash.lato.A.ParticleAsset;
import ardash.lato.LatoStage3D;
import ardash.lato.screens.GameOverDialog;
import ardash.lato.utils.SoundPlayer;
import ardash.lato.weather.AmbientColorChangeListener;

public class Performer extends Group3D implements Disposable, AmbientColorChangeListener {
	
	public enum Pose {
		RIDE, DUCK, JUMP, CRASH_ASS, CRASH_NOSE, GRIND, GRAB_NOSE, GRAB_INDY, GRAB_METHOD, VICTORY
	}
	
	public enum Demise {
		NONE, LAND_ON_ASS, LAND_ON_NOSE, LAND_ON_STONE, HIT_STONE, DROP_IN_CANYON;
		@Override
		public String toString() {
			switch (this) {
			case HIT_STONE:
				return "You crashed into a rock!";
			case LAND_ON_ASS:
				return "You lost your balance on landing!";
			case LAND_ON_NOSE:
				return "You nose-dived on landing!";
			case LAND_ON_STONE:
				return "You landed right on a rock!";
			case DROP_IN_CANYON:
				return "You fell into a canyon!";
			case NONE:
				return "";
			default:
				return super.toString();
			}
		}
	}

	private static final float ROTATION_SPEED = 180f; // TODO (deg/sec) this could be different for different performers or boards
	private static final float PERFORMER_WIDTH = 1.85f;
	public static final float MIN_SPEED = 9.3f;
	public static final float MAX_SPEED = 29.3f;
	private static final float MIN_CAM_SPOT_X = 10f;
	private static final float MAX_CAM_SPOT_X = 24f;
	/**
	 * The jump height in meters (not a velocity). The corresponding initial vertical velocity
	 * is calculated in jump() from the energy that is needed to reach this height.
	 */
	private static final float JUMP_FORCE = PERFORMER_WIDTH*1.9f;
	private static final float GRAVITY = 9.80665f; // m/s/s, must match the gravity of the physics world
	/**
	 * Additional force (m/s/s) towards the ground while the performer is on the ground.
	 * Keeps the body glued to the surface on convex terrain (reduces jumpiness).
	 * Equivalent to the old box2d GROUND_PRESS_FORCE (150 impulse per frame at mass 178).
	 */
	private static final float GROUND_PRESS = 50f;

	private float speed = 0f; // speed in m/s
	/**
	 * Speed percentage (0..1) low-pass filtered for camera use (lead offset + zoom).
	 * The raw speed sawtooths by several m/s on every hill (braking on flats, accelerating
	 * on steep slopes); feeding the raw value into the camera makes the whole view pulse
	 * and the actor wobble back and forth on screen.
	 */
	private float camSpeedPercentage = 0f;
	/** time constant (s) of the low-pass for {@link #camSpeedPercentage} */
	private static final float CAM_SPEED_SMOOTHING = 0.4f;
	private float runtime = 0f; // lifetime starting after game started
	private boolean isUserInputDown = false;
//	private float direction = 0f; // current rotation (direction) in degrees
	private Vector2 velocity = new Vector2(); // this is only here to safe new-calls
	protected ParticleEmitter spray = new ParticleEmitter(ParticleEmitterType.SNOW);
	private Image3D ambientColorContainer = new Image3D(1, 1, new Color(), new ModelBuilder());
	private List<PerformerListener> listeners = new ArrayList<Performer.PerformerListener>();
	private Map<Pose,Image3D> poses = new EnumMap<Pose, Image3D>(Pose.class);
	protected Pose pose = Pose.RIDE;
	protected PlayerState state = PlayerState.INIT;
	private Demise causeOfDeath = Demise.NONE;
	
	private final Group3D scarfAttachPointGroup = new Group3D();
	// what the chosen board and rider change (see meta/Garage); the plain values until told otherwise
	private float speedCap = MAX_SPEED, boardJump = 1f, boardSpin = 1f, boardGrip = 0f;
	private int lookRider, lookBoard, trail;
	private final Vector2 scarfAttachPoint = new Vector2(0,0);
	
	/**
	 * The physics body that represents the performer in the box2d world.
	 * It is kept on the ground and makes him jump, the actor (sprite) just follows the body.
	 */
	private Body body;
	/**
	 * The number of physics contacts (with the ground) the performer currently has.
	 */
	public int currentContacts = 0;
	
	/**
	 * A spot in front of the actor, where he wants the camera to look at. Usually a few meters in front of the actor.
	 */
	private Vector2 camSpot = new Vector2();
	private final Vector2 tmpCam = new Vector2(); // P3: reuse to avoid per-frame alloc in act()
	private float airTime;
	/** Accumulated deliberate (input-driven) rotation while airborne, for trick/spin scoring. Reset on each jump. */
	private float airSpin;
	private float timeInState;
	/** Seconds left in which a freshly revived rider cannot fall. */
	private float spared;
	private float startedAtX = -1;
	public Rectangle bb;
	/** C2: grab trick in progress this jump (null = none). Set on the rising edge of input while airborne. */
	private String pendingGrab = null;
	/** C2: input state from the previous frame — for rising-edge detection (grab trigger). */
	private boolean prevInputDown = false;

	/** The rail currently being ground: its span in x and the top the body is pinned to. */
	private float railX1, railX2, railY, grindLastX;
	/** Counts down after leaving a rail, so the rider does not instantly re-catch the one just left. */
	private float grindCooldown;
	/** True once the current grind has paid out, so it pays only once. */
	private boolean grindAwarded;
	/** Metres ground on the current rail (reset each time a rail is caught) - for scoring. */
	public float grindDistance;
	
	public interface PerformerListener{
		void onPositionChange(float newX, float newY);
		void onSpeedChanged(float newSpeed, float percentage);
	}
	
	public Performer() {
		setName("Performer");
		setTag(Tag.CENTER);
		buildPoses();
		setPose(Pose.CRASH_ASS);
		setOriginX(-PERFORMER_WIDTH/2f);
		camSpot.set(getX(), getY()+10f);
		setSpeed(MIN_SPEED);
		
		addActor(ambientColorContainer);
		ambientColorContainer.setVisible(false);
		
//		scarfAttachPointGroup.setPosition(0.5f, 0.1f);
		scarfAttachPointGroup.setPosition(0f, 0f);
		
		this.bb = new Rectangle(getX(), getY(), PERFORMER_WIDTH*0.9f, PERFORMER_WIDTH*0.9f);
	}
	
/** One flat picture per pose, in the chosen jacket and on the chosen board. */
	private void buildPoses() {
		final ModelBuilder mb = new ModelBuilder();
		for (Pose each : Pose.values()) {
			final com.badlogic.gdx.graphics.g2d.TextureRegion picture = look(ARAsset.valueOf("P1_" + each.name()));
			final Image3D img = new Image3D(PERFORMER_WIDTH, PERFORMER_WIDTH, picture, mb);
			img.setName("P1_" + each.name());
			final Image3D old = poses.put(each, img);
			addActor(img);
			// The rider must stay readable at sunset and night: mostly its own colours (emissive), only a
			// little of the weather light (diffuse). The diffuse alpha still drives the pose fading.
			img.setColor(new Color(0.10f, 0.10f, 0.10f, old == null ? 1f : each == pose ? 1f : 0f));
			img.materials.get(0).set(
					new com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute(
							com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute.Emissive, picture),
					com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute.createEmissive(0.84f, 0.84f, 0.84f, 1f));
			if (old == null)
				img.addAction(Actions3D.fadeOut(0f)); // start hidden (alpha 0); setPose fades the active one in
			else
				old.remove();
		}
	}

	private float swayClock;
	private int swayShown = -1;
	private final PerfectSlopeDetector perfectSlope = new PerfectSlopeDetector();

	/** Knees and arms give a little as the board runs; also animates grind balance and mid-air tricks. */
	private void sway(float delta) {
		if (ardash.lato.Settings.isReduceMotion() || state.isCrashed() || !state.isStarted())
			return;
		final boolean animated = pose == Pose.RIDE || pose == Pose.GRIND
				|| pose == Pose.GRAB_NOSE || pose == Pose.GRAB_INDY || pose == Pose.GRAB_METHOD
				|| pose == Pose.VICTORY;
		if (!animated)
			return;
		// RIDE/GRIND: quicker at higher speed; grab/victory: steady 5 Hz bob
		final float rate = (pose == Pose.RIDE || pose == Pose.GRIND)
				? 4f + getSpeedPercentage() * 7f : 5f;
		swayClock += delta * rate;
		final int phase = (int) swayClock % ardash.lato.ui.RiderLook.SWAY;
		if (phase == swayShown)
			return;
		swayShown = phase;
		final int poseArtIndex = poseToArtIndex(pose);
		final com.badlogic.gdx.graphics.g2d.TextureRegion picture = ardash.lato.ui.RiderLook.sway(lookRider, lookBoard, poseArtIndex, phase);
		final Image3D img = poses.get(pose);
		for (com.badlogic.gdx.graphics.g3d.Material m : img.materials) {
			final com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute diffuse = (com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute) m
					.get(com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute.Diffuse);
			if (diffuse != null)
				diffuse.set(picture);
			final com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute glow = (com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute) m
					.get(com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute.Emissive);
			if (glow != null)
				glow.set(picture);
		}
	}

	/** Current slope angle in degrees (0 = flat, positive = downhill). Used by C10 PerfectSlopeDetector. */
	private float angleOnGround() {
		final com.badlogic.gdx.math.Vector2 v = getBody().getLinearVelocity();
		final float a = 360f - v.angle();
		return (a > 270f) ? 360f - a : (a < 90f ? a : 0f);
	}

	private static int poseToArtIndex(Pose p) {
		switch (p) {
		case GRIND:      return ardash.lato.ui.RiderLook.ART_GRIND;
		case GRAB_NOSE:  return ardash.lato.ui.RiderLook.ART_GRAB_NOSE;
		case GRAB_INDY:  return ardash.lato.ui.RiderLook.ART_GRAB_INDY;
		case GRAB_METHOD:return ardash.lato.ui.RiderLook.ART_GRAB_METHOD;
		case VICTORY:    return ardash.lato.ui.RiderLook.ART_VICTORY;
		default:         return ardash.lato.ui.RiderLook.ART_RIDE;
		}
	}

	/** The picture of a pose as this rider looks now. */
	public com.badlogic.gdx.graphics.g2d.TextureRegion look(ARAsset poseAsset) {
		return ardash.lato.ui.RiderLook.pose(lookRider, lookBoard, poseAsset);
	}

	/** Jacket, board and trail colour chosen in the garage. */
	public void setLook(int rider, int board, int trailColour) {
		trail = trailColour;
		spray.getTint().set(com.badlogic.gdx.graphics.Color.WHITE);
		if (rider == lookRider && board == lookBoard)
			return;
		lookRider = rider;
		lookBoard = board;
		buildPoses();
	}

	/** What the chosen board does: factors on the top speed, jump height and spin, and landing forgiveness. */
	public void setBoard(float speedCapFactor, float jumpFactor, float spinFactor, float gripDegrees) {
		speedCap = MAX_SPEED * speedCapFactor;
		boardJump = jumpFactor;
		boardSpin = spinFactor;
		boardGrip = gripDegrees;
	}

//	private float accum = 0;
//	private float step = 1/60f;
//	
	@SuppressWarnings("deprecation")
	public void act(float delta) {
		final float previousX = getX();
		final float previousY = getY();
//		accum += delta; 
//		while (accum >= step) {
//			System.out.println("d : "+state);
		super.act(delta);
		spared = Math.max(0f, spared - delta);
		grindCooldown = Math.max(0f, grindCooldown - delta);
		sway(delta);
		if (state.isStarted())
		{
			runtime += delta;
			timeInState += delta;
			// decay the active trick combo chain
			if (!state.isCrashed())
				getGameScreen().gm.tickCombo(delta);
		}
		
		if (state == PlayerState.DROPPED) {
			// he fell into a canyon: let the physics body keep falling, the sprite just follows
			syncWithBody();
			return;
		}

		if (state == PlayerState.GRINDING) {
			// sliding a rail: lock to the beam and drive forward at game speed, no ground-press
			// (a straight rail has no convexity, so pinning to it is safe - validated in phys-test).
			// leave it at the beam's end, or when the rider taps (an ollie off the rail).
			final Body body = getBody();
			final float bx = body.getPosition().x;
			grindDistance += Math.max(0f, bx - grindLastX); // the real metres ground (unit-safe)
			grindLastX = bx;
			if (bx >= railX2) {
				awardGrind(); // score for the slide (before the state change)
				grindCooldown = 0.35f;
				setState(PlayerState.INAIR); // off the end: back into the air, keeping the forward speed
				body.setLinearVelocity(getGroundSpeed(), 0f);
			} else if (isUserInputDown) {
				awardGrind(); // score, then an ollie off the rail (jump() flips the state to INAIR)
				grindCooldown = 0.35f;
				jump(JUMP_FORCE * boardJump * getGameScreen().gm.getPowers().jumpHeightFactor());
			} else {
				body.setLinearVelocity(getGroundSpeed(), 0f);
				body.setTransform(bx, railY + PERFORMER_WIDTH / 2f, 0f);
				setPose(Pose.GRIND); // F1: dedicated grind pose (low crouch, arms wide)
				setRotation(0f);
				setOriginY(0);
			}
			syncWithBody();
			return;
		}

		// rotation for the forward movement (ignored when in air)
		final float rotation = getRotation() < 0f ? getRotation() + 360f : getRotation();

		if (state.isInAir()) {
			// the physics engine moves the body (gravity), we only keep the horizontal speed in sync
			final float bodyVy = getBody().getLinearVelocity().y;

			// linear damping in air, otherwise the player is floating to far forward (unrealistic - he doesn't have a wing glider)
			setSpeed(speed-(1.1f*delta));
			getBody().setLinearVelocity(getGroundSpeed(), bodyVy);

			setOriginY(-PERFORMER_WIDTH/2f);

			//register landing
			// (the ContactListener calls land() when the body touches the ground again)

			// C2: grab — detect rising edge of input while airborne (new tap, not a held flip)
			final boolean risingEdge = isUserInputDown && !prevInputDown;
			if (risingEdge && spared <= 0f) {
				final String grab = ardash.lato.meta.Rules.grabType(getTimeInState());
				if (grab != null && pendingGrab == null) {
					pendingGrab = grab; // awarded at landing
					// F1: show the matching grab pose for 0.4 s
					if ("NOSE".equals(grab))        setPose(Pose.GRAB_NOSE);
					else if ("INDY".equals(grab))   setPose(Pose.GRAB_INDY);
					else                            setPose(Pose.GRAB_METHOD);
				}
			}

			// if input touch down rotate counter clockwise, otherwise rotate towards ground
			if (spared > 0f)
			{
				setPose(Pose.JUMP);
				setRotation(0f); // set down upright after a revival
			}
			else if (isUserInputDown)
			{
				setPose(Pose.RIDE); // TODO set to roll
				final float turn = ROTATION_SPEED*boardSpin*ardash.lato.Settings.flipFactor()*delta;
				rotateBy(turn);
				airSpin += turn; // count the deliberate spin for trick scoring
			}
			else
			{
				setPose(Pose.JUMP);
				float direction = rotation > 180 ? 1 : -1;
				rotateBy(ROTATION_SPEED*0.3f*direction*delta);
			}
		} else {
			// on ground: the physics engine keeps the body on the ground, we only drive it
			// (use the body position for the lookup, it is up to date after the physics step, the sprite is only synced at the end of this method)
			// the angle of the ground under the actor
			final float newRot = getGameScreen().waveDrawer.getAngleAtX(getX()+(PERFORMER_WIDTH/2f));
			
			// only reasonable values 275-360 and 0-85 (a terrain steeper than this cannot be ridden)
			final boolean reasonableAngle = (newRot > 0 && newRot < 89) || (newRot > 271 && newRot < 360);
			// unit vector in direction of the terrain (tangent), flat when the angle is not reasonable
			velocity.set(1f, 0f).setAngle(reasonableAngle ? newRot : 0f);
			
			final Body body = getBody();
			final float mass = body.getMassData().mass;
			// keep the game speed along the terrain: correct only the component in tangent direction,
			// the normal component (towards/away from the ground) is left to the physics engine
			final Vector2 vel = body.getLinearVelocity();
			final float vChange = getGroundSpeed() - vel.dot(velocity);
			body.applyLinearImpulse(velocity.x*mass*vChange, velocity.y*mass*vChange, body.getWorldCenter().x, body.getWorldCenter().y, true);
			// press the body towards the ground, so it doesn't float up on convex terrain (reduces jumpiness)
			final Vector2 pressDir = velocity.cpy().rotate90(-1);
			final float pressImpulse = mass * GROUND_PRESS * delta;
			body.applyLinearImpulse(pressDir.x*pressImpulse, pressDir.y*pressImpulse, body.getWorldCenter().x, body.getWorldCenter().y, true);
			
			// set rotation to what the ground is under the actor
			if (reasonableAngle)
				setRotation( newRot);
			
			// rotation point is at the feet when actor is on the ground
			setOriginY(0);

			// deeper snow spray the faster the performer carves (scaled down on lower quality)
			final float qf = ardash.lato.Settings.getQuality() == ardash.lato.Settings.QUALITY_LOW ? 0.35f
					: (ardash.lato.Settings.getQuality() == ardash.lato.Settings.QUALITY_MEDIUM ? 0.7f : 1f);
			if (trail != 0)
				ardash.lato.ui.RiderLook.trail(trail, runtime, spray.getTint());
			spray.setIntensity(Math.max(1, Math.round((3 + getSpeedPercentage() * 7f) * qf)));

			// check if the body has lost the ground (terrain goes suddenly down: canyon, ramp):
			// in that case don't force him onto the terrain, let the physics take over (airborne + gravity)
			// (use the body position, it is up to date after the physics step, the sprite is only synced at the end)
			final float heightUnderBody = getGameScreen().waveDrawer.getHeightAt(body.getPosition().x);
			final float heightDelta = (body.getPosition().y - PERFORMER_WIDTH/2f) - heightUnderBody;
			if (heightDelta > 0.5f) {
				setState(PlayerState.INAIR);
			}
			


			// accelerate on ground
			final float angleToGround = 360f - velocity.angle(); // 0 or 360 is horizontal, 90 is downward, 45 is ramp down forward
//			System.out.println(angleToGround);
			
			if (! state.isCrashed()) {
				if (angleToGround > 0)
				{
					if (angleToGround < 20f) // TODO adjust here. everything above this angle speeds up
					{
						setSpeed(speed-(1.1f*delta));
					}
					else if (angleToGround < 90f)
					{
						setSpeed(speed+(5.1f*delta));
					}
					else
					{
						setSpeed(speed-(1.1f*delta));
					}
				}

				if (isUserInputDown)
				{
					jump(JUMP_FORCE * boardJump * getGameScreen().gm.getPowers().jumpHeightFactor());
				}
			} else {
				// if crashed: break hard
				setSpeed(speed-(15.1f*delta));
			}

		}

		// C10: perfect-slope bonus (ground only, not crashed)
		if (!state.isInAir() && !state.isCrashed() && state.isStarted()) {
			final float slopeAngle = angleOnGround();
			perfectSlope.update(delta, getSpeedPercentage(), slopeAngle, getGameScreen().gm);
		} else if (state.isInAir()) {
			perfectSlope.reset();
		}

		// move sprite to world body
		syncWithBody();
		// C2: track previous input state for rising-edge grab detection
		prevInputDown = isUserInputDown;
//		//register landing
//		final float heightUnderActorBeforeForwardMovement = getGameScreen().waveDrawer.getHeightAt(getX()+(PERFORMER_WIDTH/2f));
//		if (state.isInAir() && getY()<heightUnderActorBeforeForwardMovement)
//		{
//			land();
//			getActions().clear();
//		}
//		
//		// rotation for the forward movement (ignored when in air)
//		final float rotation = getRotation() < 0f ? getRotation() + 360f : getRotation();
//		
//		// apply the speed into a direction of movement, which is the direction of the terrain, or straight forward (angle 0) when in air
//		velocity.set(1,1).setLength(speed).setAngle(state.isInAir() ? 0f : rotation);
//		final float deltaX = velocity.x;
//		moveBy(deltaX*delta, 0); // movement is product of time-delta and speed-delta
//
//		// accelerate on ground
//		if (! state.isInAir())
//		{
//			final float angleToGround = 360f - velocity.angle(); // 0 or 360 is horizontal, 90 is downward, 45 is ramp down forward
////			System.out.println(angleToGround);
//			if (angleToGround > 0)
//			{
//				if (angleToGround < 20f) // TODO adjust here. everything above this angle speeds up
//				{
//					setSpeed(speed-(1.1f*delta));
//				}
//				else if (angleToGround < 90f)
//				{
//					setSpeed(speed+(5.1f*delta));
//				}
//				else
//				{
//					setSpeed(speed-(1.1f*delta));
//				}
//			}
//		}
//
//		// at this stage the actor is already moved slightly forward and the speed is adjusted
//
//		
////		final float rotation = getRotation() < 0f ? getRotation() + 360f : getRotation();
//
//		float heightUnderActor = getGameScreen().waveDrawer.getHeightAt(getX()+(PERFORMER_WIDTH/2f));
//		float heightOfMe = getY();
//		if (! state.isInAir())
//		{
////			fake jump for sudden abyss
////			vspeed = heightOfMe - heightUnderActor;
////			if (vspeed > 0.2f)
////			{
//////				jump(0f);
//////				return;
////			}
//			
//			// rotation point is at the feet when actor is on the ground
//			setOriginY(0);
//
//			// we use setPosition instead of setY(), so setPosition can be overwritten for smoother movement
//			// set the height of the terrain under the actor if not in air
//			setPosition(getX(), heightUnderActor);
//
//			
//			// set rotation to what the ground is under the actor
//			setRotation( getGameScreen().waveDrawer.getAngleAtX(getX()+(PERFORMER_WIDTH/2f)));
//
//			// TODO continue review here
//			if (isUserInputDown)
//			{
//				jump(JUMP_FORCE);
//			}
//
//		}
//		else
//		{
//			setOriginY(-PERFORMER_WIDTH/2f);
//			
////			//register landing
////			final float heightUnderActorBeforeForwardMovement = getGameScreen().waveDrawer.getHeightAt(getX()+(PERFORMER_WIDTH/2f));
////			if (state.isInAir() && getY()<heightUnderActorBeforeForwardMovement)
////			{
////				land();
////				getActions().clear();
////			}
//			if (heightUnderActor > heightOfMe) // check if hit the ground
//			{
//				land();
//				getActions().clear();
//			}
//			
//			// if input touch down rotate counter clockwise, otherwise rotate towards ground
//			if (isUserInputDown)
//			{
//				setPose(Pose.RIDE); // TODO set to roll
//				rotateBy(ROTATION_SPEED*delta);
//			}
//			else
//			{
//				setPose(Pose.JUMP);
//				float direction = rotation > 180 ? 1 : -1;
//				rotateBy(ROTATION_SPEED*0.3f*direction*delta);
//			}
//		}

//		 accum -= step;
		
		if (! state.isCrashed()) {
			// smooth the speed for the camera (see camSpeedPercentage): the raw speed sawtooths
			// on every hill, and a camera lead/zoom following it would make the actor wobble on screen
			camSpeedPercentage = MathUtils.lerp(camSpeedPercentage, getSpeedPercentage(),
					1f - (float)Math.exp(-delta/CAM_SPEED_SMOOTHING));
			float newCamSpotX= MathUtils.lerp(MIN_CAM_SPOT_X, MAX_CAM_SPOT_X, camSpeedPercentage);
			newCamSpotX = MathUtils.clamp(newCamSpotX, MIN_CAM_SPOT_X, MAX_CAM_SPOT_X);
			tmpCam.set(getX() + newCamSpotX, getY()); // P3: reuse tmpCam instead of new Vector2
			if (getSpeed() == 0)
				tmpCam.y += 5f; // initially when standing, move cam above

			// before applying the new camspot, check if the difference is too big and go there smoothly
			final Vector2 diff = tmpCam.cpy().sub(camSpot);
			diff.clamp(0, getMaxCamSpeed());
			camSpot.add(diff);
			
		}
		
//		camSpot.set(newCamSpot);
			
		// inform listeners about new position
//		System.out.println("Performer is at: "+ getX() + ","+ getY());
		for (PerformerListener listener : listeners) {
			listener.onPositionChange(getX(), getY());

			if (!spray.hasParent())
				getStage().addActor(spray);
			spray.setPosition(getX(), getY());
			bb.setPosition(getX(), getY());
		}
		
	}
	
	private float getMaxCamSpeed() {
		return state.isStarted() ? (runtime > 1f ? 3.3f : 03.3f) : 0.03f;
	}
	
	public void setPose(Pose newPose) {
		if (this.pose == newPose)
			return;
		swayShown = -1; // force sway refresh on the new pose
		final Image3D old = poses.get(this.pose);
		final Image3D next = poses.get(newPose);
		this.pose = newPose;
		// swap at once: a cross-fade leaves the rider half transparent and doubled for a moment
		if (next != null) {
			next.clearActions();
			next.addAction(Actions3D.fadeIn(0f));
		}
		if (old != null && old != next) {
			old.clearActions();
			old.addAction(Actions3D.fadeOut(0f));
		}
	}
	
	public Pose getPose() {
		return pose;
	}
	
	public float getSpeed() {
		return speed;
	}

	public void setSpeed(float speed) {
		if (!state.isStarted())
			return;
		
		if (speed <=0f && state.isCrashed()) {
			this.speed = 0f;
			return;
		}
		
		if (speed < MIN_SPEED && !state.isCrashed())
			speed = MIN_SPEED;
		if (speed > speedCap)
			speed = speedCap;
		this.speed = speed;
		
		// inform listeners
		for (PerformerListener l : listeners) {
			l.onSpeedChanged(speed, getSpeedPercentage());
		}
	}

	/** How fast he really moves: the game speed, times the turbo boost while it runs. */
	public float getGroundSpeed() {
		return speed * getGameScreen().gm.getPowers().speedBoost();
	}

	public float getSpeedPercentage() {
		final float max = MAX_SPEED - MIN_SPEED;
		final float cur = speed - MIN_SPEED;

		if (cur <=0)
			return 0f;
		if (cur >=max)
			return 1f;

		return cur/max;
	}

	/** low-pass filtered speed percentage for camera use (lead offset + zoom), see {@link #camSpeedPercentage} */
	public float getCamSpeedPercentage() {
		return camSpeedPercentage;
	}

	public Vector2 getCamSpot() {
		return camSpot;
	}

	@Override
	public void onAmbientColorChangeTriggered(Color target, float seconds) {
//		ambientColorContainer.addAction(Actions.color(target, seconds));		
//
//		// performer is also emitting ambient light in ambient color
//		target = target.cpy();
//		target.mul(4f); // mul == brighter ==> so the actor doesn't become black but just a bit darker
//		getChild(0).addAction(Actions.color(target, seconds));
	}

	/**
	 * handle the only possible user input (on the game stage): touch anywhere on the screen
	 * @param down touch up or touch down
	 */
	public void userInput(boolean touchDown) {
		if (!state.isStarted())
		{
			startedAtX  = getX();
			setState(PlayerState.SLIDING);
			setPose(Pose.RIDE);
			perfectSlope.reset();
			return; // don't jump or rotate if game not started yet
//			setSpeed(MIN_SPEED);
//			getGameManager().setStarted(true);
		}
		
		isUserInputDown = touchDown;
//		if (!state.isInAir())
//		{
//			if (touchDown)
//			{
////				jump(2f);
//			}
//		}
		
	}
	
	@Override
	public float getRotation() {
		float rotation = super.getRotation();
		rotation %= 360f;
		if (rotation <0f)
			rotation = 360 + rotation;
		return rotation;
	}
	
	/**
	 * Jumps the performer by giving his physics body an impulse in the direction
	 * perpendicular to the terrain (upwards). A jumpforce of 0 just puts the performer
	 * into the air without any extra velocity (he only falls down because of gravity).
	 * @param jumpforce the jump height in meters (0 for a plain fall)
	 */
	/**
	 * C6: Glider activation — lifts the rider into a sustained soar for the duration of the
	 * GLIDER power-up. Full glide physics (reduced gravity, horizontal drift) are a later pass;
	 * this stub just pops the rider into the air and sets INAIR so they soar over obstacles.
	 */
	public void startGlide() {
		if (!state.isStarted() || state.isCrashed()) return;
		getBody().setLinearVelocity(getBody().getLinearVelocity().x, 5.5f); // gentle pop upward
		setState(PlayerState.INAIR);
		setPose(Pose.JUMP); // future pass: dedicated GLIDE pose
	}

	public void jump(float jumpforce) {
		if (state.isInAir())
			return;
		setState(PlayerState.INAIR);
		airSpin = 0f; // start counting trick rotation for this jump
		pendingGrab = null; // reset grab from previous jump
		prevInputDown = true; // jump tap = input was down; next frame it may still be, avoid false rising edge
		getGameScreen().gm.resetNearMissChain(); // C4: new jump breaks the near-miss chain

		if (jumpforce > 0f)
		{
			ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.JUMP); // sound hook (silent until audio registered)
			// the velocity needed to reach the given jump height (from energy: m*v^2/2 = m*g*h)
			final float jumpV = (float)Math.sqrt(2f * GRAVITY * jumpforce);
			// the direction perpendicular to the current movement (upwards)
			final Vector2 vel = getBody().getLinearVelocity().cpy();
			final Vector2 normal = vel.len() > 0.1f ? vel.cpy().nor().rotate90(1) : new Vector2(0f, 1f);
			getBody().setLinearVelocity(vel.x + normal.x*jumpV, vel.y + normal.y*jumpV);

			// take-off "pop": a quick vertical stretch at launch, then recover (game-feel)
			if (!ardash.lato.Settings.isReduceMotion())
				addAction(Actions3D.sequence(
						Actions3D.scaleTo(0.86f, 1.22f, 1f, 0.09f, Interpolation.pow2Out),
						Actions3D.scaleTo(1f, 1f, 1f, 0.14f)));
		}
	}

	/**
	 * Catch a rail and start grinding it. Called by {@link ardash.lato.actors3.Rail} when the rider is coming
	 * down onto the beam. Only from the air; snaps the body onto the rail top and drives it forward from there.
	 */
	public void startGrind(float x1, float x2, float top) {
		if (state != PlayerState.INAIR || grindCooldown > 0f)
			return;
		railX1 = x1;
		railX2 = x2;
		railY = top;
		grindDistance = 0f;
		grindAwarded = false;
		grindLastX = getBody().getPosition().x;
		setState(PlayerState.GRINDING);
		final Body body = getBody();
		body.setTransform(body.getPosition().x, railY + PERFORMER_WIDTH / 2f, 0f);
		body.setLinearVelocity(getGroundSpeed(), 0f);
		setRotation(0f);
		setPose(Pose.DUCK);
		ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.GRIND); // metal-on-rail hiss (silent until registered)
	}

	/** Pay out the trick score for the rail just ground, if it was a real slide. */
	private void awardGrind() {
		if (grindAwarded || grindDistance < 1f)
			return;
		grindAwarded = true;
		getGameScreen().gm.addTrickScore(Math.max(10, Math.round(grindDistance * 15f)), "GRIND");
	}
	
	/**
	 * touching down after a jump or fall. Called by the {@link ContactListener} when the
	 * physics body touches the ground again.
	 */
	public void land() {
		if (!state.isInAir())
			return; // already on the ground (eg. contact that was still there right after jumping)
		final float rotation = spared > 0f ? 0f : getRotation();
		final float airtime = getTimeInState(); // time spent airborne (captured before setState resets it)
//		System.out.println(rotation);

		if (rotation >=40f + boardGrip && rotation <= 190f) {
			crash(Pose.CRASH_ASS);
			setCauseOfDeath(Demise.LAND_ON_ASS);
		} else if (rotation >=190f && rotation <= 310f - boardGrip) {
			crash(Pose.CRASH_NOSE);
			setCauseOfDeath(Demise.LAND_ON_NOSE);
		} else {
			setState(PlayerState.DUCKING);
			setPose(Pose.DUCK);
			// satisfying landing impact: quick squash onto the ground, then recover (game-feel)
			if (!ardash.lato.Settings.isReduceMotion())
				addAction(Actions3D.sequence(
						Actions3D.scaleTo(1.18f, 0.80f, 1f, 0.07f),
						Actions3D.scaleTo(1f, 1f, 1f, 0.16f)));
			// snow burst puff on clean landing impact
			spray.burst(16);
			ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.LAND);
			ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.LAND); // sound hook

			final float slopeAngle = getGameScreen().waveDrawer.getAngleAtX(getX() + PERFORMER_WIDTH / 2f);
			final boolean isPerfect = ardash.lato.meta.Rules.isPerfectLanding(rotation, slopeAngle);
			final boolean isGood = !isPerfect && ardash.lato.meta.Rules.angleDifference(rotation, slopeAngle) <= ardash.lato.meta.Rules.GOOD_ANGLE;

			// C2: award a pending grab (if any) — bonus stacks with flip and landing grade
			if (pendingGrab != null) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.GRAB); // A3
				getGameScreen().gm.addTrickScore(ardash.lato.meta.Rules.grabPoints(pendingGrab), "GRAB " + pendingGrab);
				pendingGrab = null;
			}

			// reward tricks on a clean landing: full spins first, then a big-air bonus
			final int spins = ardash.lato.meta.Rules.spinCount(airSpin);
			if (spins >= 1) {
				// C3: a flip that ends parallel to the slope earns a perfect-landing bonus
				if (isPerfect)
					getGameScreen().gm.countPerfectLanding();
				getGameScreen().gm.addTrickScore(
						ardash.lato.meta.Rules.spinPoints(spins) + (isPerfect ? ardash.lato.meta.Rules.PERFECT_BONUS : 0),
						(isPerfect ? "PERFECT " : "") + ardash.lato.meta.Rules.spinName(spins));
			} else if (isPerfect && airtime >= 0.4f) {
				// C3: clean landing (no flip) but great angle — small "PERFECT LANDING" reward
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.PERFECT_LANDING); // A3
				getGameScreen().gm.countPerfectLanding();
				getGameScreen().gm.addTrickScore(ardash.lato.meta.Rules.PERFECT_BONUS, "PERFECT LANDING");
				getGameScreen().shake(0.08f, 0.12f); // F13: crisp thump on perfect landing
			} else if (isGood && airtime >= 0.4f) {
				// C3: decent angle landing — tiny "GOOD LANDING" reward to teach alignment
				getGameScreen().gm.addTrickScore(15, "GOOD LANDING");
			}
			if (airtime >= 1.2f) {
				getGameScreen().gm.addTrickScore(50, "BIG AIR");
				getGameScreen().shake(0.28f, 0.22f); // mild thump landing a big air
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BIG_AIR); // sound hook
			}
			// F11: landing camera nudge proportional to airtime (capped to avoid sickness)
			getGameScreen().landingNudge(Math.min(0.6f, airtime * 0.18f));
			airSpin = 0f;
			// C4: a clean landing resets the near-miss chain
			getGameScreen().gm.resetNearMissChain();
		}

		// when jumping and keeping it pressed, the "press" will continue to act and rotate the actor
		// on the other hand: when landing, while the screen is pressed it must not be registered as touch-down
		// so lets unregister the last touch down, in order to wait for the next touch down
		// this is important ie. for very close landing where user needs to touch down until last moment
		// but in no case we want "bouncing" because screen is still touched. A new jump requires a new touch.
		userInput(false);
	}
	
	/**
	 * Creates the physics body of the performer in the world of the stage he is on.
	 * The body is placed on the terrain under the performer, so the physics engine
	 * keeps him on the ground from the very beginning.
	 */
	public void enablePhysics() {
		final LatoStage3D stage = (LatoStage3D)getStage();
		if (stage.world == null)
			throw new RuntimeException("the physics world of the stage is not initialized, call LatoStage3D.enablePhysics() first");
		
		// First we create a body definition
		BodyDef bodyDef = new BodyDef();
		// We set our body to dynamic, for something like ground which doesn't move we would set it to StaticBody
		bodyDef.type = BodyType.DynamicBody;
		// Set our body's starting position in the world (center of the performer, on the terrain)
		float groundY = getY();
		try {
			groundY = getGameScreen().waveDrawer.getHeightAt(getX() + PERFORMER_WIDTH/2f);
		}
		catch (RuntimeException e) {
			// no terrain yet, use the current position
		}
		bodyDef.position.set(getX() + PERFORMER_WIDTH/2f, groundY + PERFORMER_WIDTH/2f);
		bodyDef.fixedRotation = true;
		
		// Create our body in the world using our body definition
		body = stage.world.createBody(bodyDef);
		body.setUserData(this);
		// this body is rendered with interpolation between physics states (see LatoStage3D)
		stage.renderBody = body;
		body.setLinearDamping(0.001f);
		body.setSleepingAllowed(false);
		// continuous collision detection, so the body doesn't tunnel through the ground at high speed
		body.setBullet(true);
		
		// Create a circle shape and set its radius to half the performer width
		CircleShape circle = new CircleShape();
		circle.setRadius(getWidth()/2f);
		
		// Create a fixture definition to apply our shape to
		FixtureDef fixtureDef = new FixtureDef();
		fixtureDef.shape = circle;
		fixtureDef.density = 1f;
		fixtureDef.friction = 0.1f; //0.94f;
		fixtureDef.restitution = 0.000001f; // no bouncing
		
		// Create our fixture and attach it to the body
		Fixture fixture = body.createFixture(fixtureDef);
		fixture.setUserData(this);
		
		// Remember to dispose of any shapes after you're done with them!
		// BodyDef and FixtureDef don't need disposing, but shapes do.
		circle.dispose();
	}
	
	public Body getBody() {
		return body;
	}
	
	/**
	 * copies the (interpolated) position from the physics body to the sprite. The interpolated
	 * position is between the last two physics states, so the sprite moves smoothly even in
	 * frames where the fixed-timestep physics ran 0 or 2 times (render rate != 60 Hz).
	 */
	private final Vector2 renderPos = new Vector2();
	private void syncWithBody() {
		final LatoStage3D stage = (LatoStage3D)getStage();
		final Vector2 p = stage.getRenderPosition(body, renderPos);
		setPosition(p.x - PERFORMER_WIDTH/2f, p.y - PERFORMER_WIDTH/2f);
	}

	/**
	 * This must be public. A crash can be triggered internally (ie. by landing nt on feet) and externally (ie. by hitting a stone)
	 * @param crashPose
	 */
	public void crash(Pose crashPose) {
		// already crashing? ignore repeat triggers — otherwise a second collision in the same instant schedules
		// a SECOND game-over dialog (and a second submitRunResult → doubled coin totals / best distance).
		if (getState().isCrashed())
			return;
		// invincible or shield: survive a rock (only stone causes — at this point the cause is already set for
		// stones [Stone.onCollision], whereas bad-landing/abyss crashes aren't, so this never leaves the
		// performer in an invalid airborne/limbo state). The stone marks itself collided right after, so it
		// won't re-trigger; stones are AABB-only, so the performer simply passes through.
		final Demise cause = getCauseOfDeath();
		if (spared > 0f && cause != Demise.DROP_IN_CANYON) {
			setCauseOfDeath(Demise.NONE);
			return;
		}
		if (cause == Demise.HIT_STONE || cause == Demise.LAND_ON_STONE) {
			final int saved = getGameScreen().gm.getPowers().absorbRockHit();
			if (saved >= 0) {
				setCauseOfDeath(Demise.NONE);
				getGameScreen().shake(0.25f, 0.2f);
				if (saved == ardash.lato.meta.PowerUps.SHIELD)
					getGameScreen().showTrickPopup(ardash.lato.utils.Txt.get("shield.save", "SHIELD!"));
				ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.LAND);
				return; // survive the rock
			}
		}
		userInput(false);
		setState(PlayerState.CRASHED);
		setPose(crashPose);
		ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.CRASH);
		ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.CRASH); // sound hook
		getGameScreen().triggerHitStop(0.09f); // punchy micro-freeze on impact (reduce-motion aware)
		getGameScreen().shake(0.7f, 0.45f);    // camera kick on crash
		getGameScreen().crashSilence();         // A4: music dips silent on impact
		// F7: slide deceleration → get-up pose at 0.9 s (before the 2 s results dialog)
		addAction(Actions3D.sequence(
				Actions3D.delay(0.9f),
				Actions3D.run(new Runnable() { @Override public void run() {
					if (getState().isCrashed() && speed < 1.5f) setPose(Pose.RIDE);
				}})));
		addAction(Actions3D.sequence(
				Actions3D.delay(2f),
				Actions3D.run(new Runnable() {
					@Override
					public void run() {
						// analytics: record what killed the run (balancing which hazards hurt most)
						ardash.lato.utils.Analytics.crash(getCauseOfDeath().name(), getTraveledDistanceMeters());
						// G10: victory pose for grade-3 (top-grade) runs
						if (getGameScreen().gm.getRunGrade(getTraveledDistanceMeters()) >= 3)
							setPose(Pose.VICTORY);
						if (getGameScreen().gm.isZen()) { // no card and no blur: bank the run and go again
							getGameScreen().gm.submitRunResult(getTraveledDistanceMeters(),
									getGameScreen().gm.getCoinsPickedUpThisRound());
							getGameScreen().restartRun(ardash.lato.screens.GameScreen.AFTER_PLAY);
							return;
						}
						final int offer = getGameScreen().gm.reviveOffer();
						if (offer != ardash.lato.meta.Revive.NOT_OFFERED) {
							final Runnable results = new Runnable() {
								public void run() {
									showResults();
								}
							};
							getGameScreen().offerRevive(offer, results);
							return;
						}
						showResults();
					}
				})
				));
	}

	private void showResults() {
						new GameOverDialog(getCauseOfDeath().toString(), getTraveledDistanceMeters()).show(getGameScreen().guiStage);
						
						//blurr background behind dialog
				        Zoomer sb = new Zoomer((int)(Gdx.graphics.getWidth() * 0.25f), (int)(Gdx.graphics.getHeight() * 0.25f) , Quality.VeryHigh);
				        sb.setBlurStrength(2);
						getGameScreen().postProcessor.addEffect( sb );
						
						// play sad music
//						SoundPlayer.swapMusicTo(MusicAsset.SAD);
				        MusicProvider.getInstance().fadeToMusic(A.getMusic(MusicAsset.SAD));
	}

	/** A second chance: set down on solid ground a little further on, upright and safe for a moment. */
	public void revive() {
		if (!state.isCrashed())
			return;
		final float x = getGameScreen().gm.tm.safeX(body.getPosition().x + 3f);
		body.setTransform(x, getGameScreen().waveDrawer.getHeightAt(x) + PERFORMER_WIDTH / 2f + 2.5f, 0f);
		body.setLinearVelocity(MIN_SPEED, 0f);
		clearActions();
		setScale(1f);
		setRotation(0f);
		airSpin = 0f;
		isUserInputDown = false;
		spared = 3f;
		setCauseOfDeath(Demise.NONE);
		setState(PlayerState.INAIR);
		setPose(Pose.JUMP);
		setSpeed(MIN_SPEED);
	}

	public void drop() {
		crash(Pose.CRASH_ASS);
		setState(PlayerState.DROPPED);
		// the physics body keeps falling down into the abyss on its own (gravity)
	}
	
	public PlayerState getState() {
		return state;
	}
	
	public void setState(PlayerState state) {
		if (this.state.equals(state))
			return;
		timeInState =0f;
		this.state = this.state.moveTo(state);
		if (state == PlayerState.SLIDING ||state == PlayerState.DUCKING) {
			spray.startEmitting();
		} else {
			spray.stopEmitting();
		}
	}
	
	public float getTimeInState() {
		return timeInState;
	}

	public void addListener (PerformerListener listener)
	{
		listeners.add(listener);
	}
	
	@Override
	public boolean isCulled(Camera3D cam) {
		return false;
	}
	
	@Override
	public void dispose() {
//		Disposables.gracefullyDisposeOf(snowSpray);
	}

	@Override
	public float getWidth() {
		return PERFORMER_WIDTH;
	}
	
	@Override
	public float getHeight() {
		return PERFORMER_WIDTH;
	}

	public Vector2 getScarfAttachPointInStageCoords() {
		scarfAttachPoint.set(0.5f, 0.f);
//		scarfAttachPointGroup.localToParentCoordinates(scarfAttachPoint);
		this.localToParentCoordinates(scarfAttachPoint);
//		System.out.println(scarfAttachPoint);
		return scarfAttachPoint;
	}
	
	public int getTraveledDistanceMeters() {
		if (!state.isStarted())
			return 0;
		float dist = getX()-startedAtX;
		return (int)dist;
	}
	
	public void setCauseOfDeath(Demise causeOfDeath) {
		this.causeOfDeath = causeOfDeath;
	}
	
	public Demise getCauseOfDeath() {
		return causeOfDeath;
	}
}
