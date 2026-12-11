# MERGE_PLAN — Baqi kaam, "ek go" ke batches

> **Maqsad:** NEW_PLAN.md ke baqi ~111 kaam ko aise guchhon (batches) mein toda hai ke **har batch ek hi session/go** mein ban kar verify ho sake — ek jaise code ko chhute hain, aapas mein judе hain, aur ek saath screenshot/desktop par parkhe ja sakte hain.
>
> **Tarteeb usool:** (1) pehle **Lazmi (M)** + zyada asar, (2) jo cheez pehle wali par bane uske baad, (3) 🟡 ijazat-wale alag (aap ki haan ke baghair nahi).
> **Verify:** har batch desktop par `:desktop:run` + probe/screenshot se, physics wale headless probe se pehle (AGENTS.md usool).
> **Nishan:** 🔴 Lazmi-heavy · 🟢 ban/verify desktop par · 🟡 aap ki ijazat chahiye · 📱 phone/device chahiye

**Ho chuka (16):** B1 · N1 · U1 · U2 · U3 · U4 · U5 · U7 · U8 · U10 · F2 · M4 · M6 · P9 · **C1 grind** · (+ mode mastery, rank greeting, 5 riders)

---

## Phase A — Core gameplay (pehle yeh: sabse zyada asar)

### 🔴🟢 Batch A1 — Air tricks & landing (grind ke saath natural jodi)
| Task | Kaam |
|---|---|
| C2 **M** | Grab tricks (Indy / Method / Nose) — hawa mein tap-hold |
| C3 S | Landing darje: PERFECT / GOOD / ROUGH |
| C4 S | Near-miss chain (3 = bonus) |
| C7 S | Flip ka "safe zone" halqa (seekhne ke liye) |
- **Files:** `Performer.java`, `GameScreen` (banner/score), `GameManager.addTrickScore`
- **Kyun ek go:** sab air/landing logic ek jagah (Performer state machine); C1 grind ka pattern dobara use hoga.
- **Verify:** headless probe (grab + landing grades) → in-game screenshot (banner "INDY", "PERFECT").

### 🔴🟢 Batch A2 — Terrain variety (har run alag lage)
| Task | Kaam |
|---|---|
| T1 **M** | 6 naye section (roller, double-jump, steps, ramp+chhalang, jami jheel, wadi) |
| T2 **M** | Mushkil ke 4 darje (0–1 / 1–3 / 3–6 / 6+ km) |
| T3 **M** | Naye khatre (gira darakht, barf dher, toot-ta pul, latakti barf) |
| T6 S | Torne wali cheezein (snowman, dher, jhandi) → coin |
- **Files:** `terrain/` package (naye Section classes), `TerrainManager` (selection + difficulty), `PoolsManager`
- **Kyun ek go:** sab `terrain/` mein; difficulty selection section-spawn ke saath hi likhni behtar.
- **Verify:** 60s auto-run, har section ek dafa dikhe (screenshot), crash/overlap na ho.

### 🔴🟢 Batch A3 — Score, multiplier, power
| Task | Kaam |
|---|---|
| M2 **M** | Mustaqil multiplier (had x30) |
| N7 **M** | Power meter (60 coin → rider power) |
| M11 C | Raftar se chhota multiplier |
| N6 S | Run ke baad "bank" ginti |
| N3 S | Coin streak ka sur |
| N4 S | Qatar ki lehar (coin line animation) |
- **Files:** `GameManager`, HUD (`GameFx`), `Performer.getPowers`, `Wallet`
- **Kyun ek go:** sab scoring/HUD; multiplier + power meter ek number-pipeline hain.
- **Verify:** run mein multiplier barhta dikhe, power meter bharे, game-over par bank ginti.

---

## Phase B — Progression & onboarding

### 🔴🟢 Batch B1 — Levels & goals (lamba maqsad)
| Task | Kaam |
|---|---|
| M1 **M** | 60 levels × 3 goals = 180 (`GOALS.md`), mushkil goal coin se skip |
| M8 S | "Agla hadaf" Game Over par |
| M5 🔧 | Badges 7 → 40 (abhi 14) |
| U9 S | Pause mein aaj ke goals |
- **Files:** naya `meta/Goals.java` + `GOALS.md`, `GameManager`, Missions panel, ResultsCard
- **Kyun ek go:** goals ka data model ek jagah; game-over + pause bas usay dikhate hain.
- **Verify:** goal poora hone par tick + inaam, game-over par agla hadaf.

### 🟢 Batch B2 — Pehla minute & tutorial
| Task | Kaam |
|---|---|
| O1 **M** | Pehla run khaas |
| O2 **M** | Hands-on tutorial (flip, grind, grab pehli baar) |
| O3 S | Pehle 3 run ke aasan goals + foran inaam |
| O4 S | "Kya naya hai" card |
| O6 S | Pehle session ka funnel naapna |
- **Files:** `GameScreen` (coach hints — pehle se hai), `LoadingScreen`, naya onboarding flag in SaveSchema
- **Kyun ek go:** sab "pehli dafa" state par chalte hain; coach-hint system (U4) pehle se maujood.
- **Verify:** fresh save (naya user.home) se chalा kar tutorial dikhe.

---

## Phase C — Feel, animation, audio (polish, physics untouched)

### 🟢 Batch C1 — Camera & juice (sirf render, physics nahi)
| Task | Kaam |
|---|---|
| F5 S | Board ki lakeer, barf ki chamak, narm saaye |
| F6 S | Radd-e-amal: darakht se barf, parinday, hiran |
| F11 C | Landing par camera halka dhakka (render offset) |
| F12 S | Barf ke zarrat raftar ke saath |
| F13 S | Screen shake: kam magar zordaar (crash/avalanche/landing) |
- **Files:** `GameFx`, `LatoStage3D` (render only), particle pools — **Performer physics ko haath nahi**
- **Verify:** screenshot (lakeer/zarrat), smoothness probe (physics behtar na bigde).

### 🟡 Batch C2 — Speed feel (ijazat chahiye — camera)
| Task | Kaam |
|---|---|
| F3 **M** 🟡 | Speed lines + halka zoom |
| F4 **M** 🟡 | Zoom-out ki had (sawar bara) |
- **Note:** 🟡 camera ko chhuta hai — AGENTS.md mein camera changes hassas hain. **Aap ki haan par.**

### 🟢 Batch C3 — Rider animation
| Task | Kaam |
|---|---|
| F1 🔧 **M** | Sawar ki poori animation set (§4.6) |
| F7 S | Girne ke baad phisalna + uthna |
| F8 S | Scarf combo ke saath lamba |
| G10 C | Title par aap ka rider + jeet ka pose |
- **Files:** `ui/RiderArt.java`, `Performer` pose hooks
- **Verify:** har pose (ride/grind/air/crash/win) screenshot.

### 🟢 Batch C4 — Audio (poora sound nizaam)
| Task | Kaam |
|---|---|
| A1 **M** | Music ki 3 partein |
| A2 S | Ilaqe ka saaz |
| A3 S | Naye effects (coin line, grind, grab, perfect) |
| A4 🔧 | Crash par khamoshi ka lamha |
| A5 C | Raftar ke saath hawa |
| A6 🔧 | UI ki 4 awazein + haptic |
| A8 🔧 | Awaz ka mix (loudness) |
- **Files:** `utils/Sfx.java` (GRIND event pehle se), music manager, `A.java` assets
- **Kyun ek go:** sab audio ek registry; assets ek saath add karna behtar.
- **Verify:** desktop par sun kar + console log (no missing-asset).

---

## Phase D — Content depth (progression ke baad)

### 🟢 Batch D1 — Daily / wapsi
R1 word hunt · R2 daily run (seed=date) · R3 7-din calendar+streak · R4 pehla-run double+muft revive · R5 daily missions 3→12 · R6 weekly hunt · R8 seasonal track
- **Files:** `meta/` daily classes, SaveSchema dates. **R7 🟡 notification alag.**

### 🟢 Batch D2 — Garage: gear, pets, vehicles, collection
G2 saman · G3 paltu · G4 board asar · G5 sawariyan (sled/snowmobile/yeti) · G6 prize machine · G7 collection album · G8 gadgets · G9 garage preview zinda
- **Files:** `meta/Garage.java`, garage UI, `ui/RiderArt`. (Unlock flag se sab testable.)

### 🟢 Batch D3 — Extended terrain & tricks (baad mein)
T4 avalanche · T5 tunnel/pul · T7 ilaqa banner+music · T8 2 naye biome · T9 upar raasta · T10 raat roshan kinara · T13 bhedein · T14 updraft · T15 chhupi jagah · C5 bounce · C6 glider · C9 trick book · C10 perfect-slope · C11 chalti rail · C12 ski-jump ramp · C13 trampoline/zipline
- **Note:** bada guchha — 2-3 go mein tootega. C8 wall-ride 🟡.

---

## Phase E — UI/Flow & release

### 🟢 Batch E1 — UI/flow polish
U6 inaam lamha · U11 photo mode · U12 icon set mukammal · X1 splash · X2 loading manzar · X3 tabadle · X4 title→ride camera
- **Files:** `ui/IconArt`, `LoadingScreen`, transitions

### 📱🔧 Batch E2 — Takneek & release (zyada tar device/release)
| Task | Kaam | Flag |
|---|---|---|
| P1 **M** | Restart ≤ 1s bina jhatke | 🟢 |
| P3 S | GC jhatke khatam | 🟢 |
| P4 S | Zabanein (Spanish/Portuguese/French/German/Indonesian…) | 🟢 |
| P12 S | "Feel bible" → `Feel.java` | 🟢 |
| P8 S | Accessibility (bara text, ek-haath) | 🟢 |
| P10 S | Analytics funnel events | 🟢 |
| P2 **M** | 60fps + 10-min garmi test | 📱 |
| P6 **M** | Crash nigrani | 📱 |
| P7 **M** | Store: naam, description, video | 🟡/manual |
| P5 S | Cloud save | 🟡 |
| P11 **M** | GPLv3 source-link faisla | 🟡 |
| B2 S | Notification/themed icon | 🟢 |
- **Note:** P2/P6 phone par; P5/P7/P11 aap ke faisle/manual.

---

## Khulasa — "ek go" batches ki tarteeb

| # | Batch | Kaam | Lazmi | Flag |
|---|---|---|---|---|
| 1 | A1 Air tricks & landing | C2,C3,C4,C7 | 1 | 🟢 |
| 2 | A2 Terrain variety | T1,T2,T3,T6 | 3 | 🟢 |
| 3 | A3 Score/multiplier/power | M2,N7,M11,N6,N3,N4 | 2 | 🟢 |
| 4 | B1 Levels & goals | M1,M8,M5,U9 | 1 | 🟢 |
| 5 | B2 Pehla minute & tutorial | O1,O2,O3,O4,O6 | 2 | 🟢 |
| 6 | C1 Camera & juice | F5,F6,F11,F12,F13 | 0 | 🟢 |
| 7 | C3 Rider animation | F1,F7,F8,G10 | 1 | 🟢 |
| 8 | C4 Audio | A1,A2,A3,A4,A5,A6,A8 | 1 | 🟢 |
| 9 | D1 Daily/wapsi | R1–R6,R8 | 1 | 🟢 |
| 10 | D2 Garage depth | G2–G9 | 0 | 🟢 |
| 11 | D3 Extended terrain/tricks | T4–T15,C5,C6,C9–C13 | 0 | 🟢 (2-3 go) |
| 12 | E1 UI/flow polish | U6,U11,U12,X1–X4 | 0 | 🟢 |
| — | C2 Speed feel | F3,F4 | 2 | 🟡 ijazat |
| — | E2 Takneek/release | P1–P12,B2 | 5 | 📱/🟡 mix |

**Mashwara:** Batch 1 → 2 → 3 → 4 tarteeb se (yeh "core loop" mukammal karte hain), phir polish (6,7,8). Har batch apna commit + screenshot.
