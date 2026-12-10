# phys-test — headless Box2D probe for the Lato ground-contact model

A small, standalone test project to verify the physics of the performer **without
running the game** (no display, no Android SDK, no Gradle needed). It compiles
against the LibGDX jars that are already in the local gradle cache after any
`./gradlew` build.

## What it tests

`PhysProbe.java` mirrors, 1:1, the physics logic of the game on a synthetic
course (flat ground → cliff → canyon with no floor):

| game code                        | mirrored in the probe                          |
| -------------------------------- | ---------------------------------------------- |
| `LatoStage3D.addGroundToWorld()` | one static quad per sample pair, 50 m deep, friction 0.0099, restitution 0; **no floor under the ABYSS gap** |
| `Performer.act()` (on ground)    | (a) tangent-velocity correction impulse towards the game speed, (b) ground-press impulse `GROUND_PRESS` into the terrain normal — the velocity is never overwritten wholesale |
| `Performer.jump()`               | velocity component `sqrt(2·g·JUMP_FORCE)` in the terrain normal; `JUMP_FORCE` is a jump *height* in meters; the state goes to INAIR **inside** `jump()` |
| `Performer.act()` (drop-off)     | airborne when the body bottom is > 0.5 m above `heightAt(body.x)` |
| `ContactListener` + `land()`     | a contact only re-grounds the body after **≥ 0.1 s** of airtime (`timeInState >= 0.1f` guard) |

Checks (exit code 0 = all pass):

1. the body stays glued to flat ground while riding (gap to the surface small)
2. the jump reaches about `JUMP_FORCE` meters above take-off (0.7–1.4× band)
3. the body leaves the cliff and falls into the canyon, crossing the
   AbyssCollider death line while still over the gap (i.e. the gap has no floor)

## How to run

```sh
cd phys-test
./run.sh          # finds the gdx jars in ~/.gradle/caches, compiles, runs
```

Output is a list of events (JUMP / LAND / LIFT-OFF / ABYSS) plus the check
results. Typical passing run:

```
event: JUMP at x=25.1 y=0.93
event: LAND at x=39.1 y=0.93 (airtime 1.50 s)
event: LIFT-OFF (gap > 0.5 m) at x=60.1
event: ABYSS (game over) at x=71.5 y=-7.65

results:
  [check 1] max gap to the surface on the flat before the jump: 0.027 m  -> PASS (limit 0.15 m)
  [check 2] jump height above take-off: 2.76 m (JUMP_FORCE=3.52 m)  -> PASS
  [check 3] fell into the canyon (death line crossed over the gap): yes (at x=71.5)  -> PASS
RESULT: ALL CHECKS PASSED
```

Requirements:

- a populated gradle cache (`cd p && ./gradlew :desktop:compileJava` once is
  enough) — `run.sh` looks for `gdx`, `gdx-box2d`, `gdx-platform
  (natives-desktop)`, `gdx-box2d-platform (natives-desktop)` **and
  `gdx-jnigen-loader`**. The last one is easy to miss: without it you get
  `NoClassDefFoundError: com/badlogic/gdx/utils/Pool` (it provides
  `SharedLibraryLoader`, needed when the Box2D native library is loaded).
- one JDK (any recent one). On a machine with mixed JDKs in PATH, set
  `JDK=/usr/lib/jvm/java-21-openjdk-amd64 ./run.sh` (mixing `javac` of one JDK
  with `java` of another can fail with `UnsupportedClassVersionError`).
- if a gdx version is ever bumped in `p/build.gradle`, the cached jars change
  automatically (the script globs by artifact, not version).

## How to extend it

- Change the **course** in `heightAt()` (and the quad ranges in
  `buildGroundBodies()`) to test other terrain shapes — e.g. add a convex hill
  to see the legitimate lift-off on convex downhills (expected: the body pops
  off with ~3 m of height at 9.3 m/s, that is real physics, not a bug).
- Change the **driving logic** in `control()` to experiment with
  `GROUND_PRESS`, tangent correction, drop-off gap, etc., before porting the
  change into `Performer.act()`.
- Add a **check** in `main()` if a new behaviour should be part of the
  regression.

## What we learned building this (see also AGENTS.md → Learnings)

1. **The contact count / contact events are not a clean "on ground" signal.**
   Box2D contact objects live on while the AABBs overlap, even after the body
   left the surface — and `beginContact` fires again as soon as the AABBs
   overlap again (e.g. a body flying over a gap can "re-contact" the edge
   quad). The game's `land()` therefore must stay guarded by
   `timeInState >= 0.1f`, and the probe uses the same guard.
2. **`jump()` sets INAIR itself.** If the on-ground driving (especially the
   ground press) kept running for a few frames after the jump, the press
   (50 m/s² into the ground) visibly eats into the jump height.
3. **Quad-corner kick:** when the circle rides over the end-corner of a terrain
   quad (i.e. a real cliff edge) at speed, the contact solver gives a small
   upward kick (measured ~1.2 m/s ≈ 7 cm hop at 9.3 m/s). That is normal
   solver position-correction, not a bug.
4. **The measured jump height is slightly below the nominal one** (2.76 m vs.
   3.52 m here): at take-off the body velocity is not purely horizontal, and
   the contact solver still settles, so the free-flight apex comes out a bit
   lower than `sqrt`-energy would predict. The check therefore uses a band,
   not an exact value.
5. The probe reproduces the game's **legitimate airborne moments** on
   convex downhills (the body really lifts off there) — don't "fix" that in
   the game.

## WaveRide.java — ride-smoothness measurer (diagnostic, no pass/fail)

`WaveRide.java` rides a real-shaped course (repeating `Hill` sections: a pow2
convex downhill of 5–15° over 5–15 m, followed by a flat — same shape the game
generates) at a chosen speed and measures the **frame-to-frame oscillation of
the body** (the "jitter"): deviation of the per-frame x-movement from the
expected `speed·cos(slope)·dt`, split by terrain angle, plus gap-to-surface and
vx spread. Used to find the cause of the visible actor stutter (see AGENTS.md →
"Rendered-actor jitter").

```sh
java WaveRide [speed] [groundStep] [press] [pressGate] [angleLag] [dyn] [pin] [traceX0 traceX1]
```

- `speed` (default 29.3), `groundStep` (default 0.5, the quad sampling)
- `press` / `pressGate`: ground-press magnitude and (0 = always) the gap above
  which the press is applied
- `angleLag`: sample the driving angle N frames behind the body (the game
  samples it at the *sprite* position, one frame behind the body)
- `dyn`: use the game's dynamic speed model (brake on flats, +5.1/s on steep
  slopes) instead of a constant speed
- `pin`: post-step kinematic pin (smooth, but **jams on convex bumps** — see
  AGENTS.md)
- `traceX0 traceX1`: print a per-frame trace (x, y, gap, vx, vy, state) while
  the body x is in the range

**Angle-convention pitfall (bit me while writing this):** mirror
`WaveDrawer.getAngleAtX` exactly — it is
`((x, h1) - (x+0.1, h2)) * -1` → `Vector2.angle()`, which in LibGDX returns
**0..360** (downhill 10° → **350**, *not* −10). A probe that computes
`atan2(h1 - h2, 0.1)` instead of `atan2(h2 - h1, 0.1)` drives the body **uphill
on downhills** and produces wildly wrong (but plausible-looking) results.

## Files

- `PhysProbe.java` — the regression probe (self-contained, no dependency on the game code)
- `WaveRide.java` — the ride-smoothness diagnostic (see above)
- `run.sh` — finds the gdx jars in the gradle cache, compiles and runs the probe
