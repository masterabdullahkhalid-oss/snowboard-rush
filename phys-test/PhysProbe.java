/*
 * Copyright (C) 2024 Andreas Redmer <ar-lato@abga.be>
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
 */

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.BodyDef.BodyType;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.Contact;
import com.badlogic.gdx.physics.box2d.ContactImpulse;
import com.badlogic.gdx.physics.box2d.Fixture;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.Manifold;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Headless regression probe for the Box2D ground-contact model used by
 * {@code ardash.lato.actors.Performer}. It mirrors, on a small synthetic course,
 * <em>exactly</em> the physics logic that is in the game, so that changing the
 * driving code in {@code Performer.act()} / {@code Performer.jump()} and the
 * ground-body construction in {@code LatoStage3D.addGroundToWorld()} can be
 * re-verified without running the whole game (no display needed).
 *
 * What is mirrored 1:1 from the game:
 *  - terrain bodies: one static quad per neighbouring sample pair every
 *    {@code DRAW_STEPS}, {@code GROUND_DEPTH} m deep, friction 0.0099, restitution 0.
 *    {@code ABYSS} (the canyon) gets <b>no</b> floor, just like in the game.
 *  - on-ground control ({@code Performer.act()}):
 *      (a) correct only the <b>tangent</b> velocity component towards the game
 *          speed via a linear impulse (the normal component is left to the solver)
 *      (b) a ground-press impulse ({@code GROUND_PRESS}) into the terrain normal
 *    The velocity is <b>never</b> overwritten wholesale while on ground.
 *  - jump ({@code Performer.jump()}): add a velocity component in the terrain
 *    normal with magnitude {@code sqrt(2*g*h)} where {@code h} is the jump
 *    <b>height</b> in meters ({@code JUMP_FORCE}).
 *  - drop-off ({@code Performer.act()}): the body is airborne when its bottom is
 *    more than {@code DROP_GAP} (0.5 m) above {@code heightAt(body.x)}.
 *  - landing ({@code ContactListener} + {@code Performer.land()}): a contact only
 *    re-grounds the body if it has been airborne for at least {@code 0.1 s}
 *    (the {@code timeInState >= 0.1f} guard). This matters: the Box2D contact
 *    object survives one or more frames after the body leaves the surface, so a
 *    naive "contact == on ground" check would register a false landing right
 *    after a jump.
 *
 * Course (flat ground with a jump, then a cliff into a canyon):
 * <pre>
 *   y=0   ┌─────────────────────────────────────┐  (jump at x=JUMP_X)
 *         │  flat 0..EDGE_X                     │
 *   ┄┄┄┄┄┄┴─────────────────────────────────────┴── death line (edge - DEATH_DROP)
 *   │                                             │  gap EDGE_X..FAR_X: ABYSS, no floor
 *   │                                             └────────────────── far side (not ridden)
 * </pre>
 *
 * Checks (exit code 0 = all pass):
 *   1. glued on flat ground while riding before the jump (gap to the surface small)
 *   2. the jump reaches about {@code JUMP_FORCE} meters above take-off
 *   3. the body leaves the cliff and falls into the canyon (crosses the death line
 *      while still horizontally over the gap, i.e. the gap has no physical floor)
 *
 * It then rides the Turbo and Super Jump power-ups, which only multiply the driven speed
 * ({@code PowerUps.TURBO_BOOST}) and the jump height ({@code PowerUps.SUPER_JUMP}):
 *   4. a super jump reaches 1.35 x the normal jump (+-8%)
 *   5. turbo rides 1.2 x faster (+-8%) and stays glued on the flat, also from top speed
 *   6. on a long run of convex hills at top speed with turbo the body never jams or sinks
 *
 * A fully upgraded best board ({@code Garage.JUMP_BONUS}, {@code Garage.SPEED_BONUS}) must stay small:
 *   7. it jumps about 10% higher at the most, and with turbo on top it still rides the hills without jamming
 *
 * Run with {@code ./run.sh} or {@code run.bat} (builds against the jars in the gradle cache).
 */
public class PhysProbe implements com.badlogic.gdx.physics.box2d.ContactListener {

	// ==== same values as Performer / LatoStage3D ====
	static final float PERFORMER_WIDTH = 1.85f;
	static final float R = PERFORMER_WIDTH / 2f;
	static final float GRAVITY = 9.80665f;                 // Performer.GRAVITY
	static final float MIN_SPEED = 9.3f;                    // Performer.MIN_SPEED (flat riding speed)
	static final float GROUND_PRESS = 50f;                  // Performer.GROUND_PRESS (m/s^2)
	static final float JUMP_FORCE = PERFORMER_WIDTH * 1.9f; // Performer.JUMP_FORCE (jump HEIGHT in m)
	static final float DROP_GAP = 0.5f;                     // Performer: bottom-gap threshold for INAIR
	static final float LAND_GUARD = 0.1f;                   // ContactListener: min airtime before land()
	static final float DRAW_STEPS = 0.5f;                   // WaveDrawer.DRAW_STEPS
	static final float GROUND_DEPTH = 50f;                  // LatoStage3D: quad depth below the surface

	static final float MAX_SPEED = 29.3f;                   // Performer.MAX_SPEED
	static final float TURBO_BOOST = 1.2f;                  // PowerUps.TURBO_BOOST
	static final float SUPER_JUMP = 1.35f;                  // PowerUps.SUPER_JUMP

	static final float BOARD_JUMP = 1.09f;                   // 1 + Garage.JUMP_BONUS
	static final float BOARD_SPEED = 1.06f;                  // 1 + Garage.SPEED_BONUS

	// ==== the scenario being ridden ====
	static float speed = MIN_SPEED;   // Performer.speed
	static float turbo = 1f;          // what turbo multiplies it by (ramps up over 1 s)
	static float turboTarget = 1f;
	static float jumpFactor = 1f;
	static boolean hills = false;     // course of convex hills instead of the flat with a cliff

	// ==== probe course ====
	static final float START_X = 10f;   // where the body starts
	static final float JUMP_X = 25f;    // where the probe makes the body jump (on the flat)
	static final float EDGE_X = 60f;    // the cliff edge / start of the ABYSS gap
	static final float FAR_X = 120f;    // the far side of the gap (not ridden, keeps the world bounded)
	static final float DEATH_DROP = 8.5f; // AbyssCollider: death this far below the edge

	static World world;
	static Body body;

	// ==== state (mirrors Performer's PlayerState + timeInState) ====
	static boolean onGround = true;
	static float timeInAir = 0f;

	// ==== measured results ====
	static float maxFlatGap = 0f;        // check 1: max gap to the surface while onGround, x < JUMP_X
	static float jumpTakeoffY = -1f;     // check 2: body y when the jump starts
	static float jumpApexY = -1f;        // check 2: highest body y during the jump
	static boolean jumped = false;
	static boolean jumpedLanded = false; // the jump arc is over (re-grounded)
	static boolean skipJump = false;
	static boolean verbose = false;
	static float flatSpeedSum, flatSpeedFrames;
	static final float HILLS_END = 600f;
	static float deepest = 0f;
	static int slowFrames = 0;
	static boolean fellIntoAbyss = false; // check 3: crossed the death line over the gap
	static float fellAtX = -1f;

	// ==== (C1) grind-rail scenario: a straight elevated rail the body lands on and grinds along ====
	static final float RAIL_X1 = 20f, RAIL_X2 = 45f, RAIL_Y = 1.2f; // the rail: flat, elevated over the ground
	static boolean grind = false;         // this run is the grind scenario (flat ground throughout, plus the rail)
	static boolean grinding = false;      // mirrors PlayerState.GRINDING
	static boolean enteredGrind = false;  // check 8: the body actually caught the rail
	static float grindDist = 0f;          // how far it rode the rail
	static boolean grindLandedAfter = false; // check 9: it left the rail and landed back on the ground (no crash)
	static boolean tapDrop = false;       // check 10: a tap drops off the rail early
	static float tapDropX = 0f;

	/** Ride one scenario from the start; leaves the measurements in the fields. */
	static void run(float rideSpeed, float boost, float jumps, boolean onHills) {
		speed = rideSpeed;
		turbo = 1f;
		turboTarget = boost;
		jumpFactor = jumps;
		hills = onHills;
		onGround = true;
		timeInAir = 0f;
		maxFlatGap = 0f;
		jumpTakeoffY = jumpApexY = fellAtX = -1f;
		jumped = onHills; // no jump on the hills
		deepest = 0f;
		slowFrames = 0;
		jumpedLanded = fellIntoAbyss = false;
		flatSpeedSum = flatSpeedFrames = 0f;
		grinding = enteredGrind = grindLandedAfter = false;
		grindDist = 0f;
		if (grind) {
			jumped = true; // the grind scenario does not use the test jump
		}

		world = new World(new Vector2(0f, -GRAVITY), true);
		world.setContactListener(new PhysProbe());

		buildGroundBodies();
		createPerformerBody();
		if (grind) {
			// start just before the rail, a touch above it, moving at game speed so it descends onto the rail
			onGround = false;
			body.setLinearVelocity(speed, 0f);
		}

		final float dt = 1f / 60f;
		for (int frame = 0; frame < 60 * 90; frame++) {
			control(dt);
			world.step(dt, 60, 20);
			afterStep(dt);
			if (fellIntoAbyss || body.getPosition().x > (hills ? HILLS_END : FAR_X + 20f)) {
				break;
			}
		}
	}

	public static void main(String[] args) {
		run(MIN_SPEED, 1f, 1f, false);
		float jumpHeight = jumpApexY - jumpTakeoffY;
		boolean ok1 = maxFlatGap <= 0.15f;
		boolean ok2 = jumped && jumpHeight >= JUMP_FORCE * 0.7f && jumpHeight <= JUMP_FORCE * 1.4f;
		boolean ok3 = fellIntoAbyss;

		System.out.println();
		System.out.println("results:");
		System.out.printf("  [check 1] max gap to the surface on the flat before the jump: %.3f m  -> %s (limit 0.15 m)%n",
				maxFlatGap, ok1 ? "PASS" : "FAIL");
		System.out.printf("  [check 2] jump height above take-off: %.2f m (JUMP_FORCE=%.2f m)  -> %s%n",
				jumpHeight, JUMP_FORCE, ok2 ? "PASS" : "FAIL");
		System.out.printf("  [check 3] fell into the canyon (death line crossed over the gap): %s%s  -> %s%n",
				fellIntoAbyss ? "yes" : "no",
				fellIntoAbyss ? String.format(" (at x=%.1f)", fellAtX) : "",
				ok3 ? "PASS" : "FAIL");

		// ---- power-ups ----
		run(MIN_SPEED, 1f, SUPER_JUMP, false);
		final float superRatio = (jumpApexY - jumpTakeoffY) / jumpHeight;
		boolean ok4 = jumped && Math.abs(superRatio / SUPER_JUMP - 1f) <= 0.08f && fellIntoAbyss;
		System.out.printf("  [check 4] super jump %.2f x the normal jump (want %.2f)  -> %s%n", superRatio,
				SUPER_JUMP, ok4 ? "PASS" : "FAIL");

		boolean ok5 = true;
		for (float base : new float[] { MIN_SPEED, MAX_SPEED }) {
			// no jump here: measure the ride itself
			skipJump = true;
			run(base, TURBO_BOOST, 1f, false);
			skipJump = false;
			final float ratio = flatSpeedSum / flatSpeedFrames / base;
			final boolean ok = Math.abs(ratio / TURBO_BOOST - 1f) <= 0.08f && maxFlatGap <= 0.15f && fellIntoAbyss;
			System.out.printf("  [check 5] turbo from %.1f m/s: %.2f x faster, gap %.3f m  -> %s%n", base, ratio,
					maxFlatGap, ok ? "PASS" : "FAIL");
			ok5 &= ok;
		}

		boolean ok6 = true;
		for (float[] ride : new float[][] { { MIN_SPEED, 1f }, { MAX_SPEED, 1f }, { MAX_SPEED, TURBO_BOOST } }) {
			run(ride[0], ride[1], 1f, true);
			final boolean ok = body.getPosition().x > HILLS_END && slowFrames < 15 && deepest > -0.3f;
			System.out.printf("  [check 6] hills at %.1f m/s x %.1f: reached %.0f m, deepest %.2f m, stuck frames %d  -> %s%n",
					ride[0], ride[1], body.getPosition().x, deepest, slowFrames, ok ? "PASS" : "FAIL");
			ok6 &= ok;
		}

		// ---- the best board there is ----
		run(MIN_SPEED, 1f, BOARD_JUMP, false);
		final float boardRatio = (jumpApexY - jumpTakeoffY) / jumpHeight;
		boolean ok7 = jumped && boardRatio <= 1.105f && fellIntoAbyss;
		run(MAX_SPEED * BOARD_SPEED, TURBO_BOOST, 1f, true);
		ok7 &= body.getPosition().x > HILLS_END && slowFrames < 15 && deepest > -0.3f;
		System.out.printf("  [check 7] best board: jump %.2f x, hills at %.1f m/s reached %.0f m, deepest %.2f m, "
				+ "stuck frames %d  -> %s%n", boardRatio, MAX_SPEED * BOARD_SPEED * TURBO_BOOST, body.getPosition().x,
				deepest, slowFrames, ok7 ? "PASS" : "FAIL");

		// ---- (C1) grind rail ----
		grind = true;
		tapDrop = false;
		run(MIN_SPEED, 1f, 1f, false);
		boolean ok8 = enteredGrind && grindDist >= 20f && grindLandedAfter;
		System.out.printf("  [check 8] caught the rail, ground it and landed: entered=%s, rode %.1f m, landed=%s  -> %s%n",
				enteredGrind, grindDist, grindLandedAfter, ok8 ? "PASS" : "FAIL");
		tapDrop = true;
		tapDropX = 33f;
		run(MIN_SPEED, 1f, 1f, false);
		boolean ok9 = enteredGrind && grindDist >= 10f && grindDist < 20f && grindLandedAfter;
		System.out.printf("  [check 9] a tap drops off the rail early: rode %.1f m (want 10-20), landed=%s  -> %s%n",
				grindDist, grindLandedAfter, ok9 ? "PASS" : "FAIL");
		grind = false;
		tapDrop = false;

		boolean ok = ok1 && ok2 && ok3 && ok4 && ok5 && ok6 && ok7 && ok8 && ok9;
		System.out.println(ok ? "RESULT: ALL CHECKS PASSED" : "RESULT: CHECKS FAILED");
		System.exit(ok ? 0 : 1);
	}

	// ==== mirrors Performer.act(): per-frame driving of the body ====
	static void control(float dt) {
		final Vector2 pos = body.getPosition();
		final float x = pos.x;
		turbo = turbo < turboTarget ? Math.min(turboTarget, turbo + (TURBO_BOOST - 1f) * dt) : turboTarget;

		// (C1) grind rail: catch the straight rail while airborne, then ride it until the end or a tap.
		// Driving is the tangent correction to game speed with NO ground-press (a straight rail needs none);
		// off the end or on a tap the body goes back into the air and falls to the ground.
		if (grind) {
			if (!grinding && !enteredGrind && !onGround && x >= RAIL_X1 && x <= RAIL_X2
					&& (pos.y - R) <= RAIL_Y + 0.15f && body.getLinearVelocity().y <= 0f) {
				grinding = true;
				enteredGrind = true;
				body.setTransform(x, RAIL_Y + R, 0f);
				body.setLinearVelocity(speed, 0f);
			}
			if (grinding) {
				grindDist += speed * dt;
				if (x >= RAIL_X2 || (tapDrop && x >= tapDropX)) {
					grinding = false;
					onGround = false;
					timeInAir = 0f;
					body.setLinearVelocity(speed, 0f);
				} else {
					body.setLinearVelocity(speed, 0f);
					body.setTransform(x, RAIL_Y + R, 0f);
				}
				return;
			}
		}

		if (onGround) {
			// terrain angle under the body (mirrors WaveDrawer.getAngleAtX -> 0..360)
			final float angle = angleAt(x);
			final boolean reasonable = (angle > 0 && angle < 89) || (angle > 271 && angle < 360);
			// unit vector along the terrain (flat when the angle is not reasonable)
			final Vector2 tangent = new Vector2(1f, 0f).setAngle(reasonable ? angle : 0f);

			final float mass = body.getMassData().mass;
			final Vector2 vel = body.getLinearVelocity();

			// (a) correct only the tangent component towards the game speed
			final float vChange = speed * turbo - vel.dot(tangent);
			body.applyLinearImpulse(tangent.x * mass * vChange, tangent.y * mass * vChange,
					body.getWorldCenter().x, body.getWorldCenter().y, true);

			// (b) press the body into the ground so it doesn't float up on convex terrain
			final Vector2 pressDir = tangent.cpy().rotate90(-1);
			final float pressImpulse = mass * GROUND_PRESS * dt;
			body.applyLinearImpulse(pressDir.x * pressImpulse, pressDir.y * pressImpulse,
					body.getWorldCenter().x, body.getWorldCenter().y, true);

			// the probe jumps once, on the flat (mirrors Performer.jump(JUMP_FORCE))
			if (!jumped && !skipJump && x >= JUMP_X) {
				jumpTakeoffY = pos.y;
				jumpApexY = pos.y;
				jump(JUMP_FORCE * jumpFactor);
				jumped = true;
				if (verbose) System.out.printf("event: JUMP at x=%.1f y=%.2f%n", x, pos.y);
				return; // in the game the state is INAIR now, the on-ground code below is skipped
			}

			// drop-off detection: body bottom more than DROP_GAP above the terrain -> airborne
			final float heightDelta = (pos.y - R) - heightAt(x);
			if (heightDelta > DROP_GAP) {
				onGround = false;
				timeInAir = 0f;
				if (verbose) System.out.printf("event: LIFT-OFF (gap > %.1f m) at x=%.1f%n", DROP_GAP, x);
			}
		} else {
			// in the air: the engine applies gravity; we only keep the horizontal speed
			// (mirrors Performer.act(): setLinearVelocity(speed, bodyVy))
			timeInAir += dt;
			body.setLinearVelocity(speed * turbo, body.getLinearVelocity().y);
			// track the jump apex while we are still inside the jump arc
			if (jumped && !jumpedLanded && pos.y > jumpApexY) {
				jumpApexY = pos.y;
			}
		}
	}

	// ==== mirrors Performer.jump(float jumpforce) ====
	static void jump(float jumpforce) {
		// the game sets the state to INAIR inside jump() itself
		onGround = false;
		timeInAir = 0f;
		final Vector2 vel = body.getLinearVelocity().cpy();
		final Vector2 normal = vel.len() > 0.1f ? vel.cpy().nor().rotate90(1) : new Vector2(0f, 1f);
		final float jumpV = (float) Math.sqrt(2f * GRAVITY * jumpforce);
		body.setLinearVelocity(vel.x + normal.x * jumpV, vel.y + normal.y * jumpV);
	}

	// ==== called after every world.step: measurements ====
	static void afterStep(float dt) {
		final Vector2 pos = body.getPosition();
		if (hills) {
			deepest = Math.min(deepest, (pos.y - R) - heightAt(pos.x));
			if (pos.x > START_X + 20f && body.getLinearVelocity().x < speed * 0.5f) {
				slowFrames++;
			}
			return;
		}
		if (grind) {
			if (!grinding && onGround && pos.x > RAIL_X2) {
				grindLandedAfter = true;
			}
			return;
		}
		// actual speed once turbo is fully up
		if (onGround && pos.x > JUMP_X && pos.x < EDGE_X - 2f) {
			flatSpeedSum += body.getLinearVelocity().x;
			flatSpeedFrames++;
		}

		// check 1: gap to the surface while riding on the flat before the jump
		if (onGround && !jumped && pos.x < EDGE_X - 1f) {
			final float gap = (pos.y - R) - heightAt(pos.x);
			if (gap > maxFlatGap) {
				maxFlatGap = gap;
			}
		}

		// check 3: crossed the death line while still horizontally over the gap
		if (!fellIntoAbyss && pos.x > EDGE_X && pos.x < FAR_X && (pos.y - R) < -DEATH_DROP) {
			fellIntoAbyss = true;
			fellAtX = pos.x;
			if (verbose) System.out.printf("event: ABYSS (game over) at x=%.1f y=%.2f%n", pos.x, pos.y);
		}
	}

	// ==== mirrors ContactListener.beginContact -> Performer.land() ====
	@Override
	public void beginContact(Contact contact) {
		// (the performer fixture is the only non-terrain fixture in this world)
		if (!onGround && timeInAir >= LAND_GUARD) {
			onGround = true;
			if (jumped && !jumpedLanded) {
				jumpedLanded = true; // the jump arc is over
			}
			if (verbose) System.out.printf("event: LAND at x=%.1f y=%.2f (airtime %.2f s)%n",
					body.getPosition().x, body.getPosition().y, timeInAir);
		}
	}

	@Override
	public void endContact(Contact contact) {
	}

	@Override
	public void preSolve(Contact contact, Manifold oldManifold) {
	}

	@Override
	public void postSolve(Contact contact, ContactImpulse impulse) {
	}

	// ==== mirrors WaveDrawer.getHeightAt: the terrain surface, -1000 over the ABYSS ====
	static float heightAt(float x) {
		if (hills) {
			return hillHeight(x);
		}
		if (grind) {
			return 0f; // the grind course is flat ground throughout (the rail is handled kinematically)
		}
		if (x < EDGE_X) {
			return 0f; // flat ground
		}
		if (x < FAR_X) {
			return -1000f; // the canyon: no floor (the game's AbyssCollider owns this zone)
		}
		return -DEATH_DROP; // the far side, low enough that the death line is meaningful
	}

	// ==== mirrors WaveDrawer.getAngleAtX (Vector2.angle() -> 0..360) ====
	static float angleAt(float x) {
		final float h1 = heightAt(x);
		final float h2 = heightAt(x + 0.1f);
		float a = (float) Math.toDegrees(Math.atan2(h2 - h1, 0.1f)); // downhill = 271..360, as in the game
		if (a < 0) {
			a += 360f;
		}
		return a;
	}

	// ==== mirrors LatoStage3D.addGroundToWorld(): one static quad per sample pair,
	//      nothing under the ABYSS gap (the canyon has no physical floor) ====
	static void buildGroundBodies() {
		final List<Float> pp = new ArrayList<Float>();
		if (hills) {
			for (float x = 0f; x <= HILLS_END + 60f; x += DRAW_STEPS) {
				addPoint(pp, x, hillHeight(x));
			}
		} else if (grind) {
			// flat ground all the way: the body rides in, rides the rail (kinematic), lands and rides out
			for (float x = 0f; x <= FAR_X + 50f; x += DRAW_STEPS) {
				addPoint(pp, x, 0f);
			}
		} else {
		// surface points for the flat ground, sampled every DRAW_STEPS
		for (float x = 0f; x <= EDGE_X; x += DRAW_STEPS) {
			addPoint(pp, x, 0f);
		}
		// the far side of the gap (below the death line) keeps the world bounded
		for (float x = FAR_X; x <= FAR_X + 30f; x += DRAW_STEPS) {
			addPoint(pp, x, -DEATH_DROP);
		}
		}
		for (int i = 0; i + 3 < pp.size(); i += 2) {
			final float x1 = pp.get(i), y1 = pp.get(i + 1);
			final float x2 = pp.get(i + 2), y2 = pp.get(i + 3);
			if (x2 <= x1) {
				continue;
			}
			// skip any quad that would span the gap (no floor in the canyon); the grind course is all floor
			if (!hills && !grind && x1 < FAR_X && x2 > EDGE_X) {
				continue;
			}
			BodyDef bd = new BodyDef();
			bd.type = BodyType.StaticBody;
			bd.position.set(0f, 0f);
			Body b = world.createBody(bd);
			PolygonShape ps = new PolygonShape();
			ps.set(new float[] { x1, y1, x1, y1 - GROUND_DEPTH, x2, y2 - GROUND_DEPTH, x2, y2 });
			Fixture f = b.createFixture(ps, 0f);
			f.setRestitution(0f);
			f.setFriction(0.0099f);
			ps.dispose();
			b.setUserData(x1);
		}
	}

	/** The game's Hill again and again: a pow2 downhill ending at twice its nominal 15 degrees, then a flat. */
	static float hillHeight(float x) {
		final float length = 12f, drop = length * (float) Math.tan(Math.toRadians(30)) / 2f, flat = 22f;
		final float at = x - 20f;
		if (at <= 0f) {
			return 0f;
		}
		final int n = (int) (at / (length + flat));
		final float t = Math.min(1f, (at - n * (length + flat)) / length);
		return -drop * (n + t * t);
	}

	static void addPoint(List<Float> pp, float x, float y) {
		if (!pp.isEmpty() && pp.get(pp.size() - 2) == x) {
			return;
		}
		pp.add(x);
		pp.add(y);
	}

	// ==== mirrors Performer.enablePhysics() ====
	static void createPerformerBody() {
		BodyDef bodyDef = new BodyDef();
		bodyDef.type = BodyType.DynamicBody;
		if (grind)
			bodyDef.position.set(RAIL_X1 - 2f, RAIL_Y + R + 0.25f); // above the rail, falling onto it
		else
			bodyDef.position.set(START_X, R);
		bodyDef.fixedRotation = true;
		body = world.createBody(bodyDef);
		body.setLinearDamping(0.001f);
		body.setSleepingAllowed(false);
		body.setBullet(true);
		CircleShape c = new CircleShape();
		c.setRadius(R);
		FixtureDef fd = new FixtureDef();
		fd.shape = c;
		fd.density = 1f;
		fd.friction = 0.1f;
		fd.restitution = 0.000001f;
		body.createFixture(fd);
		c.dispose();
		body.setUserData(new Object()); // stands in for the Performer instance in the game
	}
}
