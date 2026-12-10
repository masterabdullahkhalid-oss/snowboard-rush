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
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.Contact;
import com.badlogic.gdx.physics.box2d.ContactImpulse;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.Manifold;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Measures the frame-to-frame position/velocity oscillation of the performer body
 * while riding real-shaped terrain (like ardash.lato.terrain.Hill: a pow2 convex
 * downhill of 5-15 deg over 5-15 m, followed by a flat of 2*L*cos(deg)) at
 * different game speeds. Diagnostic, no pass/fail exit code (see README.md).
 *
 * Usage: java WaveRide [speed] [groundStep] [press] [pressGate] [angleLag] [dyn] [pin] [traceX0 traceX1]
 *   speed      default 29.3 (m/s, Performer.MAX_SPEED)
 *   groundStep default 0.5 (m, the quad sampling used by LatoStage3D.addGroundToWorld)
 *   press      default 50 (m/s^2, Performer.GROUND_PRESS); pressGate 0 = always press
 *   angleLag   sample the driving angle N frames behind the body (game uses the sprite, 1 frame behind)
 *   dyn        use the game's dynamic speed model (brake on flats, +5.1/s on steep slopes)
 *   pin        post-step kinematic pin (smooth, but jams on convex bumps - see AGENTS.md)
 *
 * Control logic mirrors Performer.act() 1:1 (tangent correction + ground press,
 * airborne state above 0.5 m gap, contact-based landing with 0.1 s guard).
 */
public class WaveRide implements com.badlogic.gdx.physics.box2d.ContactListener {

	static final float PERFORMER_WIDTH = 1.85f;
	static final float R = PERFORMER_WIDTH / 2f;
	static final float GRAVITY = 9.80665f;
	static final float GROUND_PRESS = 50f;
	static final float DROP_GAP = 0.5f;
	static final float LAND_GUARD = 0.1f;
	static final float GROUND_DEPTH = 50f;
	static final float DT = 1f / 60f;

	static World world;
	static Body body;
	static boolean onGround = true;
	static float timeInAir = 0f;
	static boolean TRACE = false;
	static float TX0 = 0f, TX1 = 0f;
	static float PRESS = GROUND_PRESS;
	/** only apply the press when the body is more than this far above the surface (0 = always press) */
	static float PRESS_GATE = 0f;
	/**
	 * hybrid mode: while on ground, pin the body exactly onto the surface and set the
	 * velocity exactly along the tangent at game speed (no impulses). The physics engine
	 * only drives the airborne phase (gravity, landing).
	 */
	static boolean PIN_ON_GROUND = false;
	static float LAST_DRIVE_SPEED = 0f;
	/** penetration (m) below which the pin snaps the body onto the surface instantly,
	 *  above which it eases out over a few frames (soft landing, like the solver would) */
	static final float PIN_SOFT_LIMIT = 0.03f;

	// ==== the course: list of (fromX, fromY, toX, toY, isPow2) ====
	static List<float[]> segs = new ArrayList<float[]>();
	static float courseEndX = 0f;

	static final int WARMUP = 120; // frames
	static final int RUN = 1200;   // frames (~20 s)
	static float[] dxArr;
	static float[] xArr; // body x at each recorded frame
	static float[] angArr; // terrain angle (deg) at each recorded frame
	static float[] expDxArr; // expected dx if the body moved exactly at drive speed along the tangent
	static int dxCount = 0;
	static float lastExpDx = 0f;
	// sample the driving angle at the body's position minus this many frames of movement
	// (the game samples it at the *sprite* position, which lags the body by one frame)
	static int ANGLE_LAG_FRAMES = 0;
	static float lastX;
	static float maxGap = 0f;
	static int gapFrames = 0;   // frames with gap > 0.05
	static int inAirFrames = 0; // frames in airborne state
	static float vxMin = 1e9f, vxMax = -1e9f;
	static float dxMean, dxMaxDev;

	public static void main(String[] args) {
		// args: [speed] [groundStep] [press] [gate] [traceX0 traceX1]
		final float speed = args.length > 0 ? Float.parseFloat(args[0]) : 29.3f;
		final float groundStep = args.length > 1 ? Float.parseFloat(args[1]) : 0.5f;
		PRESS = args.length > 2 ? Float.parseFloat(args[2]) : GROUND_PRESS;
		PRESS_GATE = args.length > 3 ? Float.parseFloat(args[3]) : 0f;
		ANGLE_LAG_FRAMES = args.length > 4 ? Integer.parseInt(args[4]) : 0;
		// args: [speed] [groundStep] [press] [gate] [angLag] [dyn] [pin] [tx0 tx1]
		int ai = 5;
		while (ai < args.length && (args[ai].equals("dyn") || args[ai].equals("pin"))) {
			if (args[ai].equals("dyn")) DYNAMIC_SPEED = true;
			if (args[ai].equals("pin")) PIN_ON_GROUND = true;
			ai++;
		}
		// optional: trace frames where body x is in [tx0, tx1]
		final boolean trace = ai + 1 < args.length;
		TRACE = trace;
		TX0 = trace ? Float.parseFloat(args[ai]) : 0f;
		TX1 = trace ? Float.parseFloat(args[ai + 1]) : 0f;

		buildCourse();

		world = new World(new Vector2(0f, -GRAVITY), true);
		world.setContactListener(new WaveRide());
		buildGroundBodies(groundStep);

		BodyDef bodyDef = new BodyDef();
		bodyDef.type = BodyDef.BodyType.DynamicBody;
		bodyDef.position.set(10f, heightAt(10f) + R);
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

		dxArr = new float[RUN];
		xArr = new float[RUN];
		angArr = new float[RUN];
		expDxArr = new float[RUN];
		lastX = body.getPosition().x;
		gameSpeed = speed;

		for (int frame = 0; frame < WARMUP + RUN; frame++) {
			f = frame;
			xHist[xHistPos % 8] = body.getPosition().x;
			xHistPos++;
			control(DT, speed);
			world.step(DT, 60, 20);
			afterStep(speed);
			if (body.getPosition().x > courseEndX - 5f)
				break;
		}

		// statistics: the deviation is measured against the per-frame EXPECTED dx
		// (drive speed along the local tangent), so a legitimately changing game speed
		// does not count as jitter
		double sum = 0;
		for (int i = 0; i < dxCount; i++) sum += dxArr[i];
		dxMean = (float) (sum / dxCount);
		for (int i = 0; i < dxCount; i++)
			dxMaxDev = Math.max(dxMaxDev, expDxArr[i] > 0f
					? Math.abs(dxArr[i] - expDxArr[i])
					: Math.abs(dxArr[i] - dxMean));

		System.out.printf("course: %.0f m | speed: %.1f m/s | ground step: %.2f m | frames: %d%n",
				courseEndX, speed, groundStep, dxCount);
		System.out.printf("  mean dx/frame:        %.4f m%n", dxMean);
		System.out.printf("  max |dx - expected|:  %.4f m  (%.1f%% of body length %.2f m)%n",
				dxMaxDev, 100f * dxMaxDev / PERFORMER_WIDTH, PERFORMER_WIDTH);
		System.out.printf("  vx range:             %.2f .. %.2f m/s (spread %.2f m/s)%n", vxMin, vxMax, vxMax - vxMin);
		System.out.printf("  max gap to surface:   %.3f m   (frames with gap>0.05: %d = %.1f%%, airborne-state frames: %d = %.1f%%)%n",
				maxGap, gapFrames, 100f * gapFrames / dxCount, inAirFrames, 100f * inAirFrames / dxCount);

		// deviation, split by how flat the terrain is right there
		float flat = 0f, slope = 0f, end = 0f;
		int nFlat = 0, nSlope = 0, nEnd = 0;
		for (int i = 0; i < dxCount; i++) {
			final float dev = expDxArr[i] > 0f ? Math.abs(dxArr[i] - expDxArr[i]) : Math.abs(dxArr[i] - dxMean);
			final float a = angArr[i]; // degrees, 0 = flat, 271..360 = downhill
			final float slopeDeg = a <= 180f ? a : a - 360f; // 0 = flat, >0 = downhill
			if (slopeDeg < 2f) { flat = Math.max(flat, dev); nFlat++; }
			else if (slopeDeg > 20f) { slope = Math.max(slope, dev); nSlope++; }
			else { end = Math.max(end, dev); nEnd++; }
		}
		System.out.printf("  max dev where flat(<2deg):  %.4f m  (%.1f%% body) over %d frames%n", flat, 100f*flat/PERFORMER_WIDTH, nFlat);
		System.out.printf("  max dev where steep(>20deg):%.4f m  (%.1f%% body) over %d frames%n", slope, 100f*slope/PERFORMER_WIDTH, nSlope);
		System.out.printf("  max dev where mild(2-20deg):%.4f m  (%.1f%% body) over %d frames%n", end, 100f*end/PERFORMER_WIDTH, nEnd);

		// the 5 frames with the biggest deviation
		Integer[] idx = new Integer[dxCount];
		for (int i = 0; i < dxCount; i++) idx[i] = i;
		java.util.Arrays.sort(idx, (a, b) -> Float.compare(devOf(b), devOf(a)));
		System.out.println("  top deviating frames:");
		for (int k = 0; k < Math.min(5, dxCount); k++) {
			final int i = idx[k];
			System.out.printf("    f=%d x=%.2f angle=%.1f deg  dx=%.4f expected=%.4f (dev %+.4f)%n",
					WARMUP + i, xArr[i], angArr[i], dxArr[i], expDxArr[i], devOf(i));
		}
	}

	static float devOf(int i) {
		return expDxArr[i] > 0f ? dxArr[i] - expDxArr[i] : dxArr[i] - dxMean;
	}

	// ==== mirrors Performer.act() (on-ground driving / airborne) ====
	static float[] xHist = new float[8];
	static int xHistPos = 0;
	// mirrors the game's dynamic speed variable (accelerates on steep slopes, brakes on gentle ones)
	static boolean DYNAMIC_SPEED = false;
	static float gameSpeed;

	static void control(float dt, float speed) {
		final Vector2 pos = body.getPosition();
		if (onGround) {
			final float angle = angleAt(pos.x);
			final boolean reasonable = (angle > 0 && angle < 89) || (angle > 271 && angle < 360);
			final Vector2 tangent = new Vector2(1f, 0f).setAngle(reasonable ? angle : 0f);
			// the game's speed model (Performer.act(): angleToGround < 20 -> -1.1/s, 20..90 -> +5.1/s)
			float driveSpeed = speed;
			if (DYNAMIC_SPEED) {
				final float angleToGround = 360f - tangent.angle();
				if (angleToGround > 0) {
					if (angleToGround < 20f) gameSpeed -= 1.1f * dt;
					else if (angleToGround < 90f) gameSpeed += 5.1f * dt;
					else gameSpeed -= 1.1f * dt;
					gameSpeed = Math.max(9.3f, Math.min(29.3f, gameSpeed));
					driveSpeed = gameSpeed;
				}
			}
			// what the body's x movement should be this frame if it follows the surface at drive speed
			lastExpDx = driveSpeed * dt * tangent.x;
			LAST_DRIVE_SPEED = driveSpeed;

			if (PIN_ON_GROUND) {
				// the pinning happens after the step (pinAfterStep); the drop-off check
				// still has to run (cliff edge: the surface fell away below the body)
				final float heightDelta = (pos.y - R) - heightAt(pos.x);
				if (heightDelta > DROP_GAP) {
					onGround = false;
					timeInAir = 0f;
				}
				return; // no impulses on ground in pin mode
			}

			final float mass = body.getMassData().mass;
			final Vector2 vel = body.getLinearVelocity();
			final float vChange = driveSpeed - vel.dot(tangent);
			body.applyLinearImpulse(tangent.x * mass * vChange, tangent.y * mass * vChange,
					body.getWorldCenter().x, body.getWorldCenter().y, true);
			// gap of the body bottom to the surface (the game computes this too, for drop-off detection)
			final float heightDelta = (pos.y - R) - heightAt(pos.x);
			// press only when the body is starting to lose contact (or always, if no gate)
			if (PRESS_GATE <= 0f || heightDelta > PRESS_GATE) {
				final Vector2 pressDir = tangent.cpy().rotate90(-1);
				final float pressImpulse = mass * PRESS * dt;
				body.applyLinearImpulse(pressDir.x * pressImpulse, pressDir.y * pressImpulse,
						body.getWorldCenter().x, body.getWorldCenter().y, true);
			}

			if (heightDelta > DROP_GAP) {
				onGround = false;
				timeInAir = 0f;
			}
		} else {
			timeInAir += dt;
			if (DYNAMIC_SPEED) gameSpeed -= 1.1f * dt; // the game brakes in the air too
			lastExpDx = (DYNAMIC_SPEED ? gameSpeed : speed) * dt;
			body.setLinearVelocity(DYNAMIC_SPEED ? gameSpeed : speed, body.getLinearVelocity().y);
		}
	}

	/**
	 * Post-step pinning (runs after world.step, before the position is rendered):
	 * check for drop-off, then put the body back on the surface and set the velocity
	 * exactly along the local tangent at drive speed.
	 */
	static void pinAfterStep() {
		if (!PIN_ON_GROUND || !onGround)
			return;
		final Vector2 pos = body.getPosition();
		final float h = heightAt(pos.x);
		final float gap = (pos.y - R) - h;
		if (TRACE && pos.x >= TX0 && pos.x <= TX1)
			System.out.printf("  PIN pre: x=%.3f y=%.3f v=(%.3f,%+.3f) gap=%+.4f h=%.4f%n",
					pos.x, pos.y, body.getLinearVelocity().x, body.getLinearVelocity().y, gap, h);
		// the ground fell away (cliff edge, abyss): let physics take over
		if (gap > DROP_GAP) {
			onGround = false;
			timeInAir = 0f;
			return;
		}
		final float angle = angleAt(pos.x);
		final boolean reasonable = (angle > 0 && angle < 89) || (angle > 271 && angle < 360);
		final Vector2 tangent = new Vector2(1f, 0f).setAngle(reasonable ? angle : 0f);
		final Vector2 normal = tangent.cpy().rotate90(1); // away from the ground
		final float targetY = h + normal.y * R;
		if (gap > PIN_SOFT_LIMIT) {
			// deep penetration (hill end): ease out part of it, the rest over the next frames
			body.setTransform(new Vector2(pos.x, pos.y + (targetY - pos.y) * 0.4f), 0f);
		} else {
			body.setTransform(new Vector2(pos.x, targetY), 0f);
		}
		body.setLinearVelocity(LAST_DRIVE_SPEED * tangent.x, LAST_DRIVE_SPEED * tangent.y);
		if (TRACE && pos.x >= TX0 && pos.x <= TX1)
			System.out.printf("  PIN post: v=(%.3f, %.3f) y=%.4f%n",
					body.getLinearVelocity().x, body.getLinearVelocity().y, body.getPosition().y);
	}

	static void afterStep(float speed) {
		pinAfterStep();
		final Vector2 pos = body.getPosition();
		final float vx = body.getLinearVelocity().x;
		if (TRACE && pos.x >= TX0 && pos.x <= TX1) {
			final float gap = (pos.y - R) - heightAt(pos.x);
			System.out.printf("f=%4d x=%9.3f y=%8.3f gap=%7.3f vx=%7.3f vy=%7.3f %s%n",
					f, pos.x, pos.y, gap, vx, body.getLinearVelocity().y, onGround ? "ground" : "AIR");
		}
		vxMin = Math.min(vxMin, vx);
		vxMax = Math.max(vxMax, vx);
		final float gap = (pos.y - R) - heightAt(pos.x);
		maxGap = Math.max(maxGap, gap);
		if (gap > 0.05f) gapFrames++;
		if (!onGround) inAirFrames++;
		if (frameNo() >= WARMUP && dxCount < dxArr.length) {
			dxArr[dxCount] = pos.x - lastX;
			xArr[dxCount] = pos.x;
			angArr[dxCount] = angleAt(pos.x);
			expDxArr[dxCount] = lastExpDx;
			dxCount++;
		}
		lastX = pos.x;
	}

	static int f = 0;
	static int frameNo() {
		return f;
	}

	// called from the loop below via world.step? no - we count frames manually:
	// (hooked in main via a static int incremented before control())

	// ==== landing (ContactListener -> Performer.land() with guard) ====
	@Override
	public void beginContact(Contact contact) {
		if (!onGround && timeInAir >= LAND_GUARD) {
			onGround = true;
		}
	}

	@Override
	public void endContact(Contact c) {}
	@Override
	public void preSolve(Contact c, Manifold m) {}
	@Override
	public void postSolve(Contact c, ContactImpulse i) {}

	// ==== course: flat 2*L*cos + pow2 hill L at angle, like Hill.java ====
	static void buildCourse() {
		float x = 0f, y = 0f;
		float[][] hills = {
			{10f, 10f}, {5f, 15f}, {15f, 5f}, {10f, 10f}, {5f, 15f}, {15f, 5f}, {10f, 10f}, {5f, 15f},
		};
		for (float[] h : hills) {
			final float L = h[0], deg = h[1];
			final float cos = (float) Math.cos(Math.toRadians(deg));
			final float sin = (float) Math.sin(Math.toRadians(deg));
			// flat
			addSeg(x, y, x + 2f * L * cos, y, false);
			x += 2f * L * cos;
			// pow2 downhill
			addSeg(x, y, x + L * cos, y - L * sin, true);
			x += L * cos;
			y -= L * sin;
		}
		// final flat to give the body a runway at the end
		addSeg(x, y, x + 30f, y, false);
		courseEndX = x + 30f;
	}

	static void addSeg(float fx, float fy, float tx, float ty, boolean pow2) {
		segs.add(new float[]{fx, fy, tx, ty, pow2 ? 1f : 0f});
	}

	static float heightAt(float x) {
		if (x >= courseEndX) return heightAt(courseEndX - 0.001f);
		for (float[] s : segs) {
			if (x >= s[0] && x < s[2]) {
				float t = (x - s[0]) / (s[2] - s[0]);
				if (s[4] == 1f) t = t * t; // pow2
				return s[1] + (s[3] - s[1]) * t;
			}
		}
		return 0f;
	}

	/** mirrors WaveDrawer.getAngleAtX: ((x,h1) - (x+0.1,h2)) * -1, then Vector2.angle() (0..360) */
	static float angleAt(float x) {
		final float h1 = heightAt(x);
		final float h2 = heightAt(x + 0.1f);
		float a = (float) Math.toDegrees(Math.atan2(h2 - h1, 0.1f));
		if (a < 0) a += 360f;
		return a;
	}

	// ==== ground bodies: one static quad per pair of samples every `step` m ====
	static void buildGroundBodies(float step) {
		List<Float> pp = new ArrayList<Float>();
		for (float x = 0f; x <= courseEndX; x += step) {
			addPoint(pp, Math.min(x, courseEndX), heightAt(Math.min(x, courseEndX)));
		}
		if (pp.get(pp.size() - 2) != courseEndX)
			addPoint(pp, courseEndX, heightAt(courseEndX));
		for (int i = 0; i + 3 < pp.size(); i += 2) {
			final float x1 = pp.get(i), y1 = pp.get(i + 1);
			final float x2 = pp.get(i + 2), y2 = pp.get(i + 3);
			if (x2 <= x1) continue;
			BodyDef bd = new BodyDef();
			bd.type = BodyDef.BodyType.StaticBody;
			Body b = world.createBody(bd);
			PolygonShape ps = new PolygonShape();
			ps.set(new float[]{x1, y1, x1, y1 - GROUND_DEPTH, x2, y2 - GROUND_DEPTH, x2, y2});
			b.createFixture(ps, 0f).setFriction(0.0099f);
			ps.dispose();
		}
	}

	static void addPoint(List<Float> pp, float x, float y) {
		if (!pp.isEmpty() && pp.get(pp.size() - 2) == x) return;
		pp.add(x);
		pp.add(y);
	}
}
