# 🏔️ WORLD'S BEST SNOWBOARD GAME — Implementation Plan
## Lato → Duniya Ki Behtreen 2.5D Snowboarding Adventure

> **Deep codebase analysis ke baad bana hua ek mukammal plan.** Har task mein likha hai: kya exist karta hai, kya banana hai, kahan karna hai (file + method), aur kyun zaroori hai.
> Sorted by impact. Pehle wala task = sab se zyada fark dalta hai.

---

## 📊 TASK BOARD — Live Counter

| Kul Tasks | Mukammal ✅ | Jaari 🔄 | Baqi ⬜ |
|---|---|---|---|
| **48** | **2** | **0** | **46** |

> ~~Line lagi = mukammal~~ · 🔄 = jaari hai · ⬜ = abhi baqi

---

## 🔴 TIER 1 — LAZMI (Game ko "World's Best" banana)
> *Ye cheezein bani to game ek alag level par hogi. Pehle yahi karo.*

---

### ~~W1 — Aurora Borealis (Shimali Roshniyaan)~~ ✅
**Priority: M | Effort: m (2 din)**

**Kya exist karta hai:** `SkyPlane.java` mein raat ko `stars` group fade-in hota hai. `ShapeRenderer sr` available hai `draw()` mein.  
**Kya banana hai:** NIGHT + ICE/GLACIER/TUNDRA biome pe horizontal sine-wave light curtains — green, cyan, purple — jo dheere dheere animate hon.  
**Kahan karna hai:** `SkyPlane.java` → naya `drawAurora()` method `draw()` mein call karo (ShapeRenderer pass ke andar). `onSODChange()` mein `auroraAlpha` target set karo (raat = 1, din = 0). `World.biomeAt()` se biome check karo.  
**Kaise:** 3-4 vertical sine curve bands, horizontal extend, `ShapeType.Line`, alpha ~0.3-0.5, slow phase animation (multiply delta by 0.4f).

---

### ~~W2 — Mountain Layers Visual Variety~~ ✅
**Priority: M | Effort: s (1 din)**

**Kya exist karta hai:** `GameScreen.show()` mein 4 `MountainRange3` layers banti hain, sab ka color ek hi hai: `new Color(68/255f, 145/255f, 140/255f, 1f)` (teal).  
**Kya banana hai:** Har layer ka apna rang — qareeb wali dark pine-green, door wali skimmed-milk white. Time-of-day se tint.  
**Kahan karna hai:** `MountainRange3.java` → `MOUNT_COLOR` ko parameter banana. `GameScreen.show()` mein har range ka alag color pass karo:
- Layer 0 (paas): `Color(0.22f, 0.35f, 0.28f, 1f)` — dark pine
- Layer 1: `Color(0.35f, 0.48f, 0.55f, 1f)` — slate blue
- Layer 2: `Color(0.55f, 0.65f, 0.72f, 1f)` — mid grey-blue
- Layer 3 (door): `Color(0.82f, 0.88f, 0.92f, 1f)` — near-white haze
Pehle se `weather.addAmbientColourChangeListener(mountainStage3d)` wired hai — tinting automatic hogi.

---

### W3 — Blizzard Weather State ⬜
**Priority: M | Effort: m (2-3 din)**

**Kya exist karta hai:** `WeatherProvider.Precipitation` = {RAIN, SNOW, FOG, CLEAR}. `ParticlePlane` already precipitation changes receive karta hai. `windMusic` volume `camSpeedPercentage` se scale hoti hai.  
**Kya banana hai:** `BLIZZARD` add karo → max fog + heavy horizontal particles + WorldOverlay tint + wind volume max.  
**Kahan karna hai:**
1. `WeatherProvider.java` → `Precipitation.BLIZZARD` add karo. `adjustPrecipitation()` mein BLIZZARD ke baad hi SNOW allowed, SNOW ke baad hi BLIZZARD.
2. `WeatherProvider.adjustPrecipitation()` → BLIZZARD case: `sendFogIntensityChange(MAX_FOG, d*0.1f)`.
3. `ParticlePlane.java` → `onPrecipitationChanged()` mein BLIZZARD = max snow rate + horizontal velocity offset.
4. `GameScreen.java` → `windMusic` volume: BLIZZARD = `WIND_VOL * 2.2f`.
5. `WorldOverlay.java` → `event()` mein BLIZZARD check → screen tint dark-blue vignette.

---

### W4 — Snow Spray on Sharp Turns ⬜
**Priority: M | Effort: s (1 din)**

**Kya exist karta hai:** `Performer.java` mein `protected ParticleEmitter spray = new ParticleEmitter(ParticleEmitterType.SNOW)` already hai. Spray `act()` mein call hoti hai but emission rate constant hai.  
**Kya banana hai:** Turn intensity se spray barhao — sharp turn = snow fountain.  
**Kahan karna hai:** `Performer.act()` → body velocity direction change calculate karo per frame. `angularChange = |currentAngle - prevAngle| / delta`. Jab > 15 deg/s, spray emission rate badh jaye (3x). Jab turning stops, normal rate pe wapis.  
**Physics note:** Spray already `ParticleEmitter` hai — just emission rate aur direction angle set karna hai.

---

### W5 — Landing Snow Explosion ⬜
**Priority: M | Effort: s (half din)**

**Kya exist karta hai:** `Performer.land()` method hai. `GameScreen.treeSnowBurst()` already ek snow burst implement karta hai trees ke liye.  
**Kya banana hai:** `land()` pe ek bigger particle burst — landing impact ka visual punch.  
**Kahan karna hai:** `GameScreen.java` → `treeSnowBurst()` already hai. Usi se inspire hokar `landingSnowBurst(float x, float y)` add karo. `Performer.land()` mein listener notify karo (ya direct GameScreen reference se call). Burst size = proportional to airTime.

---

### W6 — Snow Trail Behind Board ⬜
**Priority: M | Effort: m (2 din)**

**Kya exist karta hai:** `WaveDrawer.java` ShapeRenderer se terrain draw karta hai. `Performer` position hamesha available hai.  
**Kya banana hai:** Board ke peeche 2 thin parallel lines (carving marks) jo fade hoti hain.  
**Kahan karna hai:** `WaveDrawer.java` → `act()` mein performer position buffer (last 20 positions) maintain karo. `draw()` mein ShapeRenderer se 2 lines (board width ke barabar apart) draw karo, alpha = distance-based fade. ABYSS aur ICE terrain pe nahi (ya ice pe shiny).

---

### W7 — Halfpipe Terrain Section ⬜
**Priority: M | Effort: m (2 din)**

**Kya exist karta hai:** `Section` base class, `SkiJumpRamp`, `Roller` examples. `TerrainManager.createNewSection()` mein probability system.  
**Kya banana hai:** U-shaped halfpipe — dono sides mein wall, rider coping tak jaata hai, tricks karta hai.  
**Kahan karna hai:**
1. `p/core/src/ardash/lato/terrain/HalfpipeSection.java` — nayi class. `Section` extend karo. Left wall (upward slope ~40°) + flat base + right wall.
2. `TerrainManager.createNewSection()` → `if (tier >= 1 && MathUtils.randomBoolean(0.07f)) s = new HalfpipeSection()`.
3. Physics: existing Box2D addGroundToWorld naturally handle karega kyunke Section segments hi hain.

---

### W8 — Surface Physics Variety (Powder / Ice) ⬜
**Priority: M | Effort: m (2 din)**

**Kya exist karta hai:** `FrozenLake` section exist karta hai. `Performer.act()` mein speed calculation `WaveDrawer.getAngleAtX()` se. `TerrainSeg.TSType` = {FLAT, HILL, ABYSS, GRIND_RAIL}.  
**Kya banana hai:** POWDER = slow (0.85x), GROOMED = normal, ICE = 1.15x speed + reduced turning.  
**Kahan karna hai:**
1. `TerrainSeg.TSType` → add `POWDER`, `ICE_SURFACE`.
2. `Performer.act()` → `currentSurface = waveDrawer.getSurfaceTypeAt(body.x)` (new method). Speed modifier apply karo.
3. `FrozenLake` → apne segs ko `ICE_SURFACE` type mark karo.
4. New `PowderSection.java` — deep snow, slow entry, fresh powder visuals.

---

### W9 — Forest Corridor Section ⬜
**Priority: M | Effort: m (1-2 din)**

**Kya exist karta hai:** `Spruce` trees sirf `Tag.BACK` (peeche) add hoti hain. `TerrainManager.addScenery()` sirf background mein trees laata hai.  
**Kya banana hai:** Narrow path with trees on BOTH sides — foreground bhi, background bhi. Dark, enclosed feel.  
**Kahan karna hai:**
1. `p/core/src/ardash/lato/terrain/ForestCorridorSection.java` — `Section` extend karo. Narrow path (10-15m wide).
2. `surroundingItems` mein: background trees (`Tag.BACK`, z=-3 to -6) AND foreground trees (`Tag.FRONT`, z=+1 to +3). Foreground trees silhouette effect.
3. `TerrainManager` → FOREST biome mein 15% chance.

---

### W10 — Jump Slow-Motion on Big Air ⬜
**Priority: M | Effort: s (half din)**

**Kya exist karta hai:** `GameScreen.java` mein `crashSlow` already 30% slow-mo crash pe implement karta hai. `postProcessor` mein `Zoomer` effect. `Performer.airTime` tracked hai.  
**Kya banana hai:** Jab airTime > 1.8s aur land hota hai, 0.25s brief slow-mo (like a highlight reel).  
**Kahan karna hai:** `GameScreen.java` → `Performer.PerformerListener.onLand()` (ya existing land callback) → `if (performer.getAirTime() > 1.8f) triggerBigAirSlo(0.25f)`. `bigAirSlow` counter `hitStop` jaise implement karo.

---

---

## 🟡 TIER 2 — CHAHIYE (Duniya ko "alive" banata hai)

---

### W11 — Cabin Chimney Smoke ⬜
**Priority: S | Effort: s (half din)**

**Kya exist karta hai:** `Farmhouse.java` exist karta hai. `ParticleEmitter` class available hai. `EnvColors` se current time-of-day detect ho sakta hai.  
**Kya banana hai:** Farmhouse ke upar slow-rising smoke particles — especially dusk/night pe.  
**Kahan karna hai:** `Farmhouse.java` → `act()` mein ek `ParticleEmitter(SNOW)` with upward velocity, low emission rate, grey color. Chimney position pe place karo.

---

### W12 — Night Cabin Window Glow ⬜
**Priority: S | Effort: s (half din)**

**Kya exist karta hai:** `Farmhouse` Image3D hai. `EnvColors` se night detect ho sakta hai. `AmbientColorChangeListener` Farmhouse receive kar sakta hai.  
**Kya banana hai:** NIGHT pe Farmhouse windows se warm orange glow — additive blending.  
**Kahan karna hai:** `Farmhouse.java` → `onAmbientColorChangeTriggered()` → night hone par window Image3D (small orange quad, additive) fade in karo.

---

### W13 — More Tree Varieties ⬜
**Priority: S | Effort: s (1 din)**

**Kya exist karta hai:** Sirf `Spruce.java` — ek thin vertical quad (45° rotated). `TerrainManager.addScenery()` sirf `new Spruce()`.  
**Kya banana hai:** 3 tree types — Spruce (current), PineTree (wider/rounder), DeadTree (bare, broken).  
**Kahan karna hai:**
1. `p/core/src/ardash/lato/actors3/PineTree.java` — `Image3D` extend karo. Wider (8x8), fuller shape.
2. `p/core/src/ardash/lato/actors3/DeadTree.java` — `Image3D` extend karo. Bare branches (gray tint, narrower).
3. `TerrainManager.addScenery()` → biome ke hisaab se mix: FOREST = 60% Spruce + 30% Pine + 10% Dead, ICE = only Dead, GLACIER = no trees, PEAKS = Spruce + Pine.

---

### W14 — Chairlift Background Animation ⬜
**Priority: S | Effort: m (2 din)**

**Kya exist karta hai:** `World.BRIDGE` prop exist karta hai (static). `MountainRange3` background layer.  
**Kya banana hai:** VILLAGE/PEAKS biome mein background layer pe: 2 tower quads + cable line + 3-4 chairs moving along cable.  
**Kahan karna hai:**
1. `p/core/src/ardash/lato/actors3/Chairlift.java` — `Group3D` extend. Towers (Image3D), cable (ShapeRenderer line), chairs (3 Image3D moving along cable path cyclically).
2. `TerrainManager.addScenery()` → VILLAGE biome, 1 Chairlift per 3-4 sections, `Tag.BACK`, z=-8 to -12.

---

### W15 — Ground Blizzard Effect ⬜
**Priority: S | Effort: s (1 din)**

**Kya exist karta hai:** `ParticlePlane.java` already vertical snow particles draw karta hai. `WeatherProvider` BLIZZARD state (W3 mein add hoga).  
**Kya banana hai:** Blizzard mein horizontal snow particles near ground level — wind-blown snow.  
**Kahan karna hai:** `ParticlePlane.java` → `onPrecipitationChanged()` BLIZZARD case mein: existing vertical snow + nayi horizontal particle layer (velocity = right + slight down, start from left edge, alpha 0.3).

---

### W16 — Lens Snow Splatter on Hard Landing ⬜
**Priority: S | Effort: s (half din)**

**Kya exist karta hai:** `flashOverlay` white flash crash pe exist karta hai. `GameScreen.shake()` available hai.  
**Kya banana hai:** Hard landing pe camera lens pe snow splatter effect — 5-6 small white circles, fade out in 0.4s.  
**Kahan karna hai:** `GameScreen.java` → nayi `lensSnowSplatter(float intensity)` method. `guiStage` pe ShapeRenderer pass mein kuch circles draw karo (ya pre-baked Image actors). `Performer.land()` callback mein call karo agar airTime > 1.0s.

---

### W17 — Speed Rush Camera Effect Upgrade ⬜
**Priority: S | Effort: s (half din)**

**Kya exist karta hai:** `WorldOverlay.setSpeed()` already speed lines draw karta hai. `postProcessor` mein `Bloom` hai.  
**Kya banana hai:** High speed pe: (1) radial blur edges, (2) bloom intensity barhao, (3) slight chromatic aberration feel.  
**Kahan karna hai:** `GameScreen.render()` → `bloom.setIntensity(0.3f + 0.7f * speedPct)`. `WorldOverlay.setSpeed()` → speed lines thickness barhao at high speed.

---

### W18 — Biome Transition Cinematic ⬜
**Priority: S | Effort: s (1 din)**

**Kya exist karta hai:** `RideHud.act()` mein `land[0]` track karta hai biome change, `showTrickPopup(World.NAME[here])` call hoti hai. Already working!  
**Kya banana hai:** Text popup ko zyada cinematic banana — full banner nahi, bas ek elegant biome name wipe-in with icon.  
**Kahan karna hai:** `GameScreen` / `WorldOverlay` → biome transition pe screen edge pe ek narrow horizontal banner (1-2 sec visible) with biome name + subtle landscape icon. Existing `trickBanner` / `toast` system se alag — yeh ambient hai.

---

### W19 — Surface-Specific Board Sound ⬜
**Priority: S | Effort: s (half din, needs audio assets)**

**Kya exist karta hai:** `Sfx.java` sound system. `MusicAsset.WIND` wind bed. `SoundAsset` enum.  
**Kya banana hai:** Terrain type ke hisaab se riding sound change — powder = soft whoosh, ice = scraping, groomed = smooth.  
**Kahan karna hai:**
1. `A.SoundAsset` → `BOARD_POWDER, BOARD_ICE, BOARD_GROOMED` add karo.
2. `Performer.act()` → current surface type ke hisaab se looping sound play karo (every 2s ki note se avoid overlap).
3. Audio assets: short loop files zaroori hain.

---

### W20 — Wildlife Ambient Sounds by Biome ⬜
**Priority: S | Effort: s (half din, needs audio assets)**

**Kya exist karta hai:** `Ambience.java` biome-based ambience system exist karta hai. `MusicAsset.AREA_FOREST` already hai.  
**Kya banana hai:** FOREST biome mein birds chirping. GLACIER mein wind howl. VILLAGE mein distant bells.  
**Kahan karna hai:** `Ambience.java` → `tick()` mein biome ke hisaab se short ambient sound play karo (low volume, random interval 10-20s).

---

### W21 — Performer Turn Lean (Rider Sway) ⬜
**Priority: S | Effort: s (1 din)**

**Kya exist karta hai:** `Performer.pose` changes (RIDE, DUCK, JUMP etc.) exist karta hai. `Scarf` already sway karta hai speed ke sath.  
**Kya banana hai:** Jab turning hai (velocity direction change), rider slightly lean kare forward — not a new pose, just sprite slight rotation.  
**Kahan karna hai:** `Performer.act()` → `currentLean` float (-5° to +5°) jo smoothly follows turn input. `setRotation(currentLean)` on the sprite group (not the physics body!).

---

### W22 — Frozen Lake Visual + Physics Upgrade ⬜
**Priority: S | Effort: s (1 din)**

**Kya exist karta hai:** `FrozenLake.java` section exist karta hai. `WaveDrawer` terrain draw karta hai.  
**Kya banana hai:** FrozenLake pe: (1) ice blue tint on terrain, (2) subtle crack lines radiating from performer, (3) speed boost.  
**Kahan karna hai:** `FrozenLake` → segs ko `ICE_SURFACE` mark karo. `WaveDrawer.draw()` → ICE_SURFACE segments ko light blue overlay ke sath draw karo. `Performer.act()` → ICE_SURFACE pe `speedMod = 1.15f`.

---

### W23 — Board Flex on Landing ⬜
**Priority: S | Effort: s (half din)**

**Kya exist karta hai:** `Performer` Image3D sprites per pose. `land()` method.  
**Kya banana hai:** Landing pe board sprite briefly squash down (0.9 height, 1.1 width) then spring back — classic game-feel flex.  
**Kahan karna hai:** `Performer.land()` → current pose Image3D pe `addAction(Actions3D.sequence(Actions3D.scaleTo(1.1f, 0.9f, 1f, 0.1f), Actions3D.scaleTo(1f, 1f, 1f, 0.2f, Interpolation.elasticOut)))`.

---

### W24 — Blizzard Wind Audio Peak ⬜
**Priority: S | Effort: s (15 min)**

**Kya exist karta hai:** `windMusic` volume `WIND_VOL * (0.45f + 1.1f * spd)` already speed ke sath scale hota hai.  
**Kya banana hai:** BLIZZARD state mein wind volume automatically 2x ho jaye.  
**Kahan karna hai:** `GameScreen.RideHud.act()` → `setWindVolume()` call mein `weather.getCurrentPrecip() == BLIZZARD` check karo → `factor *= 2f`.

---

### W25 — Mountain Echo Sound Effect ⬜
**Priority: S | Effort: s (half din)**

**Kya exist karta hai:** `Sfx.play()` direct sound play karta hai. Canyon/Abyss sections exist karte hain.  
**Kya banana hai:** Canyon/Abyss sections mein crash ya jump sounds pe faint echo (delayed repeat, lower volume).  
**Kahan karna hai:** `Sfx.java` → `playWithEcho(Event e)` method — sound play karo, phir 0.4s delay ke baad same sound at 25% volume replay karo. `GameScreen` → canyon section mein `playWithEcho` use karo.

---

### W26 — Dynamic Color Grading by Biome ⬜
**Priority: S | Effort: m (1-2 din)**

**Kya exist karta hai:** `postProcessor` mein `Bloom` aur `Vignette` hain. `EnvColors` time-of-day color system exist karta hai.  
**Kya banana hai:** Har biome ka alag subtle color tone — GLACIER = cool blue tint, FOREST = warm green-ish, VILLAGE = warm amber.  
**Kahan karna hai:** `GameScreen` → biome change pe `bloom.setThreshold()` aur `vignette.setIntensity()` values biome-specific karo. Post-process color shift ke liye ek custom `ColorTint` ShaderEffect add karna padega (PostProcessor extend).

---

---

## 🟢 TIER 3 — NICE TO HAVE (World ko extra-special banata hai)

---

### W27 — Snow Carving Marks on Surface ⬜
**Priority: C | Effort: m (2 din)**

**Kya exist karta hai:** `WaveDrawer` ShapeRenderer se terrain draw karta hai. Performer position tracked.  
**Kya banana hai:** Board ke peeche 2 thin parallel carving lines on snow — stay for 3-4 seconds then fade.  
**Kahan karna hai:** `WaveDrawer.java` → circular buffer of last 30 performer positions. `draw()` mein draw 2 lines (board width apart), alpha proportional to age.

---

### W28 — Animal Footprints in Snow ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `Prop.java` flee behavior already exist karta hai (state = FLEE). Props run away from rider.  
**Kya banana hai:** Jab Prop flee kare, us ke peeche footprint circles chhoot jaayein.  
**Kahan karna hai:** `Prop.java` → FLEE state mein, every 0.5s, ek `BreakableDecor`-like small footprint decal add karo jo 5 seconds mein fade ho.

---

### W29 — Coin Trail on Aurora Coin ⬜
**Priority: C | Effort: s (half din)**

**Kya exist karta hai:** `Coin.java` exist karta hai. `Rules.COIN_AURORA` special coin type. Coin `act()` mein position update hota hai.  
**Kya banana hai:** Aurora coin ke peeche tiny particle trail — purple/cyan sparkles.  
**Kahan karna hai:** `Coin.java` → `act()` mein COIN_AURORA type pe `ParticleEmitter` emit karo (slow, colorful, tiny).

---

### W30 — Combo Multiplier Visual Pulse ⬜
**Priority: C | Effort: s (half din)**

**Kya exist karta hai:** `TrickBanner.java` trick text show karta hai. `gm.getComboMultiplier()` available hai.  
**Kya banana hai:** Combo x5, x10, x15 pe multiplier number screen pe badata dikhao — scale pulse + color shift.  
**Kahan karna hai:** `GameFx.java` → new `showComboMilestone(int combo)` method. `RideHud.act()` mein combo threshold check karo.

---

### W31 — Sky Horizon Glow Line ⬜
**Priority: C | Effort: s (half din)**

**Kya exist karta hai:** `SkyPlane.draw()` ShapeRenderer se gradient rectangles draw karta hai. 3 zones: bottom, mid, top.  
**Kya banana hai:** DAY aur DAWN pe horizon pe thin orange/pink gradient line — warmth feel.  
**Kahan karna hai:** `SkyPlane.draw()` → horizon level pe (`height * 0.08f` se `height * 0.14f`) ek narrow rect with sunrise-orange to transparent gradient.

---

### W32 — Dead Tree Obstacle ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `FallenTree.java` exist karta hai (horizontal obstacle). `Stone` exist karta hai. `DeadTree` (W13 mein add hoga).  
**Kya banana hai:** Standing dead tree as a collision object — dodge karo ya crash.  
**Kahan karna hai:** `DeadTree` → `CollidingTerrainItem` interface implement karo. `detectCollision()` AABB check add karo. `TerrainManager` → ICE/TUNDRA biome mein occasional standing dead tree.

---

### W33 — Night Path Markers ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `Prop.java` mein FLAG type exist karta hai. Night `EnvColors` color schema.  
**Kya banana hai:** NIGHT biome mein track ke dono sides pe glowing pole markers — orange/warm light, helps player see the path.  
**Kahan karna hai:** `TerrainManager.addScenery()` → NIGHT biome check (`World.biomeAt() == NIGHT`) → har section ke dono ends pe glow pole add karo (small Image3D + additive blend).

---

### W34 — Frozen Lake Crack Effect ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `FrozenLake.java`. `WaveDrawer` ShapeRenderer.  
**Kya banana hai:** FrozenLake section pe rider ke neeche ice cracks appear honee chahiye — radiating lines.  
**Kahan karna hai:** `WaveDrawer.draw()` → jab current section `FrozenLake` hai aur performer position yahan hai, performer ke around 4-6 random crack lines (ShapeRenderer, light grey, alpha fade with time).

---

### W35 — Moving Cloud Shadows on Ground ⬜
**Priority: C | Effort: m (2 din)**

**Kya exist karta hai:** `SkyPlane` clouds list maintain karta hai with positions. `WaveDrawer` terrain draw karta hai.  
**Kya banana hai:** Each cloud ka slight shadow on ground — terrain pe moving dark patch.  
**Kahan karna hai:** `SkyPlane` → `getClouds()` public method expose karo. `WaveDrawer.draw()` → har cloud ke ground-projected position pe semi-transparent dark rect draw karo.

---

### W36 — Distant Mountain Weather Event ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `SkyPlane` ShapeRenderer pass. BLIZZARD/SNOW weather. `Events.java` AVALANCHE event.  
**Kya banana hai:** Storm mein occasional background lightning flash — `SkyPlane` brief white flash.  
**Kahan karna hai:** `SkyPlane.act()` → `stormFlashCooldown` counter. BLIZZARD state pe random 8-20s interval mein: `getColor().a` briefly 0.7 then back to 1f (200ms).

---

### W37 — Background Wildlife Events ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `Prop.java` mein DEER, BIRD already animated hain. `TerrainManager.addScenery()`.  
**Kya banana hai:** Kabhi kabhi distant mountains ke peeche ek herd of deer cross kare — purely visual, no gameplay.  
**Kahan karna hai:** `SkyPlane` ya `MountainRange3` → random interval mein 3-5 small silhouette quads cross karo (like existing bird V-formation but ground-level, slow).

---

### W38 — Trick Variety Upgrade ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `Performer.Pose` = {RIDE, DUCK, JUMP, CRASH_ASS, CRASH_NOSE, GRIND, GRAB_NOSE, GRAB_INDY, GRAB_METHOD, VICTORY}. Trick scoring system.  
**Kya banana hai:** Flip count ke sath trick names: FRONTFLIP (1), BACKFLIP (1), DOUBLE (2), TRIPLE (3), QUAD (4+), SPINNING (hold). Existing flip scoring upgrade.  
**Kahan karna hai:** `GameManager.addTrickScore()` → flip count ke hisaab se better name. `TrickBanner` already text show karta hai.

---

### W39 — World Select Screen ⬜
**Priority: C | Effort: l (1 hafta)**

**Kya exist karta hai:** `WorldOverlay.land()` biome change animate karta hai. 6 biomes defined. `ModesPanel` exist karta hai.  
**Kya banana hai:** 6 biomes as destinations with unique art tiles. Player "biome" select karke run start kare.  
**Kahan karna hai:** `p/core/src/ardash/lato/ui/WorldSelectPanel.java` nayi class. 6 biome tiles, each with screenshot-like preview (or illustrated card). Start karne se pehle selected biome tak fast-forward terrain generate karo.

---

### W40 — Results Screen Improvement ⬜
**Priority: C | Effort: m (2-3 din)**

**Kya exist karta hai:** `GameOverDialog.java` exist karta hai. `ResultsCard.java` exist karta hai.  
**Kya banana hai:** More cinematic results — show biomes visited, biggest trick, speed peak, special moments.  
**Kahan karna hai:** `GameManager` → run summary data collect karo (peak speed, biomes visited, biggest air, best trick). `ResultsCard` → 3-panel reveal sequence.

---

### W41 — Quality Scaling Implementation ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `Settings.getQuality()` Low/Medium/High already exist karta hai. Settings toggle already hai.  
**Kya banana hai:** Quality setting ko actually wire karo — Low: no particles, fewer trees; Medium: normal; High: all effects.  
**Kahan karna hai:** `TerrainManager.addScenery()` → `Settings.getQuality() >= QUALITY_HIGH` check karo for extra trees. `ParticlePlane` → quality se particle count scale karo. `Performer.spray` → low quality pe off.

---

### W42 — Splash Screen Upgrade ⬜
**Priority: C | Effort: s (half din)**

**Kya exist karta hai:** `SplashScreen.java` exist karta hai — basic snow particles + text fade. `SNOWBOARD RUSH` aur `Mountain Adventure` text.  
**Kya banana hai:** More premium feel — gradient background (night blue), aurora hint, logo with glow effect.  
**Kahan karna hai:** `SplashScreen.java` → background ShapeRenderer gradient (dark blue to black). Logo text color = `Theme.GOLD`. Subtle aurora lines behind.

---

### W43 — Loading Screen Tips Upgrade ⬜
**Priority: C | Effort: s (half din)**

**Kya exist karta hai:** `LoadingScreen.java` already loading tips show karta hai.  
**Kya banana hai:** Tips zyada engaging aur world-building — 15+ unique tips, with biome facts, gameplay secrets, snowboarding trivia.  
**Kahan karna hai:** `LoadingScreen.java` → tips array mein 15 new tips add karo: biome info, power-up tips, trick combos, fun facts.

---

### W44 — Garage Animated Board Preview ⬜
**Priority: C | Effort: m (2 din)**

**Kya exist karta hai:** `GaragePanel.java` exist karta hai. `Performer` rider poses available hain.  
**Kya banana hai:** Garage mein selected board/rider ka animated mini-preview — rider riding in a loop.  
**Kahan karna hai:** `GaragePanel.java` → ek mini `Stage3D` viewport mein rider animation loop add karo (RIDE pose cycling with sway). Background = selected biome gradient.

---

### W45 — Combo Chain Visual Improvement ⬜
**Priority: C | Effort: s (1 din)**

**Kya exist karta hai:** `TrickBanner.java` trick text. `RideHud` combo multiplier.  
**Kya banana hai:** Combo chain: each trick in a chain shows connecting line/glow. x5+ = golden, x10+ = aurora purple.  
**Kahan karna hai:** `TrickBanner.java` → chain count track karo. Color shift: white → `Theme.GOLD` at x5 → `Theme.VIOLET` at x10.

---

### W46 — Post-Run Replay Highlight ⬜
**Priority: C | Effort: l (1 hafta)**

**Kya exist karta hai:** `ScreenshotUtil.java` exist karta hai. `gm.sampleSpeed()` data tracking.  
**Kya banana hai:** Run ke baad "Best Moment" screen — static screenshot of biggest trick moment + stats overlay.  
**Kahan karna hai:** `GameScreen` → highest airTime ke frame pe auto-screenshot capture karo. `ResultsCard` → yeh captured image show karo as a postcard.

---

### W47 — Coin Arc Visual Upgrade ⬜
**Priority: C | Effort: s (half din)**

**Kya exist karta hai:** `TerrainManager.addCoinsAndStones()` already parabolic arc mein coins place karta hai (`coinArcOffset()` method).  
**Kya banana hai:** Coin arcs visual mein zyada clear — phantom arc dotted line briefly visible jab player paas aaye.  
**Kahan karna hai:** `Coin.act()` → jab player X distance mein hoga, ek faint guide line draw karo (GameFx ya WaveDrawer se).

---

### W48 — Persistent Player Stats + Profile ⬜
**Priority: C | Effort: m (2-3 din)**

**Kya exist karta hai:** `SaveSchema.java` save system. `Leaderboard.java`. `StatsPanel.java` exist karta hai.  
**Kya banana hai:** Total stats card — total distance, total coins, total tricks, biomes visited, longest grind, highest air.  
**Kahan karna hai:** `GameManager` → lifetime stats track karo. `StatsPanel` → beautiful stats display. `SaveSchema` → lifetime stats persist karo.

---

## 📦 ASSETS — External Resources Zaroori Hain

> Yeh assets game code se alag hain. Outsource ya license karo:

| Asset | Zaroorat | Source Suggestion |
|---|---|---|
| `board_powder.mp3` | Surface sound (W19) | Freesound.org — "snow brush" CC0 |
| `board_ice.mp3` | Surface sound (W19) | Freesound.org — "ice scrape" CC0 |
| `board_groomed.mp3` | Surface sound (W19) | Freesound.org — "packed snow" CC0 |
| `bird_chirp.mp3` | Forest ambience (W20) | Freesound.org — bird loops CC0 |
| `mountain_wind.mp3` | Blizzard wind (W24) | Freesound.org — wind howl CC0 |
| Aurora texture art | Halfpipe surface art | Procedural (ShapeRenderer — no texture needed) |
| PineTree/DeadTree sprites | W13 | Draw in same style as existing sprites (Aseprite/Inkscape) |
| Chairlift chair sprite | W14 | Draw in existing game style (simple 2D) |

---

## 🗺️ IMPLEMENTATION ORDER (Recommended)

```
Week 1:  W2 (mountains) → W4 (spray) → W5 (landing burst) → W10 (slow-mo)
Week 2:  W1 (aurora) → W3 (blizzard) → W15 (ground blizzard) → W24 (wind audio)
Week 3:  W6 (snow trail) → W7 (halfpipe) → W8 (surface physics) → W22 (frozen lake)
Week 4:  W9 (forest corridor) → W11 (chimney) → W12 (window glow) → W13 (tree variety)
Week 5:  W14 (chairlift) → W16 (lens splatter) → W17 (speed rush) → W21 (rider lean)
Week 6:  W26 (color grading) → W23 (board flex) → W31 (horizon glow) → W38 (tricks)
Week 7+: W27–W48 (Tier 3 polish, in any order)
```

---

## 🔒 SCOPE OUT (Nahi Banega — Kyun)

| Feature | Kyun Nahi |
|---|---|
| Full 3D snowboarder body physics | 2.5D engine — overkill, misfit |
| PBR materials, global illumination | Mobile GPU budget, game style already strong |
| Mountain railway, resort buses | Infrastructure > reward ratio |
| Halfpipe as full competitive mode | Endless runner mein mode confusion |
| Replay camera / free-look | Low mobile ROI |
| Multilingual voice acting | Infrastructure nahi, Android only |
| Online multiplayer | Architecture change required |
| Real-money purchases | ADS_ENABLED=false, clean monetization |

---

*Plan last updated: 2026-12-13 | Deep analysis: GameScreen (2094 lines), Performer, TerrainManager, WeatherProvider, SkyPlane, World, Garage, A.java sab padha gaya*
