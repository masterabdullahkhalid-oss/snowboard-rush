/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;

import ardash.gdx.scenes.scene2d.ui.ShadowLabel;
import ardash.gdx.scenes.scene3d.Group3D;
import ardash.lato.A;
import ardash.lato.A.ARAsset;

/**
 * (P9) The pickup flourishes lifted out of GameScreen: the coin / treasure fly-to-HUD, the spark burst and
 * the coin shower. These are HUD-stage visuals driven entirely by scene2d Actions — nothing here advances
 * the world or game state, it only reads GameScreen's stage and HUD-target references. Behaviour is
 * identical to the code that used to live inline; it is one class now so GameScreen is smaller.
 */
class GameFx {

	private final GameScreen gs;
	private int activeCoinFlyers = 0; // soft cap on concurrent fly-to-HUD coins (frenzy can pick up many fast)

	GameFx(GameScreen gs) {
		this.gs = gs;
	}

	public void onCoinCollected(float wx, float wy, float wz, final int kind) {
		if (ardash.lato.Settings.isReduceMotion() || gs.guiStage == null || gs.stage3d == null || activeCoinFlyers > 24)
			return;
		final Vector3 sp = gs.stage3d.getViewport().project(new Vector3(wx, wy, wz));
		if (sp.z < 0f || sp.z > 1f) return; // behind the camera / clipped
		final float w = gs.guiStage.getWidth();
		final float h = gs.guiStage.getHeight();
		if (sp.x < -60f || sp.x > w + 60f || sp.y < -60f || sp.y > h + 60f) return; // well off-screen
		// target = the coin counter (top-left); fall back to a sensible anchor if it isn't laid out yet
		float tx = w * 0.12f, ty = h * 0.93f;
		if (gs.lblCoins != null) {
			final Vector2 t = gs.lblCoins.localToStageCoordinates(new Vector2(gs.lblCoins.getWidth() * 0.5f, gs.lblCoins.getHeight() * 0.5f));
			if (t.x != 0f || t.y != 0f) { tx = t.x; ty = t.y; }
		}
		final boolean rich = kind != ardash.lato.meta.Rules.COIN_GOLD;
		final int flyers = kind == ardash.lato.meta.Rules.COIN_AURORA ? 5 : rich ? 3 : 1;
		final float sz = Math.max(14f, h * (rich ? 0.040f : 0.032f));
		spawnBurst(sp.x, sp.y, sz, ardash.lato.ui.CoinArt.tint(kind),
				kind == ardash.lato.meta.Rules.COIN_AURORA ? 2 : rich ? 1 : 0);
		for (int i = 0; i < flyers; i++)
			gs.guiStage.addActor(flyer(ardash.lato.ui.CoinArt.region(kind), sp.x, sp.y, tx, ty, sz, i, flyers));
		if (rich) {
			final Label plus = new ShadowLabel("+" + gs.gm.getCoinValue() * ardash.lato.meta.Rules.coinWorth(kind),
					A.LabelStyleAsset.SMALL_TEXT.style);
			plus.setColor(ardash.lato.ui.CoinArt.tint(kind));
			plus.setFontScale(kind == ardash.lato.meta.Rules.COIN_AURORA ? 1.7f : 1.35f);
			plus.setPosition(sp.x + sz * 0.6f, sp.y + sz * 0.4f);
			plus.setTouchable(Touchable.disabled);
			plus.addAction(Actions.sequence(
				Actions.parallel(
					Actions.moveBy(0f, h * 0.07f, 0.7f, Interpolation.pow2Out),
					Actions.sequence(Actions.delay(0.4f), Actions.fadeOut(0.3f))),
				Actions.removeActor()));
			gs.guiStage.addActor(plus);
		}
	}

	/** A gem, letter, key or chest was taken: sparks, a flight to the bottom of the screen and the report there. */
	public void onTreasureCollected(float wx, float wy, float wz, int type, int set, int index) {
		if (gs.riderAura != null)
			gs.riderAura.burst(type == ardash.lato.meta.Treasures.GEM ? new Color(0.31f, 0.94f, 0.75f, 1f)
					: new Color(1f, 0.82f, 0.28f, 1f));
		if (gs.guiStage == null || gs.stage3d == null || gs.treasureStrip == null)
			return;
		final ardash.lato.meta.Treasures treasures = gs.gm.getTreasures();
		final ardash.lato.meta.Treasures.Reward reward = gs.gm.getLastReward();
		if (type == ardash.lato.meta.Treasures.GEM) {
			final long gems = gs.gm.getWallet().gems();
			gs.treasureStrip.show(type, "Gem", gems + (gems == 1 ? " gem" : " gems"));
		} else if (type == ardash.lato.meta.Treasures.KEY) {
			gs.treasureStrip.show(type, "Treasure key", "A chest is waiting ahead");
		} else if (type == ardash.lato.meta.Treasures.CHEST) {
			if (reward == null) {
				gs.treasureStrip.show(type, "Locked chest", "Find a key first");
			} else {
				gs.treasureStrip.show(type, "Chest opened", reward.describe());
				coinShower();
			}
		} else {
			final String word = ardash.lato.meta.Treasures.SETS[set];
			final boolean done = reward != null && reward.completedSet == set;
			final int owned = done ? (1 << word.length()) - 1 : treasures.letters(set);
			gs.treasureStrip.showLetters(set, owned, index, done ? word + " complete!" : "Letter " + word.charAt(index),
					done ? reward.describe() : Integer.bitCount(owned) + " of " + word.length());
			if (done)
				coinShower();
		}
		if (ardash.lato.Settings.isReduceMotion())
			return;
		final Vector3 sp = gs.stage3d.getViewport().project(new Vector3(wx, wy, wz));
		final float sz = gs.guiStage.getHeight() * 0.06f;
		spawnBurst(sp.x, sp.y, sz * 0.7f, ardash.lato.ui.TreasureArt.tint(type), 2);
		final TextureRegion picture = type == ardash.lato.meta.Treasures.LETTER
				? ardash.lato.ui.TreasureArt.letter(ardash.lato.meta.Treasures.SETS[set].charAt(index))
				: ardash.lato.ui.TreasureArt.region(type);
		gs.guiStage.addActor(flyer(picture, sp.x, sp.y, gs.treasureStrip.targetX(), gs.treasureStrip.targetY(), sz, 0, 1));
	}

	/** One small coin that swings out from the pickup and sweeps up into the counter, flipping as it goes. */
	private Image flyer(TextureRegion picture, final float sx, final float sy, final float tx, final float ty,
			final float sz, int index, int total) {
		final Image coin = new Image(picture);
		coin.setSize(sz, sz);
		coin.setOrigin(Align.center);
		coin.setPosition(sx - sz * 0.5f, sy - sz * 0.5f);
		coin.setTouchable(Touchable.disabled);
		// a single coin arcs a little; several fan out before they gather
		final float angle = total == 1 ? 60f : 200f - index * (220f / (total - 1));
		final float swing = sz * (total == 1 ? 3f : 4.5f);
		final float bx = sx + MathUtils.cosDeg(angle) * swing, by = sy + MathUtils.sinDeg(angle) * swing;
		final TemporalAction flight = new TemporalAction(0.55f + index * 0.06f) {
			@Override
			protected void update(float t) {
				final float p = Interpolation.sine.apply(t), q = 1f - p;
				actor.setPosition(q * q * sx + 2f * q * p * bx + p * p * tx - sz * 0.5f,
						q * q * sy + 2f * q * p * by + p * p * ty - sz * 0.5f);
				actor.setScale((1f - 0.45f * p) * Math.max(0.18f, Math.abs(MathUtils.cos(t * 14f))), 1f - 0.45f * p);
			}
		};
		activeCoinFlyers++;
		coin.addAction(Actions.sequence(
			flight,
			Actions.run(new Runnable() { public void run() { activeCoinFlyers--; } }),
			Actions.removeActor()));
		return coin;
	}

	/** Flash, ring and twinkles where something was taken; a higher rank throws more, farther. */
	private void spawnBurst(float sx, float sy, float sz, Color tint, int rank) {
		for (int i = 0; i < 2; i++) { // a quick bright flash, then a wider ring of light
			final float size = sz * (i == 0 ? 2.2f : 1.4f);
			final Image glow = new Image(A.getTextureRegion(ARAsset.GLOW));
			glow.setColor(tint.r, tint.g, tint.b, i == 0 ? 0.8f : 0.5f);
			glow.setSize(size, size);
			glow.setOrigin(Align.center);
			glow.setPosition(sx - size * 0.5f, sy - size * 0.5f);
			glow.setTouchable(Touchable.disabled);
			final float grow = (i == 0 ? 1.9f : 3.6f) * (1f + 0.35f * rank), time = i == 0 ? 0.22f : 0.4f;
			glow.addAction(Actions.sequence(
				Actions.parallel(Actions.scaleTo(grow, grow, time, Interpolation.pow2Out), Actions.fadeOut(time)),
				Actions.removeActor()));
			gs.guiStage.addActor(glow);
		}
		final int sparks = 5 + rank * 5;
		for (int i = 0; i < sparks; i++) {
			final float ang = (i / (float) sparks) * 360f + MathUtils.random(-14f, 14f);
			final float dist = sz * MathUtils.random(1.3f, 2.4f + rank);
			final float size = sz * MathUtils.random(0.55f, 0.95f);
			final Image spark = new Image(ardash.lato.ui.CoinArt.sparkle());
			if (i % 2 == 0)
				spark.setColor(tint);
			spark.setSize(size, size);
			spark.setOrigin(Align.center);
			spark.setPosition(sx - size * 0.5f, sy - size * 0.5f);
			spark.setTouchable(Touchable.disabled);
			final float time = 0.35f + 0.12f * rank;
			spark.addAction(Actions.sequence(
				Actions.parallel(
					Actions.moveBy(MathUtils.cosDeg(ang) * dist, MathUtils.sinDeg(ang) * dist, time, Interpolation.pow2Out),
					Actions.rotateBy(160f, time),
					Actions.scaleTo(0.1f, 0.1f, time, Interpolation.pow2In)),
				Actions.removeActor()));
			gs.guiStage.addActor(spark);
		}
	}

	/**
	 * F6: Snow burst from a tree/obstacle when the rider passes close — a soft white sparkle shower
	 * at the obstacle's world position. Off under reduce-motion, no game-state side-effects.
	 */
	public void treeSnowBurst(float wx, float wy, float wz) {
		if (ardash.lato.Settings.isReduceMotion() || gs.guiStage == null || gs.stage3d == null) return;
		final Vector3 sp = gs.stage3d.getViewport().project(new Vector3(wx, wy, wz));
		if (sp.z < 0f || sp.z > 1f) return;
		final float sz = gs.guiStage.getHeight() * 0.025f;
		final Color snow = new Color(0.92f, 0.96f, 1f, 1f);
		for (int i = 0; i < 8; i++) {
			final float ang = i * 45f + MathUtils.random(-20f, 20f);
			final float dist = sz * MathUtils.random(1.5f, 3.5f);
			final float size = sz * MathUtils.random(0.4f, 0.9f);
			final Image flake = new Image(ardash.lato.ui.CoinArt.sparkle());
			flake.setColor(snow.r, snow.g, snow.b, MathUtils.random(0.5f, 0.9f));
			flake.setSize(size, size);
			flake.setOrigin(Align.center);
			flake.setPosition(sp.x - size * 0.5f, sp.y + sz + MathUtils.random(-sz * 0.5f, sz * 0.5f));
			flake.setTouchable(Touchable.disabled);
			final float t = 0.5f + MathUtils.random(0.2f);
			flake.addAction(Actions.sequence(
				Actions.parallel(
					Actions.moveBy(MathUtils.cosDeg(ang) * dist, MathUtils.sinDeg(ang) * dist + sz * 0.5f, t, Interpolation.swingOut),
					Actions.fadeOut(t, Interpolation.pow2In)),
				Actions.removeActor()));
			gs.guiStage.addActor(flake);
		}
	}

	/**
	 * Coin-shower celebration — a burst of gold coins that rain down the top of the screen, for a big
	 * positive moment (coin frenzy = coins worth double, or a chest). Off under reduce-motion, soft
	 * self-limiting. Visual-only, nothing outside the HUD stage touched.
	 */
	public void coinShower() {
		if (ardash.lato.Settings.isReduceMotion() || gs.guiStage == null)
			return;
		final float w = gs.guiStage.getWidth();
		final float h = gs.guiStage.getHeight();
		final int count = 22;
		for (int i = 0; i < count; i++) {
			final Image coin = new Image(ardash.lato.ui.CoinArt.region());
			final float sz = h * MathUtils.random(0.018f, 0.032f);
			coin.setSize(sz, sz);
			coin.setOrigin(Align.center);
			coin.setPosition(MathUtils.random(w * 0.1f, w * 0.9f), h + MathUtils.random(0f, h * 0.3f));
			coin.setTouchable(Touchable.disabled);
			final float fall = h * MathUtils.random(0.85f, 1.25f);
			final float drift = MathUtils.random(-w * 0.08f, w * 0.08f);
			final float dur = MathUtils.random(1.1f, 1.8f);
			coin.addAction(Actions.sequence(
				Actions.delay(MathUtils.random(0f, 0.45f)),
				Actions.parallel(
					Actions.moveBy(drift, -fall, dur, Interpolation.pow2In),
					Actions.rotateBy(MathUtils.random(180f, 540f), dur),
					Actions.sequence(Actions.delay(dur * 0.5f), Actions.fadeOut(dur * 0.5f))),
				Actions.removeActor()));
			gs.guiStage.addActor(coin);
		}
	}

	/**
	 * (P9) Ambient screen-space overlays built onto the HUD stage: the speed-rush dark edges, the coin-frenzy
	 * gold edges and the drifting motes. All self-driving (each actor's own act()/draw() reads live state and
	 * gates itself on reduce-motion / LOW quality) — identical to the code that used to live inline in
	 * GameScreen.buildGui(), added at the same point so stage z-order is unchanged.
	 */
	void addAmbientOverlays() {
		// speed-rush edge overlay — subtle dark bars at the left/right screen edges whose alpha
		// rises with the (already low-passed) camera speed, giving a sense of velocity at top speed.
		// Driven by the SMOOTHED camSpeedPercentage so it never follows the raw speed sawtooth (AGENTS).
		// Gated: OFF under reduce-motion, OFF on LOW quality (weak phones / motion-sensitive users).
		for (int side = 0; side < 2; side++) {
			final boolean left = (side == 0);
			final float[] edgeW = { 120f }; // bar width, set by layout()
			final Image speedEdge = new Image(A.getTextureRegion(ARAsset.FOG_PIX)) {
				public void act(float delta) {
					super.act(delta);
					if (gs.performer == null
							|| ardash.lato.Settings.isReduceMotion()
							|| ardash.lato.Settings.getQuality() == ardash.lato.Settings.QUALITY_LOW) {
						setVisible(false);
						return;
					}
					// only kick in past ~55% speed, ramp to a gentle cap
					final float pct = gs.performer.getCamSpeedPercentage();
					final float t = MathUtils.clamp((pct - 0.55f) / 0.45f, 0f, 1f);
					setVisible(t > 0.01f);
					getColor().a = t * 0.16f;
				}
			};
			speedEdge.setColor(0f, 0f, 0f, 0f); // neutral dark edge, alpha driven in act()
			gs.layout(new GameScreen.HudLayout() {
				public void apply(int w, int h) {
					edgeW[0] = w * 0.12f;
					speedEdge.setBounds(left ? 0f : w - edgeW[0], 0f, edgeW[0], h);
				}
			});
			speedEdge.setVisible(false);
			speedEdge.setTouchable(Touchable.disabled);
			gs.guiStage.addActor(speedEdge);
		}

		// coin-frenzy edge glow — warm gold bars at the left/right edges while a frenzy is active, pulsing
		// gently and fading out with the frenzy timer. Mirrors the speed-edge overlay; screen-anchored.
		// OFF on LOW quality; static (no pulse) under reduce-motion. Celebrates the double-coins window.
		for (int side = 0; side < 2; side++) {
			final boolean left = (side == 0);
			final float[] gEdgeW = { 120f };
			final float[] gPulse = { 0f };
			final Image frenzyEdge = new Image(A.getTextureRegion(ARAsset.FOG_PIX)) {
				public void act(float delta) {
					super.act(delta);
					if (gs.performer == null
							|| ardash.lato.Settings.getQuality() == ardash.lato.Settings.QUALITY_LOW
							|| !gs.gm.isFrenzyActive()) {
						setVisible(false);
						return;
					}
					setVisible(true);
					gPulse[0] += delta;
					final float pulse = ardash.lato.Settings.isReduceMotion() ? 0.8f
							: (0.6f + 0.4f * (0.5f + 0.5f * MathUtils.sin(gPulse[0] * 5f)));
					getColor().a = gs.gm.getFrenzyFraction() * 0.22f * pulse; // fades as the frenzy runs out
				}
			};
			frenzyEdge.setColor(1f, 0.82f, 0.28f, 0f); // warm gold, alpha driven in act()
			gs.layout(new GameScreen.HudLayout() {
				public void apply(int w, int h) {
					gEdgeW[0] = w * 0.14f;
					frenzyEdge.setBounds(left ? 0f : w - gEdgeW[0], 0f, gEdgeW[0], h);
				}
			});
			frenzyEdge.setVisible(false);
			frenzyEdge.setTouchable(Touchable.disabled);
			gs.guiStage.addActor(frenzyEdge);
		}

		// ambient motes — a sparse layer of soft, slow-rising specks (snow-dust / pollen) drifting across the
		// whole screen, giving the air depth and life (Alto-style). Screen-space, allocation-free, ~20 cheap
		// GLOW quads. Pushed behind the HUD (toBack); OFF on LOW quality + reduce-motion; a touch brighter at night.
		if (!ardash.lato.Settings.isReduceMotion() && ardash.lato.Settings.getQuality() != ardash.lato.Settings.QUALITY_LOW) {
			final TextureRegion moteTex = A.getTextureRegion(ARAsset.GLOW);
			final com.badlogic.gdx.scenes.scene2d.Actor motes = new com.badlogic.gdx.scenes.scene2d.Actor() {
				final int N = 20;
				final float[] mx = new float[N], my = new float[N], ms = new float[N], mvx = new float[N], mvy = new float[N], mph = new float[N];
				boolean seeded = false;
				float nightMix = 0f;
				void seed(float w, float h) {
					for (int i = 0; i < N; i++) {
						mx[i] = MathUtils.random(0f, w);
						my[i] = MathUtils.random(0f, h);
						ms[i] = h * MathUtils.random(0.006f, 0.018f); // speck size
						mvx[i] = w * MathUtils.random(-0.01f, 0.01f); // gentle sideways drift
						mvy[i] = h * MathUtils.random(0.006f, 0.02f); // slowly rise
						mph[i] = MathUtils.random(0f, 6.2831855f);     // twinkle phase
					}
					seeded = true;
				}
				@Override public void act(float delta) {
					super.act(delta);
					if (getStage() == null) return;
					final float w = getStage().getWidth(), h = getStage().getHeight();
					if (!seeded) { if (w > 0) seed(w, h); return; }
					final float nt = (gs.weather != null && gs.weather.getCurrentColorSchema().equals(ardash.lato.weather.EnvColors.NIGHT)) ? 1f : 0f;
					nightMix += (nt - nightMix) * Math.min(1f, delta / 2.5f); // ease toward day/night
					for (int i = 0; i < N; i++) {
						mx[i] += mvx[i] * delta;
						my[i] += mvy[i] * delta;
						mph[i] += delta;
						if (my[i] > h + ms[i]) { my[i] = -ms[i]; mx[i] = MathUtils.random(0f, w); }
						if (mx[i] < -ms[i]) mx[i] = w + ms[i]; else if (mx[i] > w + ms[i]) mx[i] = -ms[i];
					}
				}
				@Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
					if (!seeded) return;
					final float base = (0.10f + 0.07f * nightMix) * parentAlpha * getColor().a;
					for (int i = 0; i < N; i++) {
						final float tw = 0.6f + 0.4f * (0.5f + 0.5f * MathUtils.sin(mph[i] * 1.5f));
						batch.setColor(1f, 1f, 1f, base * tw);
						batch.draw(moteTex, mx[i] - ms[i] * 0.5f, my[i] - ms[i] * 0.5f, ms[i], ms[i]);
					}
					batch.setColor(1f, 1f, 1f, 1f); // restore for later HUD actors
				}
			};
			motes.setTouchable(Touchable.disabled);
			gs.guiStage.addActor(motes);
			motes.toBack(); // behind all HUD text/overlays
		}

		// C7: safe-zone rotation guide ring — drawn around the performer while airborne
		// Shows the two safe-landing arcs (near-upright: green) and the crash zones (red), so newcomers
		// learn when to stop spinning. Toggleable in Settings (on by default). Render-only, no physics.
		final com.badlogic.gdx.graphics.glutils.ShapeRenderer safeRing = new com.badlogic.gdx.graphics.glutils.ShapeRenderer();
		gs.guiStage.addActor(new com.badlogic.gdx.scenes.scene2d.Actor() {
			private final com.badlogic.gdx.math.Vector3 proj = new com.badlogic.gdx.math.Vector3();
			@Override public void act(float delta) { super.act(delta); }
			@Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
				if (gs.performer == null || !gs.performer.getState().isInAir()
						|| !ardash.lato.Settings.isSafeZoneVisible()) return;
				// project performer centre from world to screen
				final float px = gs.performer.getX() + gs.performer.getWidth() * 0.5f;
				final float py = gs.performer.getY() + gs.performer.getWidth() * 0.5f;
				gs.stage3d.getViewport().project(proj.set(px, py, 0f));
				final float sx = proj.x, sy = proj.y;
				final float r = gs.stage3d.getViewport().getScreenHeight() * 0.09f; // radius ≈ 9% screen height
				batch.end();
				safeRing.setProjectionMatrix(gs.guiStage.getCamera().combined);
				safeRing.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled);
				// crash zones: heavy rotation (40°–190° and 190°–310°) → semi-transparent red
				safeRing.setColor(0.9f, 0.15f, 0.15f, 0.22f);
				safeRing.arc(sx, sy, r, 40f,  150f, 32); // 40→190
				safeRing.arc(sx, sy, r, 190f, 120f, 32); // 190→310
				// safe zones: near-upright (310°–360° and 0°–40°) → semi-transparent green
				safeRing.setColor(0.1f, 0.85f, 0.3f, 0.25f);
				safeRing.arc(sx, sy, r, 310f, 50f,  16); // 310→360
				safeRing.arc(sx, sy, r, 0f,   40f,  16); // 0→40
				safeRing.end();
				batch.begin();
			}
			@Override public boolean remove() { safeRing.dispose(); return super.remove(); }
		});
	}

	private final Vector3 shade = new Vector3();

	/** (P9) Put the shadow on the snow below the rider, fainter the higher they are. Was GameScreen.shadowUnderRider. */
	void shadowUnderRider(ardash.lato.ui.WorldOverlay world) {
		final float x = gs.performer.getX() + gs.performer.getWidth() * 0.5f;
		final float ground = gs.waveDrawer.getHeightAt(x), above = gs.performer.getY() - ground;
		final float alpha = 0.34f * MathUtils.clamp(1f - above / 8f, 0f, 1f);
		if (above < -1f || alpha <= 0f) {
			world.shadow(0f, 0f, 0f, 0f);
			return;
		}
		final float right = gs.stage3d.getViewport().project(shade.set(x + 1f, ground, 0f)).x;
		gs.stage3d.getViewport().project(shade.set(x, ground, 0f));
		world.shadow(shade.x, shade.y, Math.abs(right - shade.x) * 1.8f, alpha);
	}

	/** (P9) Debug HUD overlay — only built when GameManager.DEBUG_GUI. Was GameScreen.addDebugInfoView. */
	void addDebugInfoView() {
		final LabelStyle lblStyle = A.LabelStyleAsset.DISTANCE_LABEL.style;
		Label fps = new ShadowLabel("fps", lblStyle) {
			@Override
			public void act(float delta) {
				super.act(delta);
				final int countTSections = gs.gm.tm.getSections().size();
				final int countTSegments = gs.waveDrawer.getTSLSize();

				String lblText = "fps: " + Gdx.graphics.getFramesPerSecond();
				lblText += "\nactors: " + gs.stage3d.getRoot().getChildren().size;
				lblText += String.format("\nworld : B %s C %s PC %s", gs.stage3d.world.getBodyCount(), gs.stage3d.world.getContactCount(), gs.performer.currentContacts);
				lblText += String.format("\nposition: %.2f %.2f", gs.performer.getX(), gs.performer.getY());
				lblText += String.format("\nspeed: %.2f %.2f%%", gs.performer.getSpeed(), gs.performer.getSpeedPercentage() * 100f);
				lblText += "\nt-sections: " + countTSections + " t-segments: " + countTSegments;
				lblText += String.format("\nculling : drawn %s of %s", Group3D.draw2Count, Group3D.draw1Count);
				lblText += String.format("\ntime of day: %.2f %s %s fogginess: %.4f",
						gs.weather.currentTOD(), gs.weather.getCurrentColorSchema(), gs.weather.getCurrentPrecip(), gs.weather.getCurrentFog());
				setText(lblText);
			}
		};
		Table mainTable = new Table();
		gs.guiStage.addActor(mainTable);
		mainTable.setFillParent(true);
		mainTable.row().colspan(3).expandX().fillX();
		mainTable.add(fps);
		mainTable.row().expandY();
		mainTable.add();
		mainTable.row();

		Image pause = new Image(A.getTextureRegion(ARAsset.PAUSE));
		pause.setColor(Color.WHITE.cpy());
		pause.getColor().a = .8f;
		mainTable.add(pause).height(40f).width(40f).left();
	}

	/**
	 * (P9) Builds the ride HUD counters: the coin count-up label (+ milestone fanfare), the trick score
	 * chip, the two sky banners (trick + news toast) and the 500 m milestone actor. Verbatim out of
	 * buildGui(); sets gs.lblCoins / gs.trickBanner / gs.toast and adds to the shared mainTable + HUD stage.
	 */
	void buildRideHud(Table mainTable) {
			// coin label — smooth count-up + punch-pop when a coin lands in the counter
			gs.lblCoins = new ShadowLabel("Coins: 0", A.LabelStyleAsset.DISTANCE_LABEL.style) {
				@Override
				public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
					// drawn in the ride display's lettering instead of the label's font
					ardash.lato.ui.CoinCounter.draw(batch, getText(),
							ardash.lato.Settings.isHudMirrored() ? getStage().getWidth() - getStage().getHeight() * 0.2f : getX(), getY() + getHeight(),
							getStage().getHeight(), getFontScaleX(), parentAlpha * getColor().a);
				}

				private float shown = 0f;   // smoothed displayed value
				private int lastTarget = 0; // last real coin count
				private float pop = 1f;     // font-scale punch (1 = rest)
				private int lastCoinMilestone = 0; // highest coin milestone celebrated this run
				public void act(float delta) {
					super.act(delta);
					final int target = gs.gm.getCoinsPickedUpThisRound();
					if (target > lastTarget) {
						pop = 1.45f; // kick the pop on each pickup
						lastTarget = target;
						// coin-milestone fanfare: crossing 50/100/250/500/1000... coins in one run = popup + gold shower + chime
						final int cm = ardash.lato.meta.Rules.coinMilestone(target);
						if (cm > lastCoinMilestone) {
							lastCoinMilestone = cm;
							gs.showTrickPopup(cm + " COINS!");
							gs.coinShower();
							ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.MILESTONE);
						}
					} else if (target < lastTarget) {
						// run reset
						lastTarget = target;
						shown = target;
						lastCoinMilestone = 0;
					}
					shown += (target - shown) * Math.min(1f, delta * 12f);
					pop += (1f - pop) * Math.min(1f, delta * 9f);
					setFontScale(pop);
					setText("Coins: " + Math.round(shown));
				};
			};
			gs.lblCoins.setAlignment(Align.topLeft);
		
			// trick score under the coin counter, with the time left to keep a combo alive
			final ardash.lato.ui.ScoreChip scoreChip = new ardash.lato.ui.ScoreChip() {
				private int lastMult = 1;
				public void act(float delta) {
					final int mult = gs.gm.getComboMultiplier();
					// combo juice: chime when the multiplier climbs (louder on higher combos)
					if (mult > lastMult && mult > 1)
						ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.TRICK, Math.min(0.9f, 0.45f + 0.06f * mult));
					lastMult = mult;
					setVisible(gs.performer.getState().isStarted() && !gs.performer.getState().isCrashed());
					set(gs.gm.getRunScore(), mult, gs.gm.getComboTimeLeft());
					super.act(delta);
				}
			};
			gs.layout(new GameScreen.HudLayout() {
				public void apply(int w, int h) { scoreChip.layout(ardash.lato.Settings.isHudMirrored() ? w - h * 0.2f : 15f, h * 0.845f, h); }
			});
			gs.guiStage.addActor(scoreChip);

			//add labels
			mainTable.setFillParent(true);
			mainTable.row().expandX().fillX().expand().fill();
			mainTable.add(gs.lblCoins).left().pad(15f).padTop(Gdx.graphics.getHeight() * 0.051f); // level with the ride display
			mainTable.add().expandX().right();
			mainTable.row().expandY();

			// the sky banners: tricks high and large, other news smaller below them
			gs.trickBanner = new ardash.lato.ui.TrickBanner(0.66f, ardash.lato.Settings.isReduceMotion());
			gs.toast = new ardash.lato.ui.TrickBanner(0.52f, ardash.lato.Settings.isReduceMotion());
			gs.layout(new GameScreen.HudLayout() {
				public void apply(int w, int h) {
					final float right = w - h * (ardash.lato.Settings.isHudMirrored() ? 0.22f : 0.025f);
					gs.trickBanner.layout(right, h * 0.795f, h);
					gs.toast.layout(right, h * 0.685f, h);
				}
			});
			gs.guiStage.addActor(gs.trickBanner);
			gs.guiStage.addActor(gs.toast);
			// milestone: celebrated every 500 m
			gs.guiStage.addActor(new com.badlogic.gdx.scenes.scene2d.Actor() {
				private int lastShown = 0;
				public void act(float delta) {
					if (!gs.performer.getState().isStarted())
						return;
					final int ms = (gs.performer.getTraveledDistanceMeters() / 500) * 500;
					if (ms >= 500 && ms > lastShown) {
						lastShown = ms;
						ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.MILESTONE); // sound hook
						gs.toast.message(ms + " m!" + gs.gm.awardMilestone(ms));
						if (gs.gm.claimPostcard(ms))
							gs.postcardMetres = ms; // photographed in render(), without the HUD
					}
				}
			});
	}
}
