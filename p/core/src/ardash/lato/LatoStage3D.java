package ardash.lato;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import com.badlogic.gdx.graphics.g3d.utils.ShaderProvider;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.BodyDef.BodyType;
import com.badlogic.gdx.physics.box2d.Box2DDebugRenderer;
import com.badlogic.gdx.physics.box2d.Fixture;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.PerformanceCounter;
import com.badlogic.gdx.utils.Pools;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.github.czyzby.kiwi.util.gdx.asset.Disposables;

import ardash.gdx.scenes.scene3d.Actor3D;
import ardash.gdx.scenes.scene3d.Stage3D;
import ardash.lato.actors.WaveDrawer;
import ardash.lato.actors3.TerrainItem;
import ardash.lato.terrain.Section;
import ardash.lato.terrain.TerrainSeg;
import ardash.lato.terrain.TerrainSeg.TSType;
import ardash.lato.terrain.TerrainManager.TerrainListener;

public class LatoStage3D extends Stage3D implements TerrainListener {

	private static int sc = 0;
    protected PerformanceCounter pcact = Actor3D.getGameManager().performanceCounters.add("s3d act "+sc);
    protected PerformanceCounter pcdra = Actor3D.getGameManager().performanceCounters.add("s3d dra "+sc++);
    public World world = null;
    Box2DDebugRenderer worldRenderer;
	private double worldAccumulator = 0;
	public static final float DRAW_STEPS=WaveDrawer.DRAW_STEPS;

	/**
	 * how far the pieces of ground stretch below the terrain surface
	 */
	private static final float GROUND_DEPTH = 50f;


	public LatoStage3D(Viewport v) {
		super(v);
	}

	public LatoStage3D(Viewport v, ShaderProvider shaderProvider) {
		super(v, shaderProvider);
	}

	@Override
	public void onNewSectionCreated(Section s) {
		List<TerrainItem> items = s.getSurroundingItems();
		
		// add the new actors (itmes surrounding the terrain)
		for (TerrainItem a : items) {
			addActor(a);
		}
		
		// and remove the old stuff (use same offset as in wavedrawer)
		float border = getRoot().getGameManager().getGameScreen().performer.getX()-WaveDrawer.PASSED_TERRAIN;
		List<TerrainItem> canBeDeleted = new LinkedList<TerrainItem>();
		for (Actor3D a : getRoot().getChildren()) {
			if (a instanceof TerrainItem) {
				if (a.getX()<border)
					canBeDeleted.add((TerrainItem)a);
			}
		}
		
		for (TerrainItem a : canBeDeleted) {
			a.remove();
			Pools.free(a);
		}

		// add new parts to the physical world
		addGroundToWorld(s, border);
	}

	/**
	 * Splits the new section into small pieces of solid ground and adds them to the physical world.
	 * The terrain surface is sampled every {@link #DRAW_STEPS} meters and each pair of neighbouring
	 * sample points becomes one static body (a quad stretching {@link #GROUND_DEPTH} meters below the surface),
	 * so the performer can ride on it.
	 * Abyss segments (the bottom of a canyon) are skipped, so the performer can fall into a canyon.
	 */
	private void addGroundToWorld(Section s, float border) {
		if (world == null)
			return;
		
		// collect the x-ranges of the abyss gaps, so that no ground body can span over one (see below)
		final List<float[]> abyssRanges = new ArrayList<float[]>();
		for (TerrainSeg seg : s) {
			if (seg.type == TSType.ABYSS)
				abyssRanges.add(new float[]{seg.fromPoint.x, seg.toPoint.x});
		}
		
		// collect the surface points of all ground segments
		List<Float> pp = new ArrayList<Float>(100);
		for (TerrainSeg seg : s) {
			if (seg.type == TSType.ABYSS)
				continue;
			
			final float fromX = seg.fromPoint.x;
			final float toX = seg.toPoint.x;
			final float fromY = seg.fromPoint.y;
			final float toY = seg.toPoint.y;
			final float range = toX - fromX;
			
			// vertical segment (defensive, terrain always goes from left to right): only the end point matters
			if (range == 0f) {
				addPoint(pp, toX, toY);
				continue;
			}
			
			for (float x = fromX; x <= toX; x += DRAW_STEPS) {
				final float xx = Math.min(x, toX);
				addPoint(pp, xx, seg.transistion.apply(fromY, toY, (xx - fromX) / range));
			}
		}
		
		// one static body (quad) per pair of neighbouring points
		for (int i=0 ; i<pp.size()-2 ; i+=2)
		{
			float x1 = pp.get(i+0);
			float y1 = pp.get(i+1);
			float x2 = pp.get(i+2);
			float y2 = pp.get(i+3);
			if (x2 <= x1)
				continue; // no area, e.g. where a cliff ends and the abyss begins
			if (spansAbyssGap(x1, x2, abyssRanges))
				continue; // the gap must stay open, so the performer can fall into it
			
			// Create our body definition
			BodyDef groundBodyDef = new BodyDef();  
			groundBodyDef.type = BodyType.StaticBody;
			// Set its world position
			groundBodyDef.position.set(0f, 0f);
			
			// Create a body from the definition and add it to the world
			Body groundBody = world.createBody(groundBodyDef);  
			
			// Create a polygon shape
			PolygonShape groundBox = new PolygonShape();
			float x3 = x2;
			float y3 = y2-GROUND_DEPTH;
			float x4 = x1;
			float y4 = y3;
			// build poly counter clockwise for box2d
			float[] verts = {x1,y1,x4,y4,x3,y3,x2,y2};
			groundBox.set(verts );
			// Create a fixture from our polygon shape and add it to our ground body  
			final Fixture fixture = groundBody.createFixture(groundBox, 0.0f); 
			fixture.setRestitution(0f);
			fixture.setFriction(0.0099f);
			// Clean up after ourselves
			groundBox.dispose();
			// remember the left x of the piece, so we can delete it again later
			groundBody.setUserData(x1);
		}
		
		// delete old world-ground
		Array<Body> bodies = new Array<Body>(world.getBodyCount());
		world.getBodies(bodies);
		for (Body a : bodies) {
			if (a.getUserData() instanceof Float) {
				Float xx = (Float)a.getUserData();
				if (xx <border)
					world.destroyBody(a);
			}
		}
	}

	/**
	 * True when the interval [x1,x2] crosses into an abyss gap. Without this check the last
	 * ground sample before a gap and the first one after it would be joined into one body
	 * bridging the whole canyon, and the performer would ride straight over the gap
	 * instead of falling into it.
	 */
	private static boolean spansAbyssGap(float x1, float x2, List<float[]> abyssRanges) {
		for (float[] range : abyssRanges) {
			if (x1 < range[1] && x2 > range[0])
				return true;
		}
		return false;
	}

	/** adds a point to the list, unless it is identical to the point that is already there (neighbouring segments share their border point) */
	private void addPoint(List<Float> pp, float x, float y) {
		if (!pp.isEmpty() && pp.get(pp.size()-2) == x)
			return;
		pp.add(x);
		pp.add(y);
	}

	private void addActor(TerrainItem a) {
		if (a.getTag() == null)
			throw new RuntimeException("surrounding item must have a tag");
		this.addActor((Actor3D)a);		
	}

	@Override
	public void draw() {
    	pcdra.start();
		super.draw();
        pcdra.stop();
	}
	
	@Override
	public void draw(boolean in3grounds) {
    	pcdra.start();
		super.draw(in3grounds);
        pcdra.stop();
        if (GameManager.DEBUG_VIEW)
        {
            if (worldRenderer != null)
            	worldRenderer.render(world, getCamera().combined);
        }
	}
	
	@Override
	public void act(float delta) {
    	pcact.start();
    	// step the physics world before the actors act, so the actors can react to the new body positions
    	if (world != null)
    		doPhysicsStep(delta);
		super.act(delta);
		pcact.stop();
	}
	
	public void enablePhysics() {
		world = new World(new Vector2(0f, -9.80665f), true);
		if (GameManager.DEBUG_VIEW)
			worldRenderer = new Box2DDebugRenderer(true, true, false, true, true, true);
		world.setContactListener(new ContactListener());
	}

	/**
	 * The dynamic body that should be rendered with interpolation (the performer).
	 * Set by {@code Performer.enablePhysics()}.
	 */
	public Body renderBody = null;
	private final Vector2 renderPrevPos = new Vector2();
	private boolean renderPrevValid = false;
	/** how far we are into the next physics step (0..1) - the interpolation factor */
	public float renderAlpha = 0f;

	private void doPhysicsStep(float deltaTime) {
	    // fixed time step
	    // max frame time to avoid spiral of death (on slow devices)
	    float frameTime = Math.min(deltaTime, 0.25f);
	    worldAccumulator += frameTime;
	    float TIME_STEP = 1f/60f;
		while (worldAccumulator >= TIME_STEP ) {
	        // remember the state before this step, so we can interpolate the rendered
	        // position between the last two physics states (smooths out frames that do
	        // 0 or 2 physics steps because the render rate is not exactly 60 Hz)
	        if (renderBody != null) {
	            renderPrevPos.set(renderBody.getPosition());
	            renderPrevValid = true;
	        }
	        world.step(TIME_STEP, 60, 20);
	        worldAccumulator -= TIME_STEP;
	    }
	    renderAlpha = (float)(worldAccumulator / TIME_STEP);
	}

	/**
	 * The position to render for the interpolated body: between the last two physics states,
	 * weighted by {@link #renderAlpha}. Physics keeps using the actual
	 * {@code Body.getPosition()}; only the rendered sprite uses this.
	 */
	public Vector2 getRenderPosition(Body body, Vector2 out) {
	    if (renderPrevValid && body == renderBody) {
	        out.set(renderPrevPos).lerp(body.getPosition(), renderAlpha);
	    } else {
	        out.set(body.getPosition());
	    }
	    return out;
	}
	
	@Override
	public void dispose() {
		super.dispose();
		Disposables.gracefullyDisposeOf(world, worldRenderer);
	}
}
