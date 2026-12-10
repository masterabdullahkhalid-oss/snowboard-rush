package ardash.lato.actors;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.AdvShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.FloatArray;
import com.github.czyzby.kiwi.util.gdx.asset.Disposables;

import ardash.gdx.scenes.scene3d.Group3D;
import ardash.lato.GameManager;
import ardash.lato.Settings;
import ardash.lato.actions.MoreActions;
import ardash.lato.actors.Performer.PerformerListener;
import ardash.lato.terrain.Downer;
import ardash.lato.terrain.Section;
import ardash.lato.terrain.TerrainManager.TerrainListener;
import ardash.lato.terrain.TerrainSegList;
import ardash.lato.weather.AmbientColorChangeListener;
import ardash.lato.weather.EnvColors;

public class WaveDrawer extends Group3D implements Disposable, AmbientColorChangeListener, PerformerListener, TerrainListener {
	/**
	 * Everything that is more than this far behind the Performer can be deleted form the stage
	 */
	public static final float PASSED_TERRAIN = 200f; // longest possible terrain * 2 (if cull to closely then cliffs are not attached to the corners correctly.)

	/**
	 * If there is no terrain this much in front of the Performer, new Terrain should be created.
	 * Must be at least the size of the longest Section. Making it too long will degrade performance.
	 */
	public static final float FUTURE_TERRAIN = 200f;
	
	/**
	 * The size of a step. The amount of meters to move forward to draw the next terrain segment.
	 */
	public static final float DRAW_STEPS=0.5f; // 8.8 good with edges of abyss

	private final ModelBuilder modelBuilder = new ModelBuilder();
	private AdvShapeRenderer sr;
	TerrainSegList terrainSegmentList;
	Vector2 tmpVector = new Vector2(); // can be used by one method atomically
	private Actor ambientColorContainer = new Actor();
	
	/**
	 * list to be used in the draw method to collect points
	 */
	private List<Float> polygonPoints = new ArrayList<Float>(100);

	// --- carve trail (the snow groove the board presses into the surface behind the performer) ---
	private static final float TRAIL_MAX_LEN = 22f;      // how many meters of trail stay behind the player
	private static final float TRAIL_SAMPLE_STEP = 0.5f; // min x-advance before a new trail point is recorded
	private static final float TRAIL_THICK = 0.19f;      // visual depth of the groove (meters)
	/** world-space x,y pairs of recent on-ground positions (oldest first) */
	private final FloatArray carvePts = new FloatArray();
	private float lastCarveX = -Float.MAX_VALUE;

	// --- surface sparkle (sun glinting off the snow) ---
	private static final float SPARKLE_STEP = 1.4f;   // spacing of candidate sparkle spots (meters)
	private static final float SPARKLE_SIZE = 0.13f;  // glint size (meters)
	private static final float SPARKLE_SPEED = 3.0f;  // twinkle speed
	private float sparkleTime = 0f;

	public WaveDrawer(Color color) {
		setName("WaveDrawer");
		setTag(Tag.CENTER);
//		setColor(color);
		sr = new AdvShapeRenderer();
		sr.setAutoShapeType(true); // TODO check what types we draw

//sr.translate(0, 0, 20);
		// path setup
		terrainSegmentList = new TerrainSegList();
//		final HomeHill homehill = new HomeHill();
//		terrainSegmentList.addAllNoOffset(homehill); // TODO init starting area of terrain
//		getGameManager().tm.createNewSection(terrainSegmentList.last());
		// call listener manually		
//		getGameManager().getGameScreen().stage3d.onNewSectionCreated(homehill);

//		Image3D img = new Image3D(1.85f, 10, Color.GOLD, null, modelBuilder, 0);
//		addActor(img);
//		img = new Image3D(10, 10, Color.GOLD, null, modelBuilder, -5);
//		addActor(img);
		ambientColorContainer.setColor(EnvColors.DAY.ambient.cpy());
	}
	
	@Override
		public void act(float delta) {
			super.act(delta);
			ambientColorContainer.act(delta);
			sparkleTime += delta;
			sampleCarveTrail();
		}

	/**
	 * Records the performer's current ground position into the carve-trail buffer (once he has
	 * moved far enough), and drops points that have fallen too far behind him. Only while riding
	 * on the ground - no trail in the air, after a crash, or while dropping into a canyon.
	 */
	private void sampleCarveTrail() {
		final Performer p = getGameScreen().performer;
		if (p == null)
			return;
		final PlayerState st = p.state;
		if (!st.isStarted() || st.isCrashed() || st == PlayerState.DROPPED || st.isInAir())
			return;
		final float cx = p.getX() + p.getWidth() / 2f;
		if (cx - lastCarveX < TRAIL_SAMPLE_STEP)
			return;
		carvePts.add(cx);
		carvePts.add(getHeightAt(cx));
		lastCarveX = cx;
		// prune points that are now further behind than the trail length
		while (carvePts.size >= 2 && cx - carvePts.get(0) > TRAIL_MAX_LEN) {
			carvePts.removeIndex(0); // x
			carvePts.removeIndex(0); // y
		}
	}
	
	@Override
	public void draw(ModelBatch batch, Environment environment) {
		this.draw(batch, environment, false);
	}	
	
	/**
	 * @param batch
	 * @param environment
	 * @param drawOffset true, to draw the waves with a predefined offset
	 */
	public void draw(ModelBatch batch, Environment environment, boolean drawOffset) {
		super.draw(batch, environment);
		
		final float offsetY = drawOffset ? -5 : 0;
//		final float offsetY = drawOffset ? 5 : 10;
		batch.end();

		sr.begin();
		if (GameManager.DEBUG_VIEW) {
			sr.set(ShapeType.Line);
		} else {
			sr.set(ShapeType.Filled);
		}

		sr.setColor(ambientColorContainer.getColor());
		if (drawOffset)
			sr.setColor(ambientColorContainer.getColor().cpy().mul(0.9f));
		
		sr.setProjectionMatrix(getStage().getCamera().combined);
//
		
		float performerY = getGameScreen().performer.getY();
		int counter = 0;
		long startTime = System.currentTimeMillis();
		float firstX = MathUtils.ceil(terrainSegmentList.first().x);
		float lastX = terrainSegmentList.last().x;
		polygonPoints.clear();
		for (float x = firstX; x<lastX-DRAW_STEPS ; x+=DRAW_STEPS)
		{
			float toX = x-DRAW_STEPS;
//			float toY = terrainSegmentList.heightAt(toX);

//			System.out.println("campos: " + getStage().getCamera().position);
			// culling based on X value. Y value is just the current Y of the performer
			// don't cull if performer is dropping
			if (getGameScreen().performer.state != PlayerState.DROPPED && !getGameScreen().performer.state.isCrashed()) // TODO this check is easier, move up ??
				if ( !getStage().getCamera().frustum.pointInFrustum(x-DRAW_STEPS*2f, performerY, 0) 
						&& !getStage().getCamera().frustum.pointInFrustum(x+DRAW_STEPS*2f, performerY, 0))
				{
						continue;
				}
			
			float y = terrainSegmentList.heightAt(x);
			polygonPoints.add(x);
			polygonPoints.add(y+offsetY);
			
//			float[] fa = {x,y, toX,toY, toX,y-500f, x, y-500f};
//			sr.polygon(fa);
			counter ++;
		}
		if (!polygonPoints.isEmpty())
		{
			// convert the collected surface points to a float array and find the lowest point
			float[] fa = new float[polygonPoints.size()];
			float minY = Float.MAX_VALUE;
			int i = 0;
			for (Float f : polygonPoints) {
			    final float v = (f != null ? f : Float.NaN); // Or whatever default you want.
			    fa[i] = v;
			    if ((i & 1) == 1 && v < minY) // odd index = y
			        minY = v;
			    i++;
			}

			if (GameManager.DEBUG_VIEW) {
			    // debug: just outline the surface (shape type is Line here)
			    for (int k = 0; k + 3 < fa.length; k += 2)
			        sr.line(fa[k], fa[k + 1], fa[k + 2], fa[k + 3]);
			} else {
			    // vertical gradient: bright lit crest at the surface, darker/cooler snow with depth
			    // (replaces the old single flat-colour polygon - the biggest "flat look" fix)
			    final Color base = ambientColorContainer.getColor();
			    final float a = base.a;
			    final Color top = base.cpy().lerp(Color.WHITE, drawOffset ? 0.06f : 0.14f);
			    top.a = a;
			    final Color deep = base.cpy().mul(drawOffset ? 0.62f : 0.70f);
			    deep.b = Math.min(1f, deep.b * 1.12f); // slight cool/blue tint in the depth
			    deep.a = a;

			    final float band = 7f;              // meters of visible gradient under the surface
			    final float bottomY = minY - 500f;  // far below the screen (as before)
			    sr.filledTerrain(fa, fa.length, band, bottomY, top, deep);

			    // rim-light: a bright lit snow edge along the very top of the surface, so the crest
			    // pops and the slope reads as lit snow even in low (dusk/night) light
			    final Color rim = base.cpy().lerp(Color.WHITE, drawOffset ? 0.20f : 0.42f);
			    rim.a = a;
			    final float rimT = 0.10f; // thickness of the lit edge (meters)
			    for (int k = 0; k + 3 < fa.length; k += 2) {
			        final float rx1 = fa[k],     ry1 = fa[k + 1];
			        final float rx2 = fa[k + 2], ry2 = fa[k + 3];
			        sr.triangle(rx1, ry1, rx2, ry2, rx2, ry2 - rimT, rim, rim, top);
			        sr.triangle(rx1, ry1, rx2, ry2 - rimT, rx1, ry1 - rimT, rim, top, top);
			    }
			}
		}

		// carve groove + sparkle on top of the snow (main layer only, not the dimmed back offset)
		if (!drawOffset && !GameManager.DEBUG_VIEW) {
			drawCarveTrail();
			// sparkle is a decorative/animated extra: off on low quality or when reduce-motion is on
			if (Settings.particlesEnabled() && !Settings.isReduceMotion())
				drawSparkle();
		}

		long endTime = System.currentTimeMillis()+1;
		long drawTime = endTime-startTime;
//		System.out.println(String.format("%f PPS. Drawn %d in %d ms", (float)counter/(float)drawTime, counter, drawTime));
//
		sr.end();

		batch.begin(getStage().getCamera());

		if (Gdx.input.isKeyJustPressed(Keys.T))
		{
			terrainSegmentList.addAll(new Downer());
		}
	}
	
	/**
	 * Draws the carve groove the board presses into the snow, trailing behind the performer.
	 * Uses a full-alpha colour that lerps from the snow colour (old/far tail = invisible) towards
	 * a darker, cooler groove colour (near the player), so it does not depend on the GL blend state.
	 */
	private void drawCarveTrail() {
		if (carvePts.size < 4)
			return;
		final float newestX = carvePts.get(carvePts.size - 2);
		final Color snow = ambientColorContainer.getColor();
		final Color groove = snow.cpy().mul(0.55f);
		groove.b = Math.min(1f, groove.b * 1.2f); // cool/blue tint in the pressed snow
		final float t = TRAIL_THICK;
		for (int i = 0; i + 3 < carvePts.size; i += 2) {
			final float x1 = carvePts.get(i),     y1 = carvePts.get(i + 1);
			final float x2 = carvePts.get(i + 2), y2 = carvePts.get(i + 3);
			float kN = MathUtils.clamp(1f - (newestX - x2) / TRAIL_MAX_LEN, 0f, 1f) * 0.8f;
			float kF = MathUtils.clamp(1f - (newestX - x1) / TRAIL_MAX_LEN, 0f, 1f) * 0.8f;
			final Color near = snow.cpy().lerp(groove, kN); near.a = snow.a;
			final Color far  = snow.cpy().lerp(groove, kF); far.a  = snow.a;
			// a shaded groove, with a thin bright edge on top where the carved snow catches the light
			final Color edgeN = snow.cpy().lerp(Color.WHITE, 0.35f * kN / 0.8f); edgeN.a = snow.a;
			final Color edgeF = snow.cpy().lerp(Color.WHITE, 0.35f * kF / 0.8f); edgeF.a = snow.a;
			final float e = t * 0.28f; // bright lip height
			sr.triangle(x1, y1, x2, y2, x2, y2 - e, edgeF, edgeN, near);
			sr.triangle(x1, y1, x2, y2 - e, x1, y1 - e, edgeF, near, far);
			sr.triangle(x1, y1 - e, x2, y2 - e, x2, y2 - t, far, near, near);
			sr.triangle(x1, y1 - e, x2, y2 - t, x1, y1 - t, far, near, far);
		}
	}

	/**
	 * Draws small twinkling glints on the snow surface across the visible range (sun sparkle).
	 * Each spot twinkles via a position-seeded sine so the pattern is stable but lively. Full-alpha
	 * (lerps snow->white), dim or off at night, so it needs no special blend state.
	 */
	private void drawSparkle() {
		final Color snow = ambientColorContainer.getColor();
		final float lum = (snow.r + snow.g + snow.b) / 3f;
		if (lum < 0.20f)
			return; // too dark (night) to sparkle
		final Color bright = new Color(1f, 1f, 1f, snow.a);
		final float camX = getStage().getCamera().position.x;
		float startX = camX - 55f;
		float endX = camX + 55f;
		final float first = terrainSegmentList.first().x + 1f;
		final float last = terrainSegmentList.last().x - 1f;
		startX = Math.max(startX, first);
		endX = Math.min(endX, last);
		for (float x = MathUtils.floor(startX / SPARKLE_STEP) * SPARKLE_STEP; x < endX; x += SPARKLE_STEP) {
			float phase = x * 12.9898f;
			phase = (phase - MathUtils.floor(phase)) * MathUtils.PI2 * 10f; // pseudo-random phase from position
			final float tw = MathUtils.sin(sparkleTime * SPARKLE_SPEED + phase);
			if (tw <= 0.60f)
				continue; // only brief bright flashes
			final float k = (tw - 0.60f) / 0.40f; // 0..1 flash intensity
			final float y = getHeightAt(x);
			final Color col = snow.cpy().lerp(bright, k * lum); col.a = snow.a;
			final float hs = SPARKLE_SIZE * (0.6f + 0.4f * k);
			// a little diamond glint
			sr.triangle(x - hs, y, x, y + hs, x + hs, y, col, col, col);
			sr.triangle(x - hs, y, x + hs, y, x, y - hs, col, col, col);
		}
	}

	public boolean hasGroundAt(final float x)
	{
		return terrainSegmentList.hasGroundAt(x);
	}

	public float getHeightAt(final float x)
	{
		return terrainSegmentList.heightAt(x);
	}
	
	/**
	 * for performance reasons this one returns the angle at the x of the last call of getHeightAt(x)
	 */
	public float getAngleAtX(final float x) {
		tmpVector.set(x, getHeightAt(x));
		tmpVector.sub(x+0.1f, getHeightAt(x+0.1f));
		float angle = tmpVector.scl(-1f).angle();
//		angle = MathUtils.clamp(angle, -85f, 85f);
//		System.out.println(angle);
		return angle;
	}
	
	@Override
	public void moveBy(float x, float y) {
		super.moveBy(x, y);
		sr.translate(x, y, 0);

	}

	@Override
	public void dispose() {
		Disposables.gracefullyDisposeOf(sr);
	}

	/**
	 * Remove passed terrain segments and add new terrain in front of the player.
	 * @param x The current position of the performer
	 */
	private void updateTerrainSegments(float x) {
		// don't cull if performer is dropping
		if (getGameScreen().performer.state == PlayerState.DROPPED || getGameScreen().performer.state.isCrashed())
			return;
		
		final float currentMin = terrainSegmentList.first().x;
		final float currentMax = terrainSegmentList.last().x;
		
		if (currentMin+PASSED_TERRAIN < x)
		{
			// old terrain can be removed
			terrainSegmentList.removeFirst();
		}
		if (currentMax-FUTURE_TERRAIN < x)
		{
			// new terrain must be added
//			terrainSegmentList.addAll(new Downer());
			getGameManager().tm.createNewSection();
//			terrainSegmentList.addAll(getGameManager().tm.getLastSection());
//			terrainSegmentList.addAllNoOffset(getGameManager().tm.getLastSection());
			
		}
		
	}
	
//	@Override
//		public boolean remove() {
//			throw new RuntimeException("ERROR: don't remove the wave drawer!");
//		}
	
	/**
	 * Returns the size of the terrain-segment-list - ONLY for debugging purposes (to show in debug window label).
	 */
	public int getTSLSize() {
		return terrainSegmentList.size();
	}

	@Override
	public void onAmbientColorChangeTriggered(Color target, float seconds) {
//		addAction(Actions.color(ambientColorContainer.getColor(), seconds));	
		ambientColorContainer.addAction(MoreActions.noAlphaColor(target, seconds));
	}

	@Override
	public void onPositionChange(float newX, float newY) {
		updateTerrainSegments(newX);
	}

	@Override
	public void onNewSectionCreated(Section s) {
		terrainSegmentList.addAllNoOffset(getGameManager().tm.getLastSection());
	}

	@Override
	public void onSpeedChanged(float newSpeed, float percentage) {
		// nothing !!
	}
}