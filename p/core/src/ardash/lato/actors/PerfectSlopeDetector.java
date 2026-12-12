package ardash.lato.actors;

import ardash.lato.GameManager;

/**
 * C10: Perfect-slope detector — awards a small bonus when the rider maintains near-ideal speed on a
 * steep section for several consecutive seconds. "Perfect" means speed stayed above MIN_PERFECT_PCT
 * of the section's ideal speed while the slope was ≥ MIN_ANGLE degrees.
 *
 * Wired into Performer.act() (a later pass adds visual feedback via HUD; this class is pure logic).
 */
public final class PerfectSlopeDetector {

	/** Minimum downhill angle (degrees, from WaveDrawer) for a slope to qualify. */
	private static final float MIN_ANGLE = 15f;
	/** Minimum speed percentage (0–1) the rider must maintain. */
	private static final float MIN_SPEED_PCT = 0.55f;
	/** Consecutive seconds required before the bonus fires. */
	private static final float REQUIRED_SECS = 3.0f;
	/** Cooldown after a bonus so it doesn't stack every 3 s. */
	private static final float COOLDOWN = 8f;

	private float onSlopeTimer = 0f;
	private float cooldownTimer = 0f;
	private boolean bonusFired = false;

	/** Call once per frame while the rider is on the ground (not in air, not crashed). */
	public void update(float delta, float speedPct, float slopeAngle, GameManager gm) {
		if (cooldownTimer > 0f) {
			cooldownTimer -= delta;
			onSlopeTimer = 0f;
			return;
		}
		final boolean onGoodSlope = slopeAngle >= MIN_ANGLE && speedPct >= MIN_SPEED_PCT;
		if (onGoodSlope) {
			onSlopeTimer += delta;
			if (onSlopeTimer >= REQUIRED_SECS && !bonusFired) {
				bonusFired = true;
				cooldownTimer = COOLDOWN;
				gm.addTrickScore(120, "PERFECT SLOPE!");
			}
		} else {
			onSlopeTimer = 0f;
			bonusFired = false;
		}
	}

	public void reset() {
		onSlopeTimer = 0f;
		cooldownTimer = 0f;
		bonusFired = false;
	}
}
