package ardash.lato.utils;

import com.badlogic.gdx.math.Interpolation;

/**
 * Small shared "juice" / easing vocabulary so every UI and actor animation in the game
 * uses a consistent feel (see PLAN.md Phase 9 "consistent easing library").
 *
 * <p>Pick the interpolator by intent rather than by name at each call site:
 * {@link #POP} for snappy button/number pops, {@link #SETTLE} for things that drop in and
 * settle with a little overshoot, {@link #SMOOTH} for screen transitions, {@link #RISE}
 * for things that float up and ease out.
 *
 * <p>The DUR_* constants are the reference timings from the Phase 2.5 blueprint, so the
 * same kind of motion takes the same time across screens.
 */
public final class Juice {

	// --- interpolators (by intent) ---
	/** Snappy pop with a slight overshoot — buttons, number punches, coin pickups. */
	public static final Interpolation POP = Interpolation.swingOut;
	/** Drop-in / settle with overshoot — titles, dialogs sliding into place. */
	public static final Interpolation SETTLE = Interpolation.swingOut;
	/** Smooth ease-in-out — screen transitions, camera settles. */
	public static final Interpolation SMOOTH = Interpolation.pow2;
	/** Ease-out — things that rise/fade and come to rest (trick popups, floating score). */
	public static final Interpolation RISE = Interpolation.pow2Out;
	/** Gentle sine — idle loops (title float, breathing). */
	public static final Interpolation IDLE = Interpolation.sine;

	// --- reference durations (seconds), from the Phase 2.5 timing table ---
	/** Snappy UI pops (buttons, number punches): 120–200 ms. */
	public static final float DUR_POP = 0.16f;
	/** Screen transitions: 350–500 ms. */
	public static final float DUR_TRANSITION = 0.45f;
	/** Celebrations (coin burst, combo, trick popup): 300–600 ms. */
	public static final float DUR_CELEBRATE = 0.5f;
	/** Ambient / idle loop half-period. */
	public static final float DUR_IDLE = 1.3f;

	private Juice() {}
}
