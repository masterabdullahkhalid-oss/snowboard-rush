package ardash.lato.meta;

/**
 * P12 — Feel bible.
 * Single source of truth for every tuning knob that affects how the game *feels* rather
 * than how it *works*. Physics-critical values that live in Performer/LatoStage3D are kept
 * there (changing them has Box2D side-effects described in AGENTS.md); everything here is
 * safe to adjust without touching the physics model.
 *
 * Usage: import static ardash.lato.meta.Feel.*;
 */
public final class Feel {
    private Feel() {}

    // ── Rider speed ──────────────────────────────────────────────────────────
    /** Slowest speed the rider ever travels (m/s). */
    public static final float MIN_SPEED = 9.3f;
    /** Top speed reachable on steep downhills (m/s). */
    public static final float MAX_SPEED = 29.3f;

    // ── Camera ───────────────────────────────────────────────────────────────
    /** Camera lead at min speed (m ahead of rider). */
    public static final float CAM_LEAD_MIN = 10f;
    /** Camera lead at max speed. */
    public static final float CAM_LEAD_MAX = 24f;
    /** Zoom added at min speed (units). */
    public static final float CAM_ZOOM_MIN = 0f;
    /** Zoom added at max speed — capped so rider stays comfortably large (F4). */
    public static final float CAM_ZOOM_MAX = 28f;
    /** Low-pass tau for camSpeedPercentage (s) — smooths the speed-sawtooth from hills. */
    public static final float CAM_SPEED_TAU = 0.4f;

    // ── Impact freeze (hit-stop) ──────────────────────────────────────────────
    /** Seconds the world freezes on a stone hit (game-feel punch). */
    public static final float HIT_STOP_STONE = 0.09f;
    /** Seconds of crash slow-mo (F2 — world runs at 30 %). */
    public static final float CRASH_SLOWMO = 0.65f;

    // ── Audio ─────────────────────────────────────────────────────────────────
    /** Wind ambience volume at full ride. */
    public static final float WIND_VOL = 0.35f;
    /** Wind volume when paused or in menu. */
    public static final float WIND_VOL_DUCKED = 0.12f;

    // ── UI timing ─────────────────────────────────────────────────────────────
    /** Seconds of idle on the title before the menu fades (Alto-style zen). */
    public static final float TITLE_IDLE_LIMIT = 20f;
    /** Duration of the title menu fade in/out (s). */
    public static final float TITLE_FADE_TIME = 0.8f;

    // ── Speed lines (F3) ──────────────────────────────────────────────────────
    /** camSpeedPercentage below this → no speed lines. */
    public static final float SPEED_LINE_THRESHOLD = 0.42f;

    // ── Loading / restart ─────────────────────────────────────────────────────
    /** Duration of the LoadingScreen exit fade (s). */
    public static final float LOADING_EXIT_FADE = 0.22f;
}
