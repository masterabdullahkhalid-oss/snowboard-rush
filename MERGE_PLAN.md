# MERGE_PLAN — Baqi kaam, "ek go" ke batches

> **Nishan:** 🔴 Lazmi-heavy · 🟢 desktop par ban/verify · 🟡 ijazat chahiye · 📱 phone/device

---

## Phase C — Feel, animation, audio (polish, physics untouched)

### ✅ Batch C2 — Speed feel — MUKAMMAL (2026-12-12)
| Task | Kaam |
|---|---|
| ~~F3~~ ✅ | Speed lines — 14 shimmering diagonal streaks L+R edges, intensity scales 42%→100% speed; WorldOverlay.setSpeed() |
| ~~F4~~ ✅ | Zoom-out cap: MAX_ZOOM 40→28 — rider stays bigger at top speed; LAND array fixed for 6 biomes |
- **Files:** `ui/WorldOverlay.java`, `screens/GameScreen.java`

### ✅ Batch C3 — Rider animation
| Task | Kaam |
|---|---|
| ~~F1~~ ✅ | Sawar ki poori animation set |
- **Files:** `ui/RiderArt.java`, `Performer` pose hooks
- **Note:** F7, F8, G10 ✅ mukammal — sirf F1 (sway frames per new pose) baqi.

### ✅ Batch C4 — Audio — MUKAMMAL (2026-12-12)
| Task | Kaam |
|---|---|
| ~~A1 M~~ ✅ | Music ki 3 partein |
| ~~A2 S~~ ✅ | Ilaqe ka saaz |
| ~~A3 S~~ ✅ | Naye effects (coin line, grind, grab, perfect) |
| ~~A4~~ ✅ | Crash par khamoshi ka lamha |
| ~~A5 C~~ ✅ | Raftar ke saath hawa |
| ~~A6~~ ✅ | UI ki 4 awazein + haptic |
| ~~A8~~ ✅ | Awaz ka mix (loudness) |
- **Files:** `utils/Sfx.java` (GRIND event pehle se), music manager, `A.java` assets
- **Kyun ek go:** sab audio ek registry; assets ek saath add karna behtar.
- **Verify:** desktop par sun kar + console log (no missing-asset).

---

## Phase D — Content depth

### ✅ Batch D1 — Daily / wapsi — MUKAMMAL (2026-12-12)
| Task | Kaam |
|---|---|
| ~~R1 stub~~ ✅ | Word Hunt MorePanel entry stub |
| ~~R2~~ ✅ | Daily run seed=date (DAILY mode, MathUtils.random seed) |
| ~~R3~~ ✅ | 7-din calendar auto-show first open of day (DailyPanel) |
| ~~R4~~ ✅ | Pehla-run double coins + muft revive |
| ~~R5~~ ✅ | Daily missions 3-7 streak-based, 7 mission types |
| ~~R6 stub~~ ✅ | Weekly Hunt MorePanel entry stub |
- **Files:** `GameManager.java`, `utils/Missions.java`, `screens/GameScreen.java`, `meta/RunGoal.java`

### ✅ Batch D2 — Garage depth — MUKAMMAL (2026-12-12)
| Task | Kaam |
|---|---|
| ~~G2~~ ✅ | Gear shelf (Snow Cap, Goggles, Scarf, Helmet, Yeti Mask) + stat bonuses |
| ~~G3~~ ✅ | PetPanel stub (Husky, Fox, Owl) — unlock system baad mein |
| ~~G4~~ ✅ | Board aura effects: Glacier=ice, Ember=fire, Cyclone=green, Lodestone=gold, Aurora=rainbow |
| ~~G5~~ ✅ | VehiclesPanel stub (Sled, Snowmobile, Yeti Board) |
| ~~G6~~ ✅ | PrizeMachinePanel — spin for gems/coins |
| ~~G7~~ ✅ | CollectionPanel already exists; wired in MorePanel |
| ~~G8~~ ✅ | GadgetsPanel stub (5 gadgets with coin prices) |
| ~~G9~~ ✅ | Garage preview was already live |
- **Files:** `meta/Garage.java`, `ui/GaragePanel.java`, `ui/RiderAura.java`, 4 new panel files

### ✅ Batch D3 — Extended terrain & tricks — MUKAMMAL (2026-12-12)
| Task | Kaam |
|---|---|
| ~~T7~~ ✅ | Biome transition banner already in `showTrickPopup(World.NAME[here])` — confirmed |
| ~~T8~~ ✅ | 2 naye biomes: `TUNDRA` (#4) + `GLACIER` (#5) with their own wildlife in World.java |
| ~~T13~~ ✅ | Sheep/wildlife in World.LIVES pehle se tha; Tundra mein POLAR_BEAR + WOLF added |
| ~~C5~~ ✅ | BouncePad actor — green springy pad, launches rider ~6m high, +50 trick score |
| ~~C9~~ ✅ | TrickBookPanel — 12 tricks, how-to, points, in MorePanel |
| ~~C12~~ ✅ | SkiJumpRamp section — kicker + landing bowl, spawns in terrain tier≥1 |
| ~~T4~~ ✅ | Avalanche hazard — AvalancheSection.java, steep chute 60-90m, spawns tier≥1 |
| ~~T5~~ ✅ | Tunnel/pul — TunnelSection.java, 40m flat compressed arch, spawns tier≥2 |
| T9–T10 🟡 | Upar raasta / night edge — later batch |
| ~~C6~~ ✅ | Glider — PowerUps.GLIDER=8, PowerArt SDF icon, startGlide() upward velocity stub |
| ~~C10~~ ✅ | Perfect-slope detector — PerfectSlopeDetector.java, 3s good-slope → 120pts "PERFECT SLOPE!" |
| ~~C11~~ ✅ | Chalti rail — MovingRail.java + MovingRailSection.java (trampoline→elevated rail combo) |
| ~~C13~~ ✅ | Trampoline — Trampoline.java, LAUNCH_V=14, +75 trick score "TRAMPOLINE!" |
- **Files:** `meta/World.java`, `actors3/BouncePad.java`, `terrain/SkiJumpRamp.java`, `terrain/TerrainManager.java`, `ui/TrickBookPanel.java`, `screens/GameScreen.java`

---

## Phase E — UI/Flow & release

### ✅ Batch E1 — UI/flow polish — MUKAMMAL (2026-12-12)
| Task | Kaam |
|---|---|
| ~~X1~~ ✅ | SplashScreen mein layered mountain silhouettes (ShapeRenderer, koi asset nahi) |
| ~~X2~~ ✅ | LoadingScreen: 10 extra tips (5→15) + mountain silhouettes in background |
| ~~X3~~ ✅ | Screen transition: snow-white flash (0.08s) → black fade (0.32s) for "burst through snow" feel |
| ~~U6~~ ✅ | BigRewardOverlay — golden banner + bounceOut slide-in jab missions complete hon |
| U11 🟡 | Photo mode — pause screen mein screenshot button pehle se hai; dedicated panel baad mein |
| ~~U12~~ ✅ | Icon set — 6 naye MorePanel icons: WORD_HUNT, WEEKLY, PRIZE_MACHINE, PETS, VEHICLES, GADGETS |
| ~~X4~~ ✅ | Cinematic camera fly-in — 2.5s ease-in from zoomed-out/high to play position on each run start |
- **Files:** `screens/SplashScreen.java`, `screens/LoadingScreen.java`, `screens/GameScreen.java`, `ui/BigRewardOverlay.java`, `GameManager.java`
- **Files:** `ui/IconArt`, `LoadingScreen`, transitions

### ✅ Batch E2 — Takneek & release (green tasks mukammal — 2026-12-12)
| Task | Kaam | Flag |
|---|---|---|
| ~~P1~~ ✅ | Restart: skip LoadingScreen when assets loaded; direct GameScreen; exit fade 0.35→0.22s | 🟢 |
| ~~P3~~ ✅ | GC: `tmpCam` reuse in Performer.act() — 1 Vector2 alloc/frame removed; camSpot hot path | 🟢 |
| ~~P4~~ ✅ | 5 languages: es, pt, fr, de, in — full i18n strings | 🟢 |
| ~~P12~~ ✅ | `Feel.java` — feel constants (speeds, zoom, hit-stop, audio vols, timing) | 🟢 |
| ~~P8~~ ✅ | Accessibility: `isLargeText()`+`hudTextScale()` wired into RideHud; settings toggle col2 row3 | 🟢 |
| ~~P10~~ ✅ | Analytics: session_start, run_start, reviveOffered/Decision, shopOpened, dailyClaimed, missionsComplete | 🟢 |
| P2 **M** | 60fps + 10-min garmi test | 📱 |
| P6 **M** | Crash nigrani | 📱 |
| ~~P7~~ ✅ | Store listing updated: Glider + new terrain + cloud save mention; v1.2.6 changelog written | 🟡/manual |
| ~~P5~~ ✅ | Cloud save — CloudSave interface, GpgsCloudSave (GPGS Snapshots), SaveSchema toJson/mergeFromJson | 🟡 |
| P11 **M** | GPLv3 source-link faisla | 🟡 |
| ~~B2~~ ✅ | Notification/themed icon: `ic_notification.xml` + `<monochrome>` in adaptive icon (Android 13+) | 🟢 |
- **Note:** P2/P6 phone par; P5/P7/P11 aap ke faisle/manual.

---

## Khulasa — baqi batches

| # | Batch | Tasks | Lazmi | Flag |
|---|---|---|---|---|
| 7 | C3 Rider animation | F1 (1 task baqi) | 1 | 🟢 |
| ~~8~~ | ~~C4 Audio~~ ✅ | A1,A2,A3,A4,A5,A6,A8 | 1 | 🟢 |
| ~~9~~ | ~~D1 Daily/wapsi~~ ✅ | R1–R6,R8 | 0 | 🟢 |
| ~~10~~ | ~~D2 Garage depth~~ ✅ | G2–G9 | 0 | 🟢 |
| ~~11~~ | ~~D3 Extended terrain/tricks~~ ✅ | T4–T15,C5,C6,C9–C13 | 6 🟡 | 🟢 |
| ~~12~~ | ~~E1 UI/flow polish~~ ✅ | U6,U11,U12,X1–X4 | 3 🟡 | 🟢 |
| ~~—~~ | ~~C2 Speed feel~~ ✅ | F3,F4 | 0 | 🟡→✅ |
| — | E2 Takneek/release | P1–P12,B2 | 5 | 📱/🟡 mix |

**Mashwara:** C4 → D1 → D2 → E1 tarteeb mein karo. C2 aap ki haan par.