/*******************************************************************************
 * Copyright (C) 2020-2023 Andreas Redmer <ar-lato@abga.be>
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/
package ardash.lato.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ShaderProvider;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import com.badlogic.gdx.math.FloatCounter;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import ardash.gdx.scenes.scene2d.ui.ShadowLabel;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.PerformanceCounter;
import com.badlogic.gdx.utils.StringBuilder;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.bitfire.postprocessing.PostProcessor;
import com.bitfire.postprocessing.effects.Bloom;
import com.bitfire.postprocessing.effects.Fxaa;
import com.bitfire.postprocessing.effects.Vignette;
import com.bitfire.utils.ShaderLoader;
import com.github.czyzby.kiwi.util.gdx.asset.Disposables;

import ardash.gdx.scenes.scene3d.Actor3D.Tag;
import ardash.gdx.scenes.scene3d.Camera3D;
import ardash.gdx.scenes.scene3d.Group3D;
import ardash.gdx.scenes.scene3d.pooling.PoolsManager;
import ardash.gdx.scenes.scene3d.actions.Actions3D;
import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.A;
import ardash.lato.Settings;
import ardash.lato.A.ARAsset;
import ardash.lato.A.MusicAsset;
import ardash.lato.GameManager;
import ardash.lato.LatoShaderProvider;
import ardash.lato.LatoStage;
import ardash.lato.LatoStage3D;
import ardash.lato.actors.FlarePlane;
import ardash.lato.actors.MusicProvider;
import ardash.lato.actors.ParticlePlane;
import ardash.lato.actors.Performer;
import ardash.lato.actors.Performer.PerformerListener;
import ardash.lato.actors.Scarf;
import ardash.lato.actors.SkyPlane;
import ardash.lato.actors.SkyPlane.SkyPlaneListener;
import ardash.lato.actors.WaveDrawer;
import ardash.lato.actors3.MountainRange3;
import ardash.lato.utils.Achievements;
import ardash.lato.utils.SoundPlayer;
import ardash.lato.weather.EnvColors;
import ardash.lato.weather.WeatherProvider;

public class GameScreen implements Screen {
	
//	The world adjusted to MDPI/10 , the smallest expectable device.
	public static float WORLD_WIDTH=35.59f; // visible meters from left to right, with default zoom on smallest display
	public static float WORLD_HEIGHT=26.76f;
	public static float SNOWBOARD_LENGTH=1.85f; // length of snowboard in meters 

	/**
	 * The actual world-width in the viewport can be taken from Stage.Viewport.WorldWidth
	 */
	public static final float MAX_WORLD_WIDTH=WORLD_HEIGHT*(19f/9f); // on 19/9 display , we don't need to draw farer than this
	public static float CURRENT_WORLD_WIDTH=MAX_WORLD_WIDTH;      // current on display , we don't need to draw farer than this

	public GameManager gm;
	public WeatherProvider weather;
	public LatoStage backStage;
	public LatoStage frontStage;
	public LatoStage guiStage;
	public LatoStage3D mountainStage3d;
	public LatoStage3D stage3d;
	public FlarePlane flarePlane;
	public Performer performer;
	public Image3D titleText;
	public Image fadeOverlay;            // full-screen transition fade (black)
	public Image flashOverlay;           // full-screen impact flash (white)
	private ardash.lato.ui.TrickBanner trickBanner, toast; // celebrations: tricks, and other news
	private Label lblCoins;              // the coin counter (fly-to-HUD target)
	private int activeCoinFlyers = 0;    // soft cap on concurrent fly-to-HUD coins (frenzy can pick up many fast)
	/** HUD elements that are placed by absolute pixel position; re-applied on every resize so the HUD stays correct at any resolution. */
	private interface HudLayout { void apply(int w, int h); }
	private final java.util.List<HudLayout> hudLayouts = new java.util.ArrayList<HudLayout>();
	private boolean transitioning = false;
	private boolean crashFlashed = false;
	private boolean pendingRestart = false; // set by the fade-out action; the screen swap happens at the top of render() (never mid-act)
	private float hitStop = 0f;          // seconds of world-freeze left after an impact (game-feel punch)
	// screen-shake: a decaying camera offset applied only around the draw and restored after,
	// so the follow logic (which translates relatively in Camera3D.update) is never corrupted.
	private float shakeTime = 0f, shakeDur = 0f, shakeMag = 0f;
	private boolean paused = false;      // world frozen by the pause button (gui/overlay still interactive)
	private boolean resuming = false;    // (U8) between the resume tap and the 3-2-1 reaching zero: world still frozen, pause UI hidden
	private ardash.lato.ui.CountIn countIn; // (U8) the 3-2-1 count-in shown while resuming a run
	private Image pauseOverlay;          // dim + "Paused" overlay, tap to resume
	// --- "living title" idle fade (Alto-style): after a few idle seconds on the title screen the menu,
	// logo and hint ease away to reveal the living world; any input brings them back. See updateTitleIdle(). ---
	private static final float TITLE_IDLE_LIMIT = 20f;   // seconds of no input before the UI fades to the zen world
	private static final float TITLE_FADE_TIME = 0.8f;  // fade out/in duration
	private float menuIdle = 0f;  // seconds since the last input while on the title screen
	private float menuFade = 1f;  // 1 = menu fully shown, 0 = hidden (pure living world)
	private float bootTime = 0f;  // seconds since the screen appeared (entrance animations own alpha first)
	private Image wakeCatcher;    // full-screen catcher: in zen, the first tap only wakes the UI (no run start / button)
	private final java.util.List<com.badlogic.gdx.scenes.scene2d.Actor> menuActors = new java.util.ArrayList<com.badlogic.gdx.scenes.scene2d.Actor>();
	private ardash.lato.ui.GaragePanel garagePanel;
	private ardash.lato.ui.MissionsPanel missionsPanel;
	private ardash.lato.ui.CollectionPanel collectionPanel;
	private ardash.lato.ui.MorePanel morePanel;
	private final java.util.List<ardash.lato.ui.Panel> panels = new java.util.ArrayList<ardash.lato.ui.Panel>();
	private boolean fromMore;
	private int postcardMetres;                    // a milestone postcard is due this frame
	private boolean captureCleanNextFrame = false; // capture a clean (no-HUD) screenshot this frame
	private boolean pendingShotToast = false;      // show the "saved" toast after the capture frame
	public Scarf scarf;
	public WaveDrawer waveDrawer;
	/** all mountain ranges, for the parallax speed update in render() */
	private final List<MountainRange3> mountainRanges = new ArrayList<>();
	PerformanceCounter perf ;
	float lastPerfOutput = 0;

	public enum LatoShaders {BACK, THREED}
	
	// Add this class member
    private GLProfiler profiler;
	private int CURRENT_SCREEN_WIDTH;
	private int CURRENT_SCREEN_SCREEN;
	
	// post processing:
	private static final boolean isDesktop = (Gdx.app.getType() == ApplicationType.Desktop);
	public PostProcessor postProcessor;

	// looping wind ambience bed (plays under the bg music during the run); started at the end of show(),
	// stopped in hide(). Volume is a subtle fraction of the music setting; ducked while the pause menu is up.
	private com.badlogic.gdx.audio.Music windMusic;
	private static final float WIND_VOL = 0.35f;   // ambience is a quiet bed, never competes with the track
	private static final float WIND_VOL_DUCKED = 0.12f;
	private void setWindVolume(float factor) {
		if (windMusic != null)
			windMusic.setVolume(factor * ardash.lato.Settings.getMusicVolume());
	}
	
	public GameScreen(GameManager gm) {
		this.gm = gm;
		gm.reset();
    	perf = gm.performanceCounters.add("gs");
    	
    	// create & enable the profiler
        profiler = new GLProfiler(Gdx.graphics);
        profiler.enable();
	}

	@Override
	/**
	 * layers:
	 * skyStage (skyPlane)
	 * stage3D (MountainRange3)
	 * frontStage (ParticlePlane, Flareplane)
	 */
	public void show() {
		final float lastKnownHourOfDay = gm.getLastHourOfDay();
		EnvColors lastKnownColorScheme = gm.getLastKnownColorScheme();
		weather = new WeatherProvider(lastKnownHourOfDay <= 0 ? 10.5f : lastKnownHourOfDay, lastKnownColorScheme );
		weather.addSODChangeListener(gm);
		backStage = new LatoStage(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT), "bs");
//		stage = new LatoStage(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT), "s");
		frontStage = new LatoStage(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT), "fs");
//		frontStage = new LatoStage(new ScreenViewport(), this);
		CURRENT_WORLD_WIDTH = backStage.getViewport().getWorldWidth();
//		guiStage = new LatoStage(Viewports.getDensityAwareViewport(), "gs");
		guiStage = new LatoStage(new ScreenViewport(), "gs");
		final Camera3D mainCam = new Camera3D(30, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		mountainStage3d = new LatoStage3D(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT, new Camera3D()), getShaderP(LatoShaders.BACK));
		stage3d = new LatoStage3D(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT, mainCam), getShaderP(LatoShaders.THREED));
		stage3d.enablePhysics(); // must be before the first terrain section is created (below)
		
//		backStage.setDebugAll(true);
//		stage.setDebugAll(true);
//		frontStage.setDebugAll(true);
//		backStage3d.setDebug(true, true);
//		Gdx.input.setInputProcessor(backStage);
		
		guiStage.addActor(weather); // weather can be on any stage
		guiStage.addActor(MusicProvider.getInstance()); // music can be on any stage

		// particle plane must be drawn under flare plane
		final ParticlePlane particlePlane = new ParticlePlane(MAX_WORLD_WIDTH*2f,WORLD_HEIGHT);
		frontStage.addActor(particlePlane);
		particlePlane.init();
		weather.addPrecipChangeListener(particlePlane);
		
		// additive flare plane (must be created first, so actors can spawn the flares)
		flarePlane = new FlarePlane(MAX_WORLD_WIDTH*2f,WORLD_HEIGHT);
		frontStage.addActor(flarePlane);
//		flarePlane.init();
		weather.addSunColourChangeListener(flarePlane);

		
		final SkyPlane skyPlane = new SkyPlane(MAX_WORLD_WIDTH,WORLD_HEIGHT);
		backStage.addActor(skyPlane);
		weather.addSkyColourChangeListener(skyPlane);
		weather.addFogColourChangeListener(skyPlane);
		weather.addSunColourChangeListener(skyPlane);
		weather.addSODChangeListener(skyPlane);
		weather.addSunColourChangeListener(stage3d);
//    	stage3d.setDirectionalLightColor(Color.YELLOW.cpy());
    	skyPlane.addListener(new SkyPlaneListener() {
			@Override
			public void onSunDirectionChanged(float newAngle) {
				Vector2 d = new Vector2().set(1,1).nor().setAngle(newAngle+90f);
				Vector3 d3 = new Vector3().set(d.x,d.y,-0.2f).nor();
				stage3d.setDirectionalLightDirection(d3.x, d3.y, d3.z);
//				System.out.println(d3);
			}
		});
		
		for (int i = 0; i<4 ; i++)
		{
			final int numMountains = 20;
			final MountainRange3 mr = new MountainRange3(numMountains, i*0.2f + 1.5f);
			mountainStage3d.addActor(mr);
			mr.setName("MountainRange"+i);
			
			// range offset
			mr.translate(-MountainRange3.MOUNT_SIZE*(i+1), -5f*i+2, 0+i*10);
			// the old constant speed becomes the maximum speed of this range (reached at Performer.MAX_SPEED);
			// the actual parallax speed is updated each frame in render()
			final float maxSpeed = (i*i+1)*0.2f+1.001f*i;
			mr.setMaxSpeed(maxSpeed);
			mr.setSpeed(0f); // stand still until the performer moves
			mountainRanges.add(mr);
			
			// move to center on 0,0
			mr.translate(numMountains/2 * -MountainRange3.MOUNT_SIZE,0,0);

		}
		
//		backStage.addActor(skyPlane);
//		skyPlane.init();
		
		performer = new Performer();
		
		waveDrawer = new WaveDrawer(EnvColors.DAY.ambient);
		performer.addListener(waveDrawer);
		stage3d.addActor(waveDrawer);
		weather.addAmbientColourChangeListener(waveDrawer);
        gm.tm.addListener(waveDrawer);

//		Spruce testTree = new Spruce();
//		testTree.translate(55, 0, 0);
//		backStage3d.addActor(testTree);
		
		stage3d.addActor(performer);
		stage3d.addActor(new ardash.lato.actors3.Racers(stage3d)); // the others out on the mountain
//		performer.init();
//		p.moveBy(4*1.8f, 10f);
		performer.moveBy(8*1.8f, 20f); // initial camera position
		performer.getCamSpot().set(performer.getX(), performer.getY());
//		performer.enablePhysics(); // called later, after the first terrain section exists (so the body can be placed on the ground)
		
		scarf = new Scarf();
		scarf.setTag(Tag.CENTER);
		// apply the player's selected (coin-unlocked) scarf cosmetic
		{
			final ardash.lato.utils.Cosmetics.Theme th = ardash.lato.utils.Cosmetics.selected(gm.getTotalCoins());
			scarf.applyTheme(th.color1, th.color2);
		}
		stage3d.addActor(scarf);
		applyGarage();
		

//		performer.enablePhysics();
//		stage.setPerformer(performer); // attach the camera to him
		weather.addAmbientColourChangeListener(performer);
		

		mountainStage3d.getCamera().update();
		stage3d.getCamera().update();
//		flareStage3d.getCamera().update();
		
//		stage3d.addActor(new CubeActor3D(1, 1, 1));
//		ModelBuilder mb = new ModelBuilder();
//		stage3d.addActor(new Actor3D(mb.createBox(1, 1, 1, new Material(), 1)));
		
//        ModelBuilder mb = new ModelBuilder();
//        Model model  = mb.createBox(1, 1, 1, new Material(), 1);
//        model = mb.createBox(5f, 5f, 5f, new Material(ColorAttribute.createDiffuse(Color.GREEN)), Usage.Position
//    			| Usage.Normal);
        
//        stage3d.addActor(new Actor3D(model));
        
//        Image3D i3d = new Image3D(40, 40, assets.getSTexture(SceneTexture.PERFORMER), new ModelBuilder(), 20);
//        Image3D i3d = new Image3D(40, 40, Color.WHITE, new ModelBuilder());
        
//        Triangle3D i3d = new Triangle3D(new Vector3(0, 0, 0), Color.WHITE,new Vector3(10, 0, 0), Color.BLUE,new Vector3(0, 10, 0), Color.BLACK, new ModelBuilder());
//        Circle3D i3d = new Circle3D(10, 20, new Vector3(), new ModelBuilder());
//        stage3d.addActor(i3d);
//        i3d.scale (1f, 0.5f, 0);
//        i3d.scale (40f, 40f, 0);
//        
//        skyStage3d.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
//        skyStage3d.getCamera().lookAt(0, 0, 0);
//        skyStage3d.getCamera().translate(0, 0, 30);
////		skyStage3d.getCamera().moveTo(0, 0, 30, 1f);
//		skyStage3d.getCamera().near = 0.1f;
//		skyStage3d.getCamera().far = 35f;
//		skyStage3d.getCamera().update();

//		stage3d.setPosition(1, 1);
//		stage3d.setScale(10);
//		stage3d.getRoot().setVisible(true);
        mountainStage3d.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		mountainStage3d.getCamera().lookAt(0, 0, 0);
//		stage3d.getCamera().moveTo(0, 0, 30, 1f);
		mountainStage3d.getCamera().translate(0, 0, 100);
		
        mountainStage3d.getCamera().near = 0.1f;
        mountainStage3d.getCamera().far = 110f; // TODO adjust fog intensity here
        mountainStage3d.getCamera().update();
        
        weather.addFogIntensityChangeListener(mountainStage3d);
        weather.addFogColourChangeListener(mountainStage3d);
        weather.addAmbientColourChangeListener(mountainStage3d);
        
        stage3d.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        stage3d.getCamera().lookAt(0, 0, 0);
        stage3d.getCamera().translate(0, 0, 30);
        stage3d.getCamera().near = 0.1f;
        stage3d.getCamera().far = 500f; // TODO adjust fog intensity here
        //((Camera3D)(backStage3d.getCamera())).fieldOfView =90f;
        stage3d.getCamera().update();
        gm.tm.addListener(stage3d);
        weather.addAmbientColourChangeListener(stage3d);
                
        Vector2 tts = new Vector2(13.5f,5.566f);
        titleText = new Image3D(tts.x, tts.y, A.getTextureRegion(ARAsset.TITLESCREEN), new ModelBuilder());
        titleText.setTag(Tag.CENTER);
        final float titleFinalY = 8f;
        titleText.setPosition(performer.getX()-tts.x/2f + 8f, titleFinalY + 7f); // start higher, drop in
        // give it a ColorAttribute so the fade works (texture-only Image3D has none)
        titleText.setColor(Color.WHITE.cpy());
        titleText.getColor().a = 0f;
        // drop-in + settle (bounce) entry
        titleText.addAction(Actions3D.sequence(
                Actions3D.parallel(
                        Actions3D.fadeIn(0.45f),
                        Actions3D.moveBy(0f, -7f, 0f, 0.65f, Interpolation.swingOut)),
                // gentle idle float loop while waiting for the first tap
                Actions3D.forever(Actions3D.sequence(
                        Actions3D.moveBy(0f, 0.35f, 0f, 1.3f, Interpolation.sine),
                        Actions3D.moveBy(0f, -0.35f, 0f, 1.3f, Interpolation.sine)))));
        stage3d.addActor(titleText);

//        Toonhouse ma = new Toonhouse();
//        ma.translate(0,0, -2);
//		ma.setTag(Tag.BACK);
//        stage3d.addActor(ma);
        stage3d.setAmbientLightColor(Color.WHITE.cpy());
		

		final Camera3D cam = (Camera3D)stage3d.getCamera();
    	// connect cameras to Performer
    	performer.addListener(new PerformerListener() {
    		private float lastx, lasty, lastz = 40;
			@Override
			public void onPositionChange(float newX, float newY) {
				lastx = newX;
				lasty =newY;
				if (GameManager.DEBUG_ZOOM_OUT_TO_MAX_SPEED) {
					if (initZ !=null)
					lastz = initZ+MAX_ZOOM;
				}
//				stage.getCamera().translate(-(stage.getCamera().position.x - performer.getCamSpot().x)
//						, -(stage.getCamera().position.y - performer.getCamSpot().y), 0);
//				stage.getCamera().update();

//				System.out.println("cam move: " + performer.getCamSpot().x +" "+ performer.getCamSpot().y +" "+ lastz);
				cam.moveTo(performer.getCamSpot().x, performer.getCamSpot().y, lastz, 0.3f);
//				cam.moveTo(performer.getX(), performer.getY(), lastz, 0.3f);
				cam.update();				
				
//				Vector2 v00 = new Vector2(0,0);
//				performer.getScarfAttachPoint().localToScreenCoordinates(v00);
				final Vector2 newScarfPosition = performer.getScarfAttachPointInStageCoords();
				// the knot sits at the neck, lower when the rider crouches
				final float neck = performer.getPose() == ardash.lato.actors.Performer.Pose.DUCK ? 0.44f : 0.64f;
				scarf.setPosition(performer.getX()+performer.getWidth()*0.52f, performer.getY()+performer.getHeight()*neck);
			}
			
			// the valid zoom interval for the camera to be used to interpolate zooming with current speed
			protected static final float MIN_ZOOM = 0f;
			protected static final float MAX_ZOOM = 40f;
			Float initZ = null;
			@Override
			public void onSpeedChanged(float newSpeed, float percentage) {
				// the smoothed speed percentage: the raw value sawtooths by several m/s on every
				// hill (brake on flats, accelerate on slopes); a zoom following it would make the
				// whole view pulse and the actor wobble back and forth on screen
				final float newZoom = MathUtils.lerp(MIN_ZOOM, MAX_ZOOM, performer.getCamSpeedPercentage());

				if (initZ == null)
					initZ = cam.getZ();

				final float newz = initZ+newZoom+Settings.cameraOffset();
				lastz = newz;
				// the camera will be moved by onPositionChange()
//				cam.moveTo(lastx, lasty, newz, 0.1f);
				
				if (performer.getState().isCrashed()) {
					scarf.hide();
				} else {
					scarf.setLength(percentage);
				}
			}

		});
    	
    	// add the first piece of terrain
    	gm.tm.createNewSection();
    	
    	// now that the first terrain exists, create the physics body of the performer on the ground
    	performer.enablePhysics();


		CURRENT_SCREEN_WIDTH = guiStage.getViewport().getScreenWidth(); // screenw :1680
		CURRENT_SCREEN_SCREEN = guiStage.getViewport().getScreenHeight(); // screenh :
		buildGui();
//		stage3d.act(); // act one time, to draw it correctly

		
		// must be at the end:
		// postprocessing setup
        ShaderLoader.BasePath = "shaders/";
        postProcessor = new PostProcessor( true, false, isDesktop );
        Bloom bloom = new Bloom( (int)(Gdx.graphics.getWidth() * 0.25f), (int)(Gdx.graphics.getHeight() * 0.25f) );
        postProcessor.addEffect( bloom );
        Fxaa fxaa = new Fxaa(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        postProcessor.addEffect( fxaa );
        // cinematic vignette — gently darkens the screen corners so the centre action reads first and the
        // scene feels filmic (Alto-style framing). One cheap shader pass (screenspace.vertex + vignetting.fragment,
        // both bundled); rides the existing post chain. controlSaturation=false → pure darkening, no colour grading.
        Vignette vignette = new Vignette( Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false );
        vignette.setIntensity( 0.45f ); // 0..1 — subtle but visible; tunable on device
        postProcessor.addEffect( vignette );
        
//        SoundPlayer.swapMusicTo(MusicAsset.BG);
        MusicProvider.getInstance().fadeToMusic(A.getMusic(MusicAsset.BG));

        // start the looping wind ambience bed under the music (guarded + music-setting-aware)
        try {
            windMusic = A.getMusic(MusicAsset.WIND); // getMusic() already sets looping(true)
            if (ardash.lato.Settings.isMusicOn()) {
                setWindVolume(WIND_VOL);
                windMusic.play();
            }
        } catch (Throwable t) {
            com.badlogic.gdx.Gdx.app.error("GameScreen", "wind ambience unavailable", t);
        }
	}

	private ShaderProvider getShaderP(LatoShaders type) {
		DefaultShader.Config config = new DefaultShader.Config();
		config.numDirectionalLights = 1;
		config.numPointLights = 0;
//		config.defaultCullFace = 0;
		config.numBones = 16;
		return new LatoShaderProvider(config, type);
	}

	private void buildGui() {
		Gdx.input.setInputProcessor(guiStage);
		guiStage.setDebugAll(GameManager.DEBUG_GUI);
		
		if (GameManager.DEBUG_GUI)
			addDebugInfoView();
		
		Table mainTable = new Table();
		mainTable.setTouchable(Touchable.enabled);
		mainTable.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				if (paused)
					return true; // swallow gameplay taps while paused (resume is via the overlay)
				final boolean wasInit = !performer.getState().isStarted();
				performer.userInput(true);
				System.out.println(performer.getState());
				System.out.println(performer.getTimeInState());
				// first tap starts the run — launch the title away with a quick pop + fade
				if (wasInit && performer.getState().isStarted() && titleText != null) {
					titleText.clearActions();
					titleText.addAction(Actions3D.parallel(
							Actions3D.scaleTo(1.12f, 1.12f, 1.12f, 0.30f, Interpolation.pow2Out),
							Actions3D.fadeOut(0.30f)));
				}
				// handle the final touch on the game over dialog — fade to black, then switch
				if (performer.getState().isCrashed() && performer.getTimeInState() >= 2f)
					restartRun(AFTER_TITLE);
				return true;
			}
			@Override
			public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
				performer.userInput(false);
				super.touchUp(event, x, y, pointer, button);
			}
		});
		guiStage.addActor(mainTable);

		// "Tap to start" pulsing hint — shown until the run begins, then fades out
		final Label tapHint = new ShadowLabel(ardash.lato.utils.Txt.get("tap.start", "Tap to start"), A.LabelStyleAsset.SMALL_TEXT.style) {
			private float t = 0f;
			public void act(float delta) {
				super.act(delta);
				setVisible(!paused && (performer.getState().isStarted() || logoClear()));
				if (performer.getState().isStarted()) {
					final float a = getColor().a - delta * 3f;
					getColor().a = Math.max(0f, a);
					if (a <= 0f) setVisible(false);
					return;
				}
				t += delta;
				getColor().a = (0.75f + MathUtils.sin(t * 3.2f) * 0.25f) * menuFade; // also fades with the living-title idle
			};
		};
		tapHint.setAlignment(Align.center);
		tapHint.setTouchable(Touchable.disabled); // a caption must never swallow the tap that starts the run
		layout(new HudLayout() {
			public void apply(int w, int h) { tapHint.setWidth(w); tapHint.setY(h * 0.175f); }
		});
		guiStage.addActor(tapHint);

		// first-run tutorial — a coach hint that teaches jump then spin, only for brand-new players.
		// Stage 1: after the run starts, "Hold to jump" until the player first leaves the ground.
		// Stage 2: once airborne, "Hold in the air to spin!" for a moment, then mark the tutorial seen.
		final boolean tutSeen = ardash.lato.utils.Tutorial.isSeen();
		final String hintJump = ardash.lato.utils.Txt.get("tutorial.jump", "Hold to jump");
		final String hintSpin = ardash.lato.utils.Txt.get("tutorial.spin", "Hold in the air to spin!");
		final String[] lessons = {
				ardash.lato.utils.Txt.get("tutorial.land", "Land along the slope for a perfect"),
				ardash.lato.utils.Txt.get("tutorial.jumpover", "Jump over rocks and canyons"),
				ardash.lato.utils.Txt.get("tutorial.orbs", "Ride into orbs, gems and keys") };
		final Label tutorial = new ShadowLabel(hintJump, A.LabelStyleAsset.SMALL_TEXT.style) {
			private boolean jumped = false;
			private float after = 0f;
			private boolean done = false;
			private float t = 0f;
			private final com.badlogic.gdx.graphics.Color pill = new com.badlogic.gdx.graphics.Color();
			// (U4) a soft dark capsule behind the coach hint, so it stays legible on bright snow
			@Override
			public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
				if (isVisible() && getText().length() > 0) {
					final float a = parentAlpha * getColor().a;
					final float tw = getPrefWidth(), th = getPrefHeight();
					final float cx = getX() + getWidth() * 0.5f, cy = getY() + getHeight() * 0.5f;
					final float h = th * 1.5f, w = tw + th * 1.8f;
					ardash.lato.ui.StrokePen.get().roundRect(batch, cx - w * 0.5f, cy - h * 0.5f, w, h, h * 0.5f,
							pill.set(0.04f, 0.07f, 0.15f, 0.40f * a));
				}
				super.draw(batch, parentAlpha);
			}
			public void act(float delta) {
				super.act(delta);
				if (done || tutSeen) { setVisible(false); return; }
				final ardash.lato.actors.PlayerState st = performer.getState();
				if (!st.isStarted() || paused) { setVisible(false); return; } // wait for the run, hide while paused
				if (st.isCrashed()) { done = true; setVisible(false); return; } // learn again next run (not marked seen)
				setVisible(true);
				if (!jumped) {
					if (st.isInAir()) { jumped = true; setText(hintSpin); } // they lifted off → teach spinning
					else setText(hintJump);
				} else {
					after += delta;
					final int step = (int) (after / 3f); // spin first, then one lesson every three seconds
					if (step > lessons.length) { done = true; ardash.lato.utils.Tutorial.markSeen(); }
					else if (step > 0) setText(lessons[step - 1]);
				}
				t += delta;
				getColor().a = 0.7f + 0.3f * MathUtils.sin(t * 3f); // gentle breathing to draw the eye
			}
		};
		tutorial.setAlignment(Align.center);
		layout(new HudLayout() {
			public void apply(int w, int h) { tutorial.setWidth(w); tutorial.setY(h * 0.32f); }
		});
		tutorial.setVisible(false);
		tutorial.setTouchable(Touchable.disabled); // never block gameplay taps
		guiStage.addActor(tutorial);

		
		// coin label — smooth count-up + punch-pop when a coin lands in the counter
		lblCoins = new ShadowLabel("Coins: 0", A.LabelStyleAsset.DISTANCE_LABEL.style) {
			@Override
			public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
				// drawn in the ride display's lettering instead of the label's font
				ardash.lato.ui.CoinCounter.draw(batch, getText(),
						Settings.isHudMirrored() ? getStage().getWidth() - getStage().getHeight() * 0.2f : getX(), getY() + getHeight(),
						getStage().getHeight(), getFontScaleX(), parentAlpha * getColor().a);
			}

			private float shown = 0f;   // smoothed displayed value
			private int lastTarget = 0; // last real coin count
			private float pop = 1f;     // font-scale punch (1 = rest)
			private int lastCoinMilestone = 0; // highest coin milestone celebrated this run
			public void act(float delta) {
				super.act(delta);
				final int target = gm.getCoinsPickedUpThisRound();
				if (target > lastTarget) {
					pop = 1.45f; // kick the pop on each pickup
					lastTarget = target;
					// coin-milestone fanfare: crossing 50/100/250/500/1000... coins in one run = popup + gold shower + chime
					final int cm = ardash.lato.meta.Rules.coinMilestone(target);
					if (cm > lastCoinMilestone) {
						lastCoinMilestone = cm;
						showTrickPopup(cm + " COINS!");
						coinShower();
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
		lblCoins.setAlignment(Align.topLeft);
		
		// trick score under the coin counter, with the time left to keep a combo alive
		final ardash.lato.ui.ScoreChip scoreChip = new ardash.lato.ui.ScoreChip() {
			private int lastMult = 1;
			public void act(float delta) {
				final int mult = gm.getComboMultiplier();
				// combo juice: chime when the multiplier climbs (louder on higher combos)
				if (mult > lastMult && mult > 1)
					ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.TRICK, Math.min(0.9f, 0.45f + 0.06f * mult));
				lastMult = mult;
				setVisible(performer.getState().isStarted() && !performer.getState().isCrashed());
				set(gm.getRunScore(), mult, gm.getComboTimeLeft());
				super.act(delta);
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { scoreChip.layout(Settings.isHudMirrored() ? w - h * 0.2f : 15f, h * 0.845f, h); }
		});
		guiStage.addActor(scoreChip);

		//add labels
		mainTable.setFillParent(true);
		mainTable.row().expandX().fillX().expand().fill();
		mainTable.add(lblCoins).left().pad(15f).padTop(Gdx.graphics.getHeight() * 0.051f); // level with the ride display
		mainTable.add().expandX().right();
		mainTable.row().expandY();

		// the sky banners: tricks high and large, other news smaller below them
		trickBanner = new ardash.lato.ui.TrickBanner(0.66f, Settings.isReduceMotion());
		toast = new ardash.lato.ui.TrickBanner(0.52f, Settings.isReduceMotion());
		layout(new HudLayout() {
			public void apply(int w, int h) {
				final float right = w - h * (Settings.isHudMirrored() ? 0.22f : 0.025f);
				trickBanner.layout(right, h * 0.795f, h);
				toast.layout(right, h * 0.685f, h);
			}
		});
		guiStage.addActor(trickBanner);
		guiStage.addActor(toast);
		// milestone: celebrated every 500 m
		guiStage.addActor(new com.badlogic.gdx.scenes.scene2d.Actor() {
			private int lastShown = 0;
			public void act(float delta) {
				if (!performer.getState().isStarted())
					return;
				final int ms = (performer.getTraveledDistanceMeters() / 500) * 500;
				if (ms >= 500 && ms > lastShown) {
					lastShown = ms;
					ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.MILESTONE); // sound hook
					toast.message(ms + " m!" + gm.awardMilestone(ms));
					if (gm.claimPostcard(ms))
						postcardMetres = ms; // photographed in render(), without the HUD
				}
			}
		});



		// gems, letters, keys and chests report at the bottom of the screen
		treasureStrip = new ardash.lato.ui.TreasureStrip();
		layout(new HudLayout() {
			public void apply(int w, int h) { treasureStrip.layout(w * 0.5f, h * 0.15f, h); }
		});
		guiStage.addActor(treasureStrip);

		// running power-ups: their effects around the rider, and a draining ring for each at the left
		riderAura = new ardash.lato.ui.RiderAura(gm.getPowers(), Settings.isReduceMotion());
		guiStage.addActor(riderAura);
		riderAura.setLoadout(gm.getGarage().trailInUse(), gm.getGarage().orbMagnetFactor());
		final ardash.lato.ui.PowerHud powerHud = new ardash.lato.ui.PowerHud(gm.getPowers());
		layout(new HudLayout() {
			public void apply(int w, int h) { powerHud.layout(Settings.isHudMirrored() ? w - h * 0.2f : 15f, h * 0.745f, h); }
		});
		guiStage.addActor(powerHud);

		// ride display (Master §5): live speed and distance at the top centre, fed with the ACTUAL game values
		// (never faked); the same speed samples give max/avg on the results screen.
		final int personalBest = gm.getBestDistance(); // best of earlier runs: the gold flag
		final ardash.lato.ui.WorldOverlay world = new ardash.lato.ui.WorldOverlay();
		guiStage.addActor(world);
		world.toBack(); // over the ride, under every display
		final int[] land = { ardash.lato.meta.World.PEAKS };
		final ardash.lato.ui.RideHud rideHud = new ardash.lato.ui.RideHud() {
			@Override
			public void act(float delta) {
				super.act(delta);
				final boolean live = performer != null && performer.getState().isStarted() && !performer.getState().isCrashed();
				setVisible(live && !gm.isZen());
				if (!live) {
					hide();
					world.shadow(0f, 0f, 0f, 0f);
					world.event(ardash.lato.meta.Events.NONE, 0f, 0f);
					ardash.lato.actors.MusicProvider.getInstance().setIntensity(1f);
					return;
				}
				gm.sampleSpeed(performer.getGroundSpeed(), delta);
				final Performer.Pose pose = performer.getPose();
				show(performer.getGroundSpeed(), performer.getSpeedPercentage(), performer.getTraveledDistanceMeters(), personalBest,
						performer.look(pose == Performer.Pose.DUCK ? ARAsset.P1_DUCK
								: pose == Performer.Pose.JUMP ? ARAsset.P1_JUMP : ARAsset.P1_RIDE),
						performer.getState().isInAir(), delta);
				feedScoutView(this);
				gm.tickGoal(delta, performer.getTraveledDistanceMeters());
				final int here = ardash.lato.meta.World.biomeAt(performer.getTraveledDistanceMeters());
				ardash.lato.utils.Ambience.tick(delta, here);
				final ardash.lato.meta.Events events = gm.getEvents();
				final int before = events.kind();
				final int ridden = events.update(delta, performer.getTraveledDistanceMeters(), MathUtils.random());
				if (before == ardash.lato.meta.Events.NONE && events.kind() != before) {
					showTrickPopup(ardash.lato.meta.Events.NAME[events.kind()] + "!");
					ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.MILESTONE);
				}
				if (ridden != ardash.lato.meta.Events.NONE)
					gm.addTrickScore(ardash.lato.meta.Events.REWARD[ridden], "RIDDEN OUT");
				if (events.kind() == ardash.lato.meta.Events.AVALANCHE)
					shake(0.07f * events.strength(), 0.1f);
				world.event(events.kind(), events.strength(), events.progress());
				final float excitement = events.kind() != ardash.lato.meta.Events.NONE || gm.getComboMultiplier() > 1 ? 1f
						: performer.getCamSpeedPercentage();
				ardash.lato.actors.MusicProvider.getInstance().setIntensity(excitement);
				setWindVolume(paused ? WIND_VOL_DUCKED : WIND_VOL * (0.6f + 0.9f * performer.getCamSpeedPercentage()));
				shadowUnderRider(world);
				if (here != land[0]) {
					land[0] = here;
					world.land(here);
					showTrickPopup(ardash.lato.meta.World.NAME[here]);
				}
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { rideHud.layout(w, h); }
		});
		guiStage.addActor(rideHud);
		final ardash.lato.ui.GoalHud goalHud = new ardash.lato.ui.GoalHud() {
			@Override
			public void act(float delta) {
				super.act(delta);
				final boolean live = performer != null && performer.getState().isStarted()
						&& !performer.getState().isCrashed();
				show(live ? gm.getGoal() : null);
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { goalHud.layout(w, h); }
		});
		guiStage.addActor(goalHud);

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
					if (performer == null
							|| ardash.lato.Settings.isReduceMotion()
							|| ardash.lato.Settings.getQuality() == ardash.lato.Settings.QUALITY_LOW) {
						setVisible(false);
						return;
					}
					// only kick in past ~55% speed, ramp to a gentle cap
					final float pct = performer.getCamSpeedPercentage();
					final float t = com.badlogic.gdx.math.MathUtils.clamp((pct - 0.55f) / 0.45f, 0f, 1f);
					setVisible(t > 0.01f);
					getColor().a = t * 0.16f;
				}
			};
			speedEdge.setColor(0f, 0f, 0f, 0f); // neutral dark edge, alpha driven in act()
			layout(new HudLayout() {
				public void apply(int w, int h) {
					edgeW[0] = w * 0.12f;
					speedEdge.setBounds(left ? 0f : w - edgeW[0], 0f, edgeW[0], h);
				}
			});
			speedEdge.setVisible(false);
			speedEdge.setTouchable(Touchable.disabled);
			guiStage.addActor(speedEdge);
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
					if (performer == null
							|| ardash.lato.Settings.getQuality() == ardash.lato.Settings.QUALITY_LOW
							|| !gm.isFrenzyActive()) {
						setVisible(false);
						return;
					}
					setVisible(true);
					gPulse[0] += delta;
					final float pulse = ardash.lato.Settings.isReduceMotion() ? 0.8f
							: (0.6f + 0.4f * (0.5f + 0.5f * com.badlogic.gdx.math.MathUtils.sin(gPulse[0] * 5f)));
					getColor().a = gm.getFrenzyFraction() * 0.22f * pulse; // fades as the frenzy runs out
				}
			};
			frenzyEdge.setColor(1f, 0.82f, 0.28f, 0f); // warm gold, alpha driven in act()
			layout(new HudLayout() {
				public void apply(int w, int h) {
					gEdgeW[0] = w * 0.14f;
					frenzyEdge.setBounds(left ? 0f : w - gEdgeW[0], 0f, gEdgeW[0], h);
				}
			});
			frenzyEdge.setVisible(false);
			frenzyEdge.setTouchable(Touchable.disabled);
			guiStage.addActor(frenzyEdge);
		}

		// ambient motes — a sparse layer of soft, slow-rising specks (snow-dust / pollen) drifting across the
		// whole screen, giving the air depth and life (Alto-style). Screen-space, allocation-free, ~20 cheap
		// GLOW quads. Pushed behind the HUD (toBack); OFF on LOW quality + reduce-motion; a touch brighter at night.
		if (!ardash.lato.Settings.isReduceMotion() && ardash.lato.Settings.getQuality() != ardash.lato.Settings.QUALITY_LOW) {
			final com.badlogic.gdx.graphics.g2d.TextureRegion moteTex = A.getTextureRegion(ARAsset.GLOW);
			final com.badlogic.gdx.scenes.scene2d.Actor motes = new com.badlogic.gdx.scenes.scene2d.Actor() {
				final int N = 20;
				final float[] mx = new float[N], my = new float[N], ms = new float[N], mvx = new float[N], mvy = new float[N], mph = new float[N];
				boolean seeded = false;
				float nightMix = 0f;
				void seed(float w, float h) {
					for (int i = 0; i < N; i++) {
						mx[i] = com.badlogic.gdx.math.MathUtils.random(0f, w);
						my[i] = com.badlogic.gdx.math.MathUtils.random(0f, h);
						ms[i] = h * com.badlogic.gdx.math.MathUtils.random(0.006f, 0.018f); // speck size
						mvx[i] = w * com.badlogic.gdx.math.MathUtils.random(-0.01f, 0.01f); // gentle sideways drift
						mvy[i] = h * com.badlogic.gdx.math.MathUtils.random(0.006f, 0.02f); // slowly rise
						mph[i] = com.badlogic.gdx.math.MathUtils.random(0f, 6.2831855f);     // twinkle phase
					}
					seeded = true;
				}
				@Override public void act(float delta) {
					super.act(delta);
					if (getStage() == null) return;
					final float w = getStage().getWidth(), h = getStage().getHeight();
					if (!seeded) { if (w > 0) seed(w, h); return; }
					final float nt = (weather != null && weather.getCurrentColorSchema().equals(ardash.lato.weather.EnvColors.NIGHT)) ? 1f : 0f;
					nightMix += (nt - nightMix) * Math.min(1f, delta / 2.5f); // ease toward day/night
					for (int i = 0; i < N; i++) {
						mx[i] += mvx[i] * delta;
						my[i] += mvy[i] * delta;
						mph[i] += delta;
						if (my[i] > h + ms[i]) { my[i] = -ms[i]; mx[i] = com.badlogic.gdx.math.MathUtils.random(0f, w); }
						if (mx[i] < -ms[i]) mx[i] = w + ms[i]; else if (mx[i] > w + ms[i]) mx[i] = -ms[i];
					}
				}
				@Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
					if (!seeded) return;
					final float base = (0.10f + 0.07f * nightMix) * parentAlpha * getColor().a;
					for (int i = 0; i < N; i++) {
						final float tw = 0.6f + 0.4f * (0.5f + 0.5f * com.badlogic.gdx.math.MathUtils.sin(mph[i] * 1.5f));
						batch.setColor(1f, 1f, 1f, base * tw);
						batch.draw(moteTex, mx[i] - ms[i] * 0.5f, my[i] - ms[i] * 0.5f, ms[i], ms[i]);
					}
					batch.setColor(1f, 1f, 1f, 1f); // restore for later HUD actors
				}
			};
			motes.setTouchable(Touchable.disabled);
			guiStage.addActor(motes);
			motes.toBack(); // behind all HUD text/overlays
		}

		// impact flash — a quick white punch on crash (added before the transition fade so fade stays on top)
		flashOverlay = new Image(A.getTextureRegion(ARAsset.FOG_PIX));
		flashOverlay.setColor(1f, 1f, 1f, 0f);
		flashOverlay.setFillParent(true);
		flashOverlay.setTouchable(Touchable.disabled);
		guiStage.addActor(flashOverlay);

		// pause overlay — a dim screen with a label; shown while paused, tap anywhere to resume
		pauseOverlay = new Image(A.getTextureRegion(ARAsset.FOG_PIX));
		pauseOverlay.setColor(0.03f, 0.06f, 0.14f, 0.78f);
		pauseOverlay.setFillParent(true);
		pauseOverlay.setVisible(false);
		pauseOverlay.setTouchable(Touchable.disabled);
		pauseOverlay.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON); // click feedback on resume tap
					resumeFromPause(); // tap the overlay to resume (gentle fade-back)
				return true;
			}
		});
		guiStage.addActor(pauseOverlay);
		// (U8) the 3-2-1 count-in, drawn above the dim overlay while a run resumes from pause
		countIn = new ardash.lato.ui.CountIn();
		countIn.setTouchable(Touchable.disabled);
		guiStage.addActor(countIn);

		final ardash.lato.ui.SettingGroups groups = new ardash.lato.ui.SettingGroups() {
			public void act(float delta) {
				super.act(delta);
				setVisible(paused && !resuming);
			}
		};
		groups.setVisible(false);
		groups.setTouchable(Touchable.disabled);
		guiStage.addActor(groups);

		// panel heading and the hint under the panel (the panel is also the title screen's Settings)
		final Label pausedLabel = new ShadowLabel("", A.LabelStyleAsset.DISTANCE_LABEL.style) {
			public void act(float delta) {
				super.act(delta);
				setVisible(paused && !resuming);
				setText(performer.getState().isStarted() ? ardash.lato.utils.Txt.get("paused.title", "Paused").toUpperCase()
						: ardash.lato.utils.Txt.get("settings.title", "Settings").toUpperCase());
			}
		};
		pausedLabel.setAlignment(Align.center);
		layout(new HudLayout() {
			public void apply(int w, int h) { pausedLabel.setWidth(w); pausedLabel.setY(h * 0.80f); }
		});
		pausedLabel.setVisible(false);
		pausedLabel.setTouchable(Touchable.disabled);
		guiStage.addActor(pausedLabel);
		final Label resumeHint = new ShadowLabel("", A.LabelStyleAsset.SMALL_TEXT.style) {
			public void act(float delta) {
				super.act(delta);
				setVisible(paused && !resuming);
				setText(performer.getState().isStarted() ? ardash.lato.utils.Txt.get("paused.resume", "Tap to resume")
						: ardash.lato.utils.Txt.get("menu.settings.close", "Tap to close"));
			}
		};
		resumeHint.setAlignment(Align.center);
		layout(new HudLayout() {
			public void apply(int w, int h) { resumeHint.setWidth(w); resumeHint.setY(h * 0.11f); }
		});
		resumeHint.setVisible(false);
		resumeHint.setTouchable(Touchable.disabled);
		guiStage.addActor(resumeHint);

		// "Save screenshot" button on the pause screen — the touch way to grab a clean shot (works on Android)
		final ardash.lato.ui.SettingRow shotBtn = new ardash.lato.ui.SettingRow("", "-") {
			public void act(float delta) { super.act(delta); setVisible(paused && !resuming); }
		};
		shotBtn.setText(ardash.lato.utils.Txt.get("pause.save", "Save screenshot").replace("[ ", "").replace(" ]", ""));
		layout(new HudLayout() {
			public void apply(int w, int h) { shotBtn.setBounds(w * 0.5f - h * 0.22f, h * 0.205f, h * 0.44f, h * 0.075f); }
		});
		shotBtn.setVisible(false);
		shotBtn.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON); // click feedback on the screenshot tap
				captureCleanNextFrame = true; // captured in render() with the HUD/overlay hidden
				return true; // consume so the overlay underneath doesn't resume
			}
		});
		guiStage.addActor(shotBtn);

		// --- pause-screen settings panel (tap a row to change; applies immediately, persists via Settings) ---
		final String ON = ardash.lato.utils.Txt.get("on", "ON");
		final String OFF = ardash.lato.utils.Txt.get("off", "OFF");
		makePauseToggle(0, 0, new PauseToggle() {
			public String label() { return ardash.lato.utils.Txt.get("settings.music", "Music") + ": " + (Settings.isMusicOn() ? ON : OFF); }
			public void flip() { Settings.setMusicOn(!Settings.isMusicOn()); }
		});
		makePauseToggle(0, 1, new PauseToggle() {
			public String label() { return ardash.lato.utils.Txt.get("settings.sfx", "Sound") + ": " + (Settings.isSfxOn() ? ON : OFF); }
			public void flip() { Settings.setSfxOn(!Settings.isSfxOn()); }
		});
		makePauseToggle(0, 2, new PauseToggle() {
			public String label() { return ardash.lato.utils.Txt.get("settings.haptics", "Vibration") + ": " + (Settings.isHapticsOn() ? ON : OFF); }
			public void flip() { Settings.setHapticsOn(!Settings.isHapticsOn()); }
		});
		makePauseToggle(2, 0, new PauseToggle() {
			public String label() {
				final String v = Settings.isReduceMotion() ? ardash.lato.utils.Txt.get("settings.reduced", "Reduced") : ardash.lato.utils.Txt.get("settings.full", "Full");
				return ardash.lato.utils.Txt.get("settings.motion", "Motion") + ": " + v;
			}
			public void flip() { Settings.setReduceMotion(!Settings.isReduceMotion()); }
		});
		makePauseToggle(2, 1, new PauseToggle() {
			public String label() { return ardash.lato.utils.Txt.get("settings.colorblind", "Colorblind") + ": " + (Settings.isColorblind() ? ON : OFF); }
			public void flip() { Settings.setColorblind(!Settings.isColorblind()); }
		});
		makePauseToggle(2, 2, new PauseToggle() {
			public String label() {
				final int q = Settings.getQuality();
				final String v = q <= Settings.QUALITY_LOW ? ardash.lato.utils.Txt.get("quality.low", "Low")
						: (q == Settings.QUALITY_MEDIUM ? ardash.lato.utils.Txt.get("quality.medium", "Medium")
								: ardash.lato.utils.Txt.get("quality.high", "High"));
				return ardash.lato.utils.Txt.get("settings.quality", "Quality") + ": " + v;
			}
			public void flip() { Settings.setQuality((Settings.getQuality() + 1) % 3); } // cycle Low → Medium → High
		});
		// scarf cosmetic selector (coin-unlocked themes) — placed above the settings header, applied live
		makePauseToggle(1, 3, new PauseToggle() {
			public String label() {
				final long c = gm.getTotalCoins();
				return ardash.lato.utils.Txt.get("settings.scarf", "Scarf") + ": " + ardash.lato.utils.Cosmetics.selected(c).name;
			}
			public void flip() {
				final ardash.lato.utils.Cosmetics.Theme th = ardash.lato.utils.Cosmetics.cycleSelected(gm.getTotalCoins());
				if (scarf != null) scarf.applyTheme(th.color1, th.color2); // live recolour the current scarf
			}
		});
		final ardash.lato.ui.SettingRow leaveZen = new ardash.lato.ui.SettingRow("", "-") {
			public void act(float delta) {
				super.act(delta);
				setVisible(paused && !resuming && gm.isZen() && performer.getState().isStarted());
			}
		};
		leaveZen.setText("Leave Zen");
		leaveZen.setVisible(false);
		layout(new HudLayout() {
			public void apply(int w, int h) {
				final float cell = Math.min(h * 0.55f, w * 0.45f);
				leaveZen.setBounds(h * 0.04f, h * 0.04f, cell * 0.6f, h * 0.082f); // bottom left, clear of the tiles
			}
		});
		leaveZen.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON);
				setPaused(false);
				restartRun(AFTER_TITLE);
				return true;
			}
		});
		guiStage.addActor(leaveZen);

		// (U10/D5) The free "Coin Doubler" toggle was removed from settings — a permanent ×2-coins
		// switch is a balance hole and clashes with the "earn everything" rule. The underlying
		// Settings.isCoinDoublerOwned() plumbing stays, to be *earned* later (shop / daily first run).

		// ambience volume, drawn as a bar; a tap steps it
		makePauseToggle(0, 3, new PauseToggle() {
			public String label() { return "Ambience: ~" + Settings.getAmbienceLevel(); }
			public void flip() {
				Settings.setAmbienceLevel((Settings.getAmbienceLevel() + 1) % 5);
				setWindVolume(WIND_VOL_DUCKED);
			}
		});
		makePauseToggle(1, 0, new PauseToggle() {
			public String label() { return "Flip speed: " + new String[] { "Gentle", "Normal", "Quick" }[Settings.getFlipSpeed()]; }
			public void flip() { Settings.setFlipSpeed((Settings.getFlipSpeed() + 1) % 3); }
		});
		makePauseToggle(1, 1, new PauseToggle() {
			public String label() { return "Camera: " + new String[] { "Near", "Normal", "Wide" }[Settings.getCamera()]; }
			public void flip() { Settings.setCamera((Settings.getCamera() + 1) % 3); }
		});
		makePauseToggle(1, 2, new PauseToggle() {
			public String label() { return "Pause side: " + (Settings.isHudMirrored() ? "Left" : "Right"); }
			public void flip() {
				Settings.setHudMirrored(!Settings.isHudMirrored());
				for (HudLayout l : hudLayouts)
					l.apply(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
			}
		});

		// pause button (top-right) — only while riding; on the title screen the gear takes its place
		final ardash.lato.ui.GlassButton pauseBtn = new ardash.lato.ui.GlassButton(ardash.lato.ui.GlassButton.Icon.PAUSE) {
			public void act(float delta) {
				super.act(delta);
				setVisible(performer.getState().isStarted() && !performer.getState().isCrashed() && !paused);
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { pauseBtn.place(Settings.isHudMirrored() ? h * 0.075f : w - h * 0.075f, h * 0.922f, h * 0.045f); } // level with the ride display
		});
		pauseBtn.setVisible(false);
		pauseBtn.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				if (performer.getState().isStarted() && !performer.getState().isCrashed()) {
					setPaused(true);
					ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON); // sound hook
				}
				return true;
			}
		});
		guiStage.addActor(pauseBtn);

		// --- title screen: one big Play button in the middle, settings and leaderboard as corner icons ---
		final ardash.lato.ui.GlassButton playBtn = new ardash.lato.ui.GlassButton(ardash.lato.ui.GlassButton.Icon.PLAY) {
			public void act(float delta) {
				super.act(delta);
				setVisible(!performer.getState().isStarted() && !paused && !menuOpen() && logoClear());
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { playBtn.place(w * 0.5f, h * 0.33f, h * 0.082f); }
		});
		playBtn.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				if (paused || performer.getState().isStarted())
					return false;
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON);
				performer.userInput(true); // start the run — same path as tapping the world
				if (titleText != null) { // launch the title away, matching the tap-to-start pop
					titleText.clearActions();
					titleText.addAction(Actions3D.parallel(
							Actions3D.scaleTo(1.12f, 1.12f, 1.12f, 0.30f, Interpolation.pow2Out),
							Actions3D.fadeOut(0.30f)));
				}
				return true;
			}
			@Override
			public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
				performer.userInput(false); // release the hold so the run doesn't start mid-jump
			}
		});
		guiStage.addActor(playBtn);

		// LEADERBOARD — only shown when a platform leaderboard is wired AND the player is signed in
		final ardash.lato.ui.GlassButton lbBtn = new ardash.lato.ui.GlassButton(ardash.lato.ui.GlassButton.Icon.TROPHY) {
			public void act(float delta) {
				super.act(delta);
				setVisible(!performer.getState().isStarted() && !paused && ardash.lato.utils.Leaderboard.isAvailable());
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { lbBtn.place(w - h * 0.295f, h * 0.922f, h * 0.045f); }
		});
		lbBtn.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON);
				ardash.lato.utils.Leaderboard.show();
				return true;
			}
		});
		guiStage.addActor(lbBtn);

		// SETTINGS — opens the same panel the pause button uses
		final ardash.lato.ui.GlassButton setBtn = new ardash.lato.ui.GlassButton(ardash.lato.ui.GlassButton.Icon.GEAR) {
			public void act(float delta) {
				super.act(delta);
				setVisible(!performer.getState().isStarted() && !paused);
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) { setBtn.place(w - h * 0.075f, h * 0.922f, h * 0.045f); }
		});
		setBtn.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON);
				setPaused(true); // show the settings panel; tap the dim overlay to close back to the menu
				return true;
			}
		});
		guiStage.addActor(setBtn);
		menuActors.add(playBtn);
		menuActors.add(lbBtn);
		menuActors.add(setBtn); // their alpha is driven together by updateTitleIdle() once the run hasn't started

		buildMenu();

		// --- Alto-style greeting toast: a warm welcome on the title that fades after a few seconds, showing the
		// player's best distance when they have one. Self-positioning (top-centre) + self-timed; touch-disabled;
		// only before a run starts, and respects the living-title idle fade (menuFade). ---
		final float[] greetT = { 0f };
		final String greetBest = gm.getBestDistance() > 0 ? (" · Best: " + gm.getBestDistance() + " m") : "";
		final Label greet = new ShadowLabel(ardash.lato.utils.Txt.get("greeting", "Welcome, rider!") + greetBest, A.LabelStyleAsset.SMALL_TEXT.style) {
			public void act(float delta) {
				super.act(delta);
				greetT[0] += delta;
				setPosition((getStage().getWidth() - getPrefWidth()) * 0.5f, getStage().getHeight() * 0.86f);
				float a;
				if (performer.getState().isStarted()) a = 0f;            // gone once the ride begins
				else if (greetT[0] < 0.6f) a = greetT[0] / 0.6f;         // fade in
				else if (greetT[0] < 4.2f) a = 1f;                       // hold
				else if (greetT[0] < 5.2f) a = 1f - (greetT[0] - 4.2f);  // fade out
				else a = 0f;
				getColor().a = a * menuFade;
				setVisible(a > 0.01f && !paused);
			}
		};
		greet.setFontScale(1.12f);
		greet.setTouchable(Touchable.disabled);
		guiStage.addActor(greet);

		// zen wake-catcher — active ONLY once the menu has faded to the living world. A tap then just
		// brings the menu back; it sits above the buttons and the tap-to-start table, so in zen neither
		// a button nor a run-start fires. When the menu is shown it is non-touchable (normal taps pass).
		wakeCatcher = new Image(A.getTextureRegion(ARAsset.FOG_PIX)) {
			public void act(float delta) {
				super.act(delta);
				final boolean zen = !performer.getState().isStarted() && !paused && menuFade < 0.5f;
				setTouchable(zen ? Touchable.enabled : Touchable.disabled);
			}
		};
		wakeCatcher.setColor(1f, 1f, 1f, 0f); // fully transparent — it only catches touches, never drawn
		wakeCatcher.setFillParent(true);
		wakeCatcher.setTouchable(Touchable.disabled);
		wakeCatcher.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				menuIdle = 0f; // wake the menu back up; swallow the tap so it doesn't start a run
				return true;
			}
		});
		guiStage.addActor(wakeCatcher);
		for (ardash.lato.ui.Panel p : panels)
			guiStage.addActor(p); // above the title buttons and the wake-catcher

		if (afterRestart != AFTER_TITLE) {
			final int after = afterRestart;
			afterRestart = AFTER_TITLE;
			guiStage.addActor(new com.badlogic.gdx.scenes.scene2d.Actor() {
				private float wait = after == AFTER_PLAY ? 0.12f : 0.6f; // straight back into the ride
				public void act(float delta) {
					wait -= delta;
					if (wait > 0f)
						return;
					remove();
					if (after == AFTER_PLAY) {
						performer.userInput(true); // the same as a tap on the title
						performer.userInput(false);
						launchTitle();
					} else {
						openPage(after == AFTER_GARAGE ? garagePanel : missionsPanel);
					}
				}
			});
		}

		// full-screen transition overlay — added last so it sits on top of the whole HUD.
		// starts opaque black and fades out: a smooth fade-IN from black when the screen appears.
		fadeOverlay = new Image(A.getTextureRegion(ARAsset.FOG_PIX));
		fadeOverlay.setColor(0f, 0f, 0f, 1f);
		fadeOverlay.setFillParent(true);
		fadeOverlay.setTouchable(Touchable.disabled);
		fadeOverlay.addAction(Actions.fadeOut(0.5f));
		guiStage.addActor(fadeOverlay);
	}

	private void addDebugInfoView() {
		final LabelStyle lblStyle = A.LabelStyleAsset.DISTANCE_LABEL.style;
//		lblStyle.font = new BitmapFont();
		Label fps = new ShadowLabel("fps", lblStyle) {
			@Override
			public void act(float delta) {
				super.act(delta);
				final int countTSections = gm.tm.getSections().size();
				final int countTSegments = waveDrawer.getTSLSize();

				String lblText = "fps: "+ Gdx.graphics.getFramesPerSecond();
				lblText += "\nactors: "+stage3d.getRoot().getChildren().size;
				lblText += String.format("\nworld : B %s C %s PC %s", stage3d.world.getBodyCount(), stage3d.world.getContactCount(), performer.currentContacts);
				lblText += String.format("\nposition: %.2f %.2f", performer.getX(), performer.getY());
				lblText += String.format("\nspeed: %.2f %.2f%%", performer.getSpeed(), performer.getSpeedPercentage()*100f);
				lblText += "\nt-sections: "+countTSections + " t-segments: "+countTSegments;
				lblText += String.format("\nculling : drawn %s of %s", Group3D.draw2Count, Group3D.draw1Count);
				lblText += String.format("\ntime of day: %.2f %s %s fogginess: %.4f"
						, weather.currentTOD(), weather.getCurrentColorSchema(), weather.getCurrentPrecip(), weather.getCurrentFog());
				setText(lblText);
			}
		};
		Table mainTable = new Table();
//		mainTable.setTouchable(Touchable.enabled);
//		mainTable.addListener(new InputListener() {
//			@Override
//			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
//				performer.userInput(true);
////				performer.setSpeed(Performer.MIN_SPEED);
////				gm.setStarted(true);
//				return true;
//			}
//			@Override
//			public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
//				performer.userInput(false);
//				super.touchUp(event, x, y, pointer, button);
//			}
//		});
		guiStage.addActor(mainTable);
		mainTable.setFillParent(true);
		mainTable.row().colspan(3).expandX().fillX();
		mainTable.add(fps);
		mainTable.row().expandY();
//		mainTable.add(img);
		mainTable.add();
		mainTable.row();
		
		Image pause = new Image(A.getTextureRegion(ARAsset.PAUSE));
		pause.setColor(Color.WHITE.cpy());
		pause.getColor().a = .8f;
//		pause.setSize(10f, 10f);
		mainTable.add(pause).height(40f).width(40f).left();
	}

	/**
	 * Shows a floating trick / near-miss / big-air popup (e.g. "360  +200  x2"). It rises and
	 * fades; under reduce-motion it just fades in place (no rise). Called by {@link GameManager#addTrickScore}.
	 */
	private final Vector3 shade = new Vector3();

	/** Put the shadow on the snow below the rider, fainter the higher they are. */
	private void shadowUnderRider(ardash.lato.ui.WorldOverlay world) {
		final float x = performer.getX() + performer.getWidth() * 0.5f;
		final float ground = waveDrawer.getHeightAt(x), above = performer.getY() - ground;
		final float alpha = 0.34f * MathUtils.clamp(1f - above / 8f, 0f, 1f);
		if (above < -1f || alpha <= 0f) {
			world.shadow(0f, 0f, 0f, 0f);
			return;
		}
		final float right = stage3d.getViewport().project(shade.set(x + 1f, ground, 0f)).x;
		stage3d.getViewport().project(shade.set(x, ground, 0f));
		world.shadow(shade.x, shade.y, Math.abs(right - shade.x) * 1.8f, alpha);
	}

	/** Ask whether the fallen rider wants to carry on; {@code results} follow if not. */
	public void offerRevive(final int offer, final Runnable results) {
		final int have = (int) (offer == ardash.lato.meta.Revive.FOR_GEMS ? gm.getWallet().gems() : gm.getWallet().coins());
		final ardash.lato.ui.ReviveCard card = new ardash.lato.ui.ReviveCard(offer, have, new ardash.lato.ui.ReviveCard.Choice() {
			public void yes() {
				if (!gm.payRevive(offer)) {
					results.run();
					return;
				}
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.SHIELD);
				performer.revive();
				showTrickPopup("BACK IN!");
			}

			public void no() {
				results.run();
			}
		});
		guiStage.addActor(card);
	}

	/** Pause/resume the run: freezes the world (like hit-stop, but indefinitely) and shows the overlay. */
	private void setPaused(boolean p) {
		if (p) {
			paused = true;
			ardash.lato.actors.MusicProvider.getInstance().setDucked(true); // lower the music behind the pause menu
			setWindVolume(WIND_VOL_DUCKED); // also quieten the wind bed while paused
			if (pauseOverlay != null) {
				pauseOverlay.clearActions();
				pauseOverlay.getColor().a = 0.78f;
				pauseOverlay.setVisible(true);
				pauseOverlay.setTouchable(Touchable.enabled);
			}
		} else {
			resumeFromPause();
		}
	}

	/** Resume from pause with a gentle fade-back (the world stays frozen until the overlay has faded). */
	private void resumeFromPause() {
		ardash.lato.actors.MusicProvider.getInstance().setDucked(false); // restore music on the way out of pause
		setWindVolume(WIND_VOL); // restore the wind bed too
		if (!paused || pauseOverlay == null) {
			paused = false;
			return;
		}
		pauseOverlay.setTouchable(Touchable.disabled); // ignore taps during the fade-back
		if (Settings.isReduceMotion()) {
			paused = false;
			pauseOverlay.setVisible(false);
			pauseOverlay.getColor().a = 0.78f;
			return;
		}
		// (U8) resume a run with a 3-2-1 count-in: fade the overlay out, hide the pause UI (resuming), then
		// count the rider back in while the world stays frozen, and only unpause when it reaches zero. Pausing
		// on the title screen (not mid-run) just fades straight back.
		final boolean countIt = countIn != null && performer.getState().isStarted() && !performer.getState().isCrashed();
		if (countIt)
			resuming = true;
		pauseOverlay.clearActions();
		pauseOverlay.addAction(Actions.sequence(
				Actions.fadeOut(0.3f),
				Actions.run(new Runnable() {
					public void run() {
						pauseOverlay.setVisible(false);
						pauseOverlay.getColor().a = 0.78f; // restore for next pause
						if (countIt)
							countIn.start(new Runnable() {
								public void run() {
									paused = false;
									resuming = false;
								}
							});
						else
							paused = false;
					}
				})));
	}

	/** Register a HUD layout rule and apply it once now (so the actor is placed immediately and re-placed on resize). */
	private void layout(HudLayout l) {
		hudLayouts.add(l);
		l.apply(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
	}

	/**
	 * Whether the logo has risen above the place of the Play button. It travels up through the middle of the
	 * screen while the camera settles; the button waits for it instead of sitting on top of it.
	 */
	private boolean logoClear() {
		if (titleText == null || bootTime > 45f) // a safety net only: a slow start must not put the buttons on the logo
			return true;
		final Vector3 foot = stage3d.getViewport().project(
				new Vector3(titleText.getX() + 6.75f, titleText.getY(), titleText.getZ()));
		return foot.y > Gdx.graphics.getHeight() * 0.43f;
	}

	/**
	 * "Living title" idle fade (Alto-style): on the title screen, after {@link #TITLE_IDLE_LIMIT}s without
	 * input the menu, logo and hint ease away to reveal the living world; any touch, mouse move or key brings
	 * them back. Driven here (after the actors' own act()) but only once the boot entrance animations have
	 * finished (~1.3s), and never while a run or the pause/settings panel is up (so the title pop-out and
	 * pause hiding are left to run). Disabled under reduce-motion — the UI simply stays put.
	 */
	private void updateTitleIdle(float delta) {
		bootTime += delta;
		final boolean titleState = !performer.getState().isStarted() && !paused;
		if (menuOpen())
			menuIdle = 0f; // no idle fade behind the garage
		if (titleState) {
			final boolean input = Gdx.input.isTouched()
					|| Math.abs(Gdx.input.getDeltaX()) > 0 || Math.abs(Gdx.input.getDeltaY()) > 0
					|| Gdx.input.isKeyJustPressed(Keys.ANY_KEY);
			if (input) menuIdle = 0f; else menuIdle += delta;
			final float target = (ardash.lato.Settings.isReduceMotion() || menuIdle <= TITLE_IDLE_LIMIT) ? 1f : 0f;
			final float step = delta / TITLE_FADE_TIME;
			if (menuFade < target) menuFade = Math.min(target, menuFade + step);
			else if (menuFade > target) menuFade = Math.max(target, menuFade - step);
			if (bootTime > 1.3f) { // entrance animations own the alpha during the boot reveal
				for (final com.badlogic.gdx.scenes.scene2d.Actor a : menuActors)
					a.getColor().a = menuFade;
				if (titleText != null)
					titleText.getColor().a = menuFade;
			}
		} else {
			// during a run or the pause/settings panel: reset so the menu fades back in cleanly next time
			menuFade = 0f;
			menuIdle = 0f;
			if (paused && !performer.getState().isStarted() && titleText != null)
				titleText.getColor().a = 0f; // the logo would show through the settings panel
		}
	}

	/** A single tappable settings row shown on the pause screen. */
	private interface PauseToggle {
		/** The current display text, e.g. "Music: ON". */
		String label();
		/** Flip/cycle the underlying setting. */
		void flip();
	}

	/**
	 * Build one tile of the settings panel (visible only while paused): it shows the live value and cycles it
	 * on tap. The tiles form two columns.
	 */
	private void makePauseToggle(final int column, final int line, final PauseToggle toggle) {
		final ardash.lato.ui.SettingRow row = new ardash.lato.ui.SettingRow(ardash.lato.utils.Txt.get("on", "ON"),
				ardash.lato.utils.Txt.get("off", "OFF")) {
			public void act(float delta) {
				super.act(delta);
				setVisible(paused && !resuming);
				if (paused) setText(toggle.label()); // keep the text in step with the live setting
			}
		};
		row.setText(toggle.label());
		layout(new HudLayout() {
			public void apply(int w, int h) {
				final float cell = Math.min(h * 0.46f, w * 0.30f), gap = h * 0.04f;
				row.setBounds(w * 0.5f - cell * 0.5f + (column - 1) * (cell + gap), h * (0.60f - 0.098f * line), cell,
						h * 0.082f);
			}
		});
		row.setVisible(false);
		row.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				toggle.flip();
				row.setText(toggle.label());
				ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.COIN); // tiny tactile confirmation
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON); // sound hook
				return true; // consume so the dim overlay underneath doesn't resume
			}
		});
		guiStage.addActor(row);
	}

	/** Shake the camera with amplitude {@code mag} (world metres) for {@code dur} seconds (decaying). Off under reduce-motion. */
	public void shake(float mag, float dur) {
		if (ardash.lato.Settings.isReduceMotion())
			return;
		// let a stronger shake override a weaker one still in progress
		if (mag * dur >= shakeMag * shakeTime) {
			shakeMag = mag;
			shakeDur = dur;
			shakeTime = dur;
		}
	}

	/**
	 * Collect animation. The coin's sparks and ring burst where it was taken, then it flies to the counter
	 * along a curve: one coin for gold, three for an ice crystal, five for an aurora star, with the worth
	 * written large for the two rich ones. Visual only (the counter has already counted); off under
	 * reduce-motion, soft-capped so a frenzy sweep can't flood the stage.
	 */
	public void onCoinCollected(float wx, float wy, float wz, final int kind) {
		if (ardash.lato.Settings.isReduceMotion() || guiStage == null || stage3d == null || activeCoinFlyers > 24)
			return;
		final Vector3 sp = stage3d.getViewport().project(new Vector3(wx, wy, wz));
		if (sp.z < 0f || sp.z > 1f) return; // behind the camera / clipped
		final float w = guiStage.getWidth();
		final float h = guiStage.getHeight();
		if (sp.x < -60f || sp.x > w + 60f || sp.y < -60f || sp.y > h + 60f) return; // well off-screen
		// target = the coin counter (top-left); fall back to a sensible anchor if it isn't laid out yet
		float tx = w * 0.12f, ty = h * 0.93f;
		if (lblCoins != null) {
			final Vector2 t = lblCoins.localToStageCoordinates(new Vector2(lblCoins.getWidth() * 0.5f, lblCoins.getHeight() * 0.5f));
			if (t.x != 0f || t.y != 0f) { tx = t.x; ty = t.y; }
		}
		final boolean rich = kind != ardash.lato.meta.Rules.COIN_GOLD;
		final int flyers = kind == ardash.lato.meta.Rules.COIN_AURORA ? 5 : rich ? 3 : 1;
		final float sz = Math.max(14f, h * (rich ? 0.040f : 0.032f));
		spawnBurst(sp.x, sp.y, sz, ardash.lato.ui.CoinArt.tint(kind),
				kind == ardash.lato.meta.Rules.COIN_AURORA ? 2 : rich ? 1 : 0);
		for (int i = 0; i < flyers; i++)
			guiStage.addActor(flyer(ardash.lato.ui.CoinArt.region(kind), sp.x, sp.y, tx, ty, sz, i, flyers));
		if (rich) {
			final Label plus = new ShadowLabel("+" + gm.getCoinValue() * ardash.lato.meta.Rules.coinWorth(kind),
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
			guiStage.addActor(plus);
		}
	}

	private ardash.lato.ui.TreasureStrip treasureStrip;

	/** A gem, letter, key or chest was taken: sparks, a flight to the bottom of the screen and the report there. */
	public void onTreasureCollected(float wx, float wy, float wz, int type, int set, int index) {
		if (riderAura != null)
			riderAura.burst(type == ardash.lato.meta.Treasures.GEM ? new Color(0.31f, 0.94f, 0.75f, 1f)
					: new Color(1f, 0.82f, 0.28f, 1f));
		if (guiStage == null || stage3d == null || treasureStrip == null)
			return;
		final ardash.lato.meta.Treasures treasures = gm.getTreasures();
		final ardash.lato.meta.Treasures.Reward reward = gm.getLastReward();
		if (type == ardash.lato.meta.Treasures.GEM) {
			final long gems = gm.getWallet().gems();
			treasureStrip.show(type, "Gem", gems + (gems == 1 ? " gem" : " gems"));
		} else if (type == ardash.lato.meta.Treasures.KEY) {
			treasureStrip.show(type, "Treasure key", "A chest is waiting ahead");
		} else if (type == ardash.lato.meta.Treasures.CHEST) {
			if (reward == null) {
				treasureStrip.show(type, "Locked chest", "Find a key first");
			} else {
				treasureStrip.show(type, "Chest opened", reward.describe());
				coinShower();
			}
		} else {
			final String word = ardash.lato.meta.Treasures.SETS[set];
			final boolean done = reward != null && reward.completedSet == set;
			final int owned = done ? (1 << word.length()) - 1 : treasures.letters(set);
			treasureStrip.showLetters(set, owned, index, done ? word + " complete!" : "Letter " + word.charAt(index),
					done ? reward.describe() : Integer.bitCount(owned) + " of " + word.length());
			if (done)
				coinShower();
		}
		if (ardash.lato.Settings.isReduceMotion())
			return;
		final Vector3 sp = stage3d.getViewport().project(new Vector3(wx, wy, wz));
		final float sz = guiStage.getHeight() * 0.06f;
		spawnBurst(sp.x, sp.y, sz * 0.7f, ardash.lato.ui.TreasureArt.tint(type), 2);
		final com.badlogic.gdx.graphics.g2d.TextureRegion picture = type == ardash.lato.meta.Treasures.LETTER
				? ardash.lato.ui.TreasureArt.letter(ardash.lato.meta.Treasures.SETS[set].charAt(index))
				: ardash.lato.ui.TreasureArt.region(type);
		guiStage.addActor(flyer(picture, sp.x, sp.y, treasureStrip.targetX(), treasureStrip.targetY(), sz, 0, 1));
	}

	/** One small coin that swings out from the pickup and sweeps up into the counter, flipping as it goes. */
	private Image flyer(com.badlogic.gdx.graphics.g2d.TextureRegion picture, final float sx, final float sy, final float tx, final float ty,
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
			guiStage.addActor(glow);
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
			guiStage.addActor(spark);
		}
	}

	/**
	 * Coin-shower celebration — a burst of gold coins that rain down the top of the screen, for a big
	 * positive moment (coin frenzy = coins worth double). Same proven guiStage + Actions pattern as the
	 * game-over confetti; off under reduce-motion, soft self-limiting. Reusable for a future double-coin
	 * ad reward. Visual-only, nothing outside the HUD stage touched.
	 */
	public void coinShower() {
		if (ardash.lato.Settings.isReduceMotion() || guiStage == null)
			return;
		final float w = guiStage.getWidth();
		final float h = guiStage.getHeight();
		final int count = 22;
		for (int i = 0; i < count; i++) {
			final Image coin = new Image(ardash.lato.ui.CoinArt.region());
			final float sz = h * com.badlogic.gdx.math.MathUtils.random(0.018f, 0.032f);
			coin.setSize(sz, sz);
			coin.setOrigin(Align.center);
			coin.setPosition(com.badlogic.gdx.math.MathUtils.random(w * 0.1f, w * 0.9f),
					h + com.badlogic.gdx.math.MathUtils.random(0f, h * 0.3f));
			coin.setTouchable(Touchable.disabled);
			final float fall = h * com.badlogic.gdx.math.MathUtils.random(0.85f, 1.25f);
			final float drift = com.badlogic.gdx.math.MathUtils.random(-w * 0.08f, w * 0.08f);
			final float dur = com.badlogic.gdx.math.MathUtils.random(1.1f, 1.8f);
			coin.addAction(Actions.sequence(
				Actions.delay(com.badlogic.gdx.math.MathUtils.random(0f, 0.45f)),
				Actions.parallel(
					Actions.moveBy(drift, -fall, dur, Interpolation.pow2In),
					Actions.rotateBy(com.badlogic.gdx.math.MathUtils.random(180f, 540f), dur),
					Actions.sequence(Actions.delay(dur * 0.5f), Actions.fadeOut(dur * 0.5f))),
				Actions.removeActor()));
			guiStage.addActor(coin);
		}
	}

	/** Freeze the world for a few frames on an impact. Off under reduce-motion. */
	public void triggerHitStop(float seconds) {
		if (!ardash.lato.Settings.isReduceMotion())
			hitStop = Math.max(hitStop, seconds);
	}

	/** News in the sky below the trick banner: coin milestones, frenzy, achievements. */
	public void showTrickPopup(String text) {
		if (toast != null)
			toast.message(text);
	}

	/** A landed trick with its points and the combo multiplier. Called by {@link GameManager#addTrickScore}. */
	public void showTrick(String name, int points, int multiplier) {
		if (riderAura != null)
			riderAura.burst(multiplier > 1 ? new Color(1f, 0.82f, 0.28f, 1f) : new Color(0.55f, 0.88f, 1f, 1f));
		if (trickBanner != null)
			trickBanner.trick(name, points, multiplier);
	}

	private ardash.lato.ui.RiderAura riderAura;
	private boolean goldScarf;

	/** What to do once the next game screen is up. */
	public static final int AFTER_TITLE = 0, AFTER_PLAY = 1, AFTER_GARAGE = 2, AFTER_MISSIONS = 3;
	private static int afterRestart = AFTER_TITLE;

	/** Fade out and start over; {@code after} says where to land. */
	public void restartRun(int after) {
		if (transitioning)
			return;
		transitioning = true;
		afterRestart = after;
		if (after != AFTER_PLAY)
			gm.setNextMode(ardash.lato.meta.RunGoal.ENDLESS); // "play again" keeps the mode
		gm.onRunRestartMaybeAd(); // sparing between-runs interstitial (no-op unless ads enabled & not removed)
		fadeOverlay.clearActions();
		fadeOverlay.toFront();
		fadeOverlay.addAction(Actions.sequence(Actions.fadeIn(0.4f), Actions.run(new Runnable() {
			public void run() {
				// defer the actual screen swap to the top of the next render(): doing it here (inside
				// guiStage.act, mid-frame) would swap the screen before stage3d.act() runs, and the still-acting
				// actors would then cast the (now Loading) screen to GameScreen -> ClassCastException.
				pendingRestart = true;
			}
		})));
	}

	private void launchTitle() {
		if (titleText != null) {
			titleText.clearActions();
			titleText.addAction(Actions3D.parallel(Actions3D.scaleTo(1.12f, 1.12f, 1.12f, 0.30f, Interpolation.pow2Out),
					Actions3D.fadeOut(0.30f)));
		}
	}

	private boolean menuOpen() {
		for (ardash.lato.ui.Panel p : panels)
			if (p.isVisible())
				return true;
		return false;
	}

	/** The menu pages, their buttons on the title screen and what the back key does. */
	private void buildMenu() {
		final ardash.lato.ui.Panel.Host host = new ardash.lato.ui.Panel.Host() {
			public void lookChanged() { applyGarage(); }
			public void closed(ardash.lato.ui.Panel panel) {
				menuIdle = 0f;
				if (panel != morePanel && fromMore) { // back to the menu it was opened from
					fromMore = false;
					morePanel.open();
				} else {
					Gdx.input.setCatchKey(Keys.BACK, false);
				}
			}
			public void ride() {
				fromMore = false;
				for (ardash.lato.ui.Panel p : panels)
					p.close();
				performer.userInput(true); // the same as a tap on the title
				performer.userInput(false);
				launchTitle();
			}
			public void click(boolean good) {
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON);
				ardash.lato.utils.Haptics.pulse(ardash.lato.utils.Haptics.COIN);
			}
		};
		garagePanel = new ardash.lato.ui.GaragePanel(gm.getGarage(), gm.getWallet(), host);
		missionsPanel = new ardash.lato.ui.MissionsPanel(gm.getWeekly(), gm.getWallet(), host, gm.getJourney());
		final ardash.lato.ui.Panel modesPanel = new ardash.lato.ui.ModesPanel(gm.getStore(), gm.getWallet(), host,
				new ardash.lato.ui.ModesPanel.Choice() {
					public void ride(int mode) {
						gm.setNextMode(mode);
						host.ride();
					}
				});
		collectionPanel = new ardash.lato.ui.CollectionPanel(gm.getTreasures(), gm.getWallet(), host);
		final ardash.lato.ui.Panel shopPanel = new ardash.lato.ui.ShopPanel(gm.getShop(), gm.getWallet(), host);
		final ardash.lato.ui.Panel dailyPanel = new ardash.lato.ui.DailyPanel(gm.getDailyGift(), gm.getWallet(), host);
		final ardash.lato.ui.Panel helpPanel = new ardash.lato.ui.HelpPanel(gm.getWallet(), host);

		final java.util.List<ardash.lato.ui.MorePanel.Entry> entries = new java.util.ArrayList<ardash.lato.ui.MorePanel.Entry>();
		entries.add(tile("Modes", "Time, tricks, coins", ardash.lato.ui.MorePanel.MODES,
				new Color(0.72f, 0.55f, 1f, 1f), modesPanel));
		entries.add(tile("Missions", "Three new ones daily", ardash.lato.ui.MorePanel.MISSIONS,
				new Color(0.45f, 0.86f, 1f, 1f), missionsPanel));
		entries.add(tile("Collection", "Letters, badges, postcards", ardash.lato.ui.MorePanel.COLLECTION, new Color(1f, 0.55f, 0.45f, 1f), collectionPanel));
		entries.add(tile("Shop", "Keys, chests, head starts", ardash.lato.ui.MorePanel.SHOP, new Color(1f, 0.82f, 0.28f, 1f), shopPanel));
		entries.add(new ardash.lato.ui.MorePanel.Entry("Daily gift", "Seven days, then a chest", ardash.lato.ui.MorePanel.GIFT,
				new Color(0.31f, 0.94f, 0.75f, 1f), openFromMore(dailyPanel)) {
			@Override
			protected boolean waiting() {
				return gm.getDailyGift().ready(ardash.lato.ui.DailyPanel.today());
			}
		});
		entries.add(tile("Help", "Controls, orbs, credits", ardash.lato.ui.MorePanel.HELP, new Color(0.45f, 0.86f, 1f, 1f), helpPanel));
		final ardash.lato.ui.MorePanel.Hero hero = new ardash.lato.ui.MorePanel.Hero() {
			public com.badlogic.gdx.graphics.g2d.TextureRegion pose() {
				final ardash.lato.meta.Garage g = gm.getGarage();
				return ardash.lato.ui.RiderLook.pose(g.selected(ardash.lato.meta.Garage.RIDER),
						g.selected(ardash.lato.meta.Garage.BOARD), 0);
			}
			public String name() {
				return ardash.lato.meta.Garage.RIDER_NAME[gm.getGarage().selected(ardash.lato.meta.Garage.RIDER)];
			}
			public String board() {
				return ardash.lato.meta.Garage.BOARD_NAME[gm.getGarage().selected(ardash.lato.meta.Garage.BOARD)];
			}
			public int best() {
				return gm.getBestDistance();
			}
			public void change() {
				openFromMore(garagePanel).run();
			}
		};
		ardash.lato.ui.Panel.mascot = new ardash.lato.ui.Panel.Mascot() {
			public com.badlogic.gdx.graphics.g2d.TextureRegion pose() {
				return hero.pose();
			}
		};
		morePanel = new ardash.lato.ui.MorePanel(gm.getWallet(), host, hero,
				entries.toArray(new ardash.lato.ui.MorePanel.Entry[0]));

		java.util.Collections.addAll(panels, morePanel, garagePanel, missionsPanel, collectionPanel, shopPanel,
				dailyPanel, helpPanel, modesPanel);
		layout(new HudLayout() {
			public void apply(int w, int h) {
				for (ardash.lato.ui.Panel p : panels)
					p.layout(w, h);
			}
		});

		// Android back / Escape closes the page on top
		guiStage.addListener(new InputListener() {
			@Override
			public boolean keyDown(InputEvent event, int keycode) {
				if (keycode != Keys.BACK && keycode != Keys.ESCAPE)
					return false;
				for (ardash.lato.ui.Panel p : panels)
					if (p.isVisible()) {
						p.close();
						return true;
					}
				return false;
			}
		});

		// the title screen: Garage and Missions beside Play, everything else behind the menu button
		titleButton(ardash.lato.ui.GlassButton.Icon.BOARD, -1, "Garage", garagePanel);
		titleButton(ardash.lato.ui.GlassButton.Icon.FLAG, 1, "Missions", missionsPanel);
		titleButton(ardash.lato.ui.GlassButton.Icon.MENU, 0, null, morePanel);

		// spend a bought head start when the run begins
		guiStage.addActor(new com.badlogic.gdx.scenes.scene2d.Actor() {
			private boolean done;
			public void act(float delta) {
				if (!done && performer.getState().isStarted()) {
					done = true;
					gm.useStartItems();
				}
			}
		});
	}

	private Runnable openFromMore(final ardash.lato.ui.Panel panel) {
		return new Runnable() {
			public void run() {
				fromMore = false; // closing the menu itself must not reopen it
				morePanel.close();
				fromMore = true;
				openPage(panel);
			}
		};
	}

	private ardash.lato.ui.MorePanel.Entry tile(String name, String about, int icon, Color color, ardash.lato.ui.Panel panel) {
		return new ardash.lato.ui.MorePanel.Entry(name, about, icon, color, openFromMore(panel));
	}

	private void openPage(ardash.lato.ui.Panel panel) {
		Gdx.input.setCatchKey(Keys.BACK, true);
		panel.open();
	}

	/** side -1 or 1: beside the Play button with a name under it; 0: top corner, with a dot when a gift waits. */
	private void titleButton(ardash.lato.ui.GlassButton.Icon icon, final int side, final String name,
			final ardash.lato.ui.Panel panel) {
		final ardash.lato.ui.GlassButton button = new ardash.lato.ui.GlassButton(icon) {
			public void act(float delta) {
				super.act(delta);
				setVisible(!performer.getState().isStarted() && !paused && !menuOpen() && (side == 0 || logoClear()));
			}
			@Override
			public void draw(Batch batch, float parentAlpha) {
				super.draw(batch, parentAlpha);
				final float a = getColor().a * parentAlpha;
				if (a <= 0.01f)
					return;
				final float old = batch.getPackedColor();
				final ardash.lato.ui.StrokePen pen = ardash.lato.ui.StrokePen.get();
				final float cx = getX() + getWidth() * 0.5f, h = getStage().getHeight();
				if (name != null) {
					final float size = h * 0.022f;
					pen.text(batch, name, cx - pen.width(name, size) * 0.5f, getY() - size * 1.8f, size, size * 0.17f,
							new Color(1f, 1f, 1f, a));
				} else if (gm.getDailyGift().ready(ardash.lato.ui.DailyPanel.today())) {
					pen.dot(batch, getX() + getWidth() * 0.86f, getY() + getHeight() * 0.86f, getWidth() * 0.3f,
							new Color(1f, 0.82f, 0.28f, a));
				}
				batch.setPackedColor(old);
			}
		};
		layout(new HudLayout() {
			public void apply(int w, int h) {
				if (side == 0)
					button.place(w - h * 0.185f, h * 0.922f, h * 0.045f);
				else
					button.place(w * 0.5f + side * h * 0.19f, h * 0.33f, h * 0.055f);
			}
		});
		button.addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int b) {
				if (paused || performer.getState().isStarted())
					return false;
				ardash.lato.utils.Sfx.play(ardash.lato.utils.Sfx.Event.BUTTON);
				fromMore = false;
				openPage(panel);
				return true;
			}
		});
		guiStage.addActor(button);
		menuActors.add(button);
	}

	/** Put the garage choice on the rider: looks, trail and what the board does. */
	private void applyGarage() {
		final ardash.lato.meta.Garage g = gm.getGarage();
		gm.refreshLoadout();
		performer.setBoard(g.speedCapFactor(), g.jumpFactor(), g.spinFactor(), g.landingTolerance());
		performer.setLook(g.selected(ardash.lato.meta.Garage.RIDER), g.selected(ardash.lato.meta.Garage.BOARD),
				g.trailInUse());
		final String forced = System.getProperty("lato.probe.look"); // screenshot runs only
		if (forced != null) {
			final String[] f = forced.split(",");
			performer.setLook(Integer.parseInt(f[1]), Integer.parseInt(f[0]), Integer.parseInt(f[2]));
		}
		if (riderAura != null)
			riderAura.setLoadout(g.trailInUse(), g.orbMagnetFactor());
	}

	/** The golden board's scarf, and where the rider is on screen for the effects around him. */
	private void updatePowerLooks() {
		if (riderAura == null || scarf == null)
			return;
		final boolean gold = gm.getPowers().isActive(ardash.lato.meta.PowerUps.GOLDEN);
		if (gold != goldScarf) {
			goldScarf = gold;
			if (gold) {
				scarf.applyTheme(new Color(1f, 0.84f, 0.31f, 1f), new Color(0.93f, 0.60f, 0.08f, 1f));
			} else {
				final ardash.lato.utils.Cosmetics.Theme th = ardash.lato.utils.Cosmetics.selected(gm.getTotalCoins());
				scarf.applyTheme(th.color1, th.color2);
			}
		}
		final float mx = performer.getX() + performer.getWidth() * 0.5f, my = performer.getY() + performer.getHeight() * 0.45f;
		final Vector3 at = stage3d.getViewport().project(new Vector3(mx, my, performer.getZ()));
		final Vector3 metreOn = stage3d.getViewport().project(new Vector3(mx + 1f, my, performer.getZ()));
		riderAura.follow(at.x, at.y, metreOn.x - at.x, performer.getGroundSpeed(),
				performer.getState().isStarted() && !performer.getState().isCrashed() && !paused);
	}

	@Override
	public void render(float delta) {
		// perform a pending restart cleanly between frames, before any actor acts
		if (pendingRestart) {
			pendingRestart = false;
			gm.reset();
			gm.game.setScreen(new LoadingScreen(gm));
			return;
		}
		profiler.reset();
		perf.start();
		//draw something nice to look at
//        Gdx.gl.glClearColor(0f, 0f, 0f, 0f);
//    	Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
//    	Gdx.gl20.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        Gdx.gl.glClearColor(1, 0, 1, 0);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
//        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT );
//        Gdx.gl.glDisable(Gdx.gl.GL_DEPTH_TEST);
//        Gdx.gl.glEnable (Gdx.gl.GL_DEPTH_TEST);
//        Gdx.gl.glDepthFunc(Gdx.gl.GL_GREATER);
//        Gdx.gl.glDepthFunc(Gdx.gl.GL_LESS);
        Gdx.gl.glEnable (Gdx.gl.GL_BLEND);
//        Gdx.gl20.glClearDepthf(1.0f);
//    	Gdx.gl20.glBlendFunc(GL20.GL_ONE_MINUS_DST_COLOR, GL20.GL_ONE);
//    	Gdx.gl20.glBlendFunc(GL20.GL_ZERO, GL20.GL_ZERO);
//
//    	backStage.act(delta);
//    	stage.act(delta);
    	
    	// TODO tmp:
//    	Scarf sc = stage.getRoot().findActor("scarf");
//    	sc.setPosition(performer.getX(), performer.getY());
    	
    	updatePowerLooks();
    	guiStage.act(delta); // contains weather provider (keeps animating even during a hit-stop)
    	updateTitleIdle(delta); // living-title idle fade: menu fades to the world when idle, back on input

    	// unlock offline achievements as the run progresses (cheap: cached in-memory)
    	if (performer.getState().isStarted()) {
    		Achievements.onDistance(performer.getTraveledDistanceMeters(), this);
    		Achievements.onRunCoins(gm.getCoinsPickedUpThisRound(), this);
    	}

    	// crash impact flash — fire once, the moment the performer crashes (off under reduce-motion)
    	if (!crashFlashed && !ardash.lato.Settings.isReduceMotion() && performer.getState().isCrashed() && flashOverlay != null) {
    		crashFlashed = true;
    		flashOverlay.clearActions();
    		flashOverlay.getColor().a = 0.55f;
    		flashOverlay.addAction(Actions.fadeOut(0.35f));
    	}

    	// hit-stop: freeze the world for a couple of frames on impact for a punchy feel.
    	// the GUI (flash, dialog, weather) keeps animating; only the world/physics pauses.
    	// the pause button freezes the world the same way (indefinitely, until resumed).
    	if (hitStop > 0f)
    		hitStop -= delta;
    	final boolean frozen = hitStop > 0f || paused;

    	if (!frozen) {
    		// parallax: mountain ranges follow the performer's actual speed, capped at their individual max speed
    		final float speedPct = performer.getSpeed() / Performer.MAX_SPEED; // 0 when standing still, 1 at max speed
    		for (final MountainRange3 mr : mountainRanges)
    		{
    			mr.setSpeed(mr.getMaxSpeed() * speedPct);
    		}

    		backStage.act(delta);
    		mountainStage3d.act(delta);
    		stage3d.act(delta);
    		frontStage.act(delta);
    	}


		Group3D.draw1Count = 0;
		Group3D.draw2Count = 0;

		// screen-shake: offset the main camera just for this frame's draw, then restore it so the
		// follow animation (Camera3D.update translates relatively) stays clean between frames.
		float shx = 0f, shy = 0f;
		if (shakeTime > 0f && !ardash.lato.Settings.isReduceMotion()) {
			shakeTime -= delta;
			final float decay = shakeDur > 0f ? Math.max(0f, shakeTime / shakeDur) : 0f;
			final float mag = shakeMag * decay;
			shx = MathUtils.random(-mag, mag);
			shy = MathUtils.random(-mag, mag);
			stage3d.getCamera().position.add(shx, shy, 0f); // draws below call camera.update() which rebuilds the matrices
		}

		postProcessor.capture();
    	backStage.draw();
    	mountainStage3d.draw();
    	stage3d.draw(true);
    	frontStage.draw();
    	postProcessor.render();
    	if (performer.getState().isStarted())
    		drawRiderOnTop();

    	// clean screenshot (requested from the pause screen): capture the world now, before the HUD/overlay draw
    	if (captureCleanNextFrame) {
    		captureCleanNextFrame = false;
    		final String p = ardash.lato.utils.ScreenshotUtil.take();
    		pendingShotToast = (p != null);
    	}

    	if (postcardMetres > 0) {
    		ardash.lato.utils.ScreenshotUtil.savePostcard(postcardMetres);
    		postcardMetres = 0;
    		showTrickPopup(ardash.lato.utils.Txt.get("postcard.saved", "Postcard saved"));
    	}

    	guiStage.draw();

    	if (pendingShotToast) {
    		pendingShotToast = false;
    		showTrickPopup(ardash.lato.utils.Txt.get("shot.saved", "Screenshot saved"));
    	}

    	// undo the shake offset so the next frame's follow starts from the clean position
    	if (shx != 0f || shy != 0f) {
    		stage3d.getCamera().position.sub(shx, shy, 0f);
    	}

    	// in-game screenshot: F12 saves the just-drawn frame as a PNG (clean store/press shots)
    	if (Gdx.input.isKeyJustPressed(Keys.F12)) {
    		final String path = ardash.lato.utils.ScreenshotUtil.take();
    		if (path != null)
    			showTrickPopup(ardash.lato.utils.Txt.get("shot.saved", "Screenshot saved"));
    	}
    	
		perf.stop();
		
		float drawCalls = profiler.getDrawCalls();
		float textureBinds = profiler.getTextureBindings();
		final FloatCounter vc = profiler.getVertexCount();
		final int nc = profiler.getCalls();
		final int ss = profiler.getShaderSwitches();

		
		lastPerfOutput+=delta;
		if (GameManager.DEBUG_PRINT_PERFORMANCE_STATS &&  lastPerfOutput>=15f)
		{
	    	gm.performanceCounters.tick();
	    	System.out.println(gm.performanceCounters.toString(new StringBuilder()));
	    	lastPerfOutput = 0;
			System.out.println("dc: " + drawCalls + " tb: "+ textureBinds + " vc: "+ vc + " ss: "+ ss + " nc: "+ nc);
		}
		if (GameManager.DEBUG_PRINT_POOL_STATS &&  lastPerfOutput>=0.5f)
		{
	    	PoolsManager.printStatusOutput();
	    	lastPerfOutput = 0;
		}
		
//		float f1 = guiStage.getWidth();
//		float f2 = guiStage.getViewport().getWorldWidth();
//		float f3 = guiStage.getViewport().getWorldHeight();
//		System.out.println("f1: " + f1 + "f2: " + f2 + "f3: " + f3 );
	}

	private com.badlogic.gdx.graphics.g3d.Environment riderLight; // full white light, no fog

	/**
	 * The scarf and rider once more, after the glow and haze effects, so the player keeps their own colours
	 * and sharp edges in any weather and time of day.
	 */
	private void drawRiderOnTop() {
		if (riderLight == null) {
			riderLight = new com.badlogic.gdx.graphics.g3d.Environment();
			riderLight.set(com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute.createAmbientLight(1f, 1f, 1f, 1f));
		}
		stage3d.getViewport().apply();
		final com.badlogic.gdx.graphics.g3d.ModelBatch batch = stage3d.getModelBatch();
		Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
		batch.begin(stage3d.getCamera());
		scarf.draw(batch, riderLight);
		batch.end();
		Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT); // the rider covers the knot of the scarf
		batch.begin(stage3d.getCamera());
		performer.draw(batch, riderLight);
		batch.end();
	}

	@Override
	public void resize(int width, int height) {
		backStage.getViewport().update(width, height, false);
		backStage.getCamera().position.set(0f, 0f, 0f); // this cam is centered so we can zoom in/out without moving the sun away from center
//		stage.getViewport().update(width, height, false);
		frontStage.getViewport().update(width, height, false);
		frontStage.getCamera().position.set(0f, 0f, 0f); // this cam is centered so we can zoom in/out without moving the sun away from center
		guiStage.getViewport().update(width, height, true);
		// re-place the absolutely-positioned HUD elements so they stay anchored at the new resolution
		for (HudLayout l : hudLayouts)
			l.apply(width, height);
	}

	@Override
	public void pause() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void resume() {
		// TODO Auto-generated method stub
		postProcessor.rebind();
	}

	@Override
	public void hide() {
		if (windMusic != null) windMusic.stop(); // stop the wind loop when leaving the screen (no stacking across runs)
	}

	/** Give the ride display the real terrain and the objects around the rider. Read-only. */
	private void feedScoutView(ardash.lato.ui.RideHud hud) {
		final float px = performer.getX() + performer.getWidth() / 2f;
		final float base = waveDrawer.hasGroundAt(px) ? waveDrawer.getHeightAt(px) : performer.getY();
		for (int i = 0; i < ardash.lato.ui.RideHud.SAMPLES; i++) {
			final float x = px + i - ardash.lato.ui.RideHud.BEHIND;
			final boolean solid = waveDrawer.hasGroundAt(x);
			hud.setGround(i, solid ? waveDrawer.getHeightAt(x) - base : 0f, solid);
		}
		hud.clearItems();
		for (ardash.gdx.scenes.scene3d.Actor3D actor : stage3d.getRoot().getChildren()) {
			final int kind;
			if (actor instanceof ardash.lato.actors3.Stone)
				kind = ardash.lato.ui.RideHud.ROCK;
			else if (actor instanceof ardash.lato.actors3.Coin)
				kind = ((ardash.lato.actors3.Coin) actor).getKind() == ardash.lato.meta.Rules.COIN_GOLD
						? ardash.lato.ui.RideHud.COIN : ardash.lato.ui.RideHud.GEM;
			else if (actor instanceof ardash.lato.actors3.PowerUp)
				kind = ardash.lato.ui.RideHud.POWER_UP;
			else
				continue;
			if (!actor.isVisible())
				continue;
			hud.addItem(kind, actor.getX() + (actor instanceof ardash.gdx.scenes.scene3d.shape.Image3D
					? ((ardash.gdx.scenes.scene3d.shape.Image3D) actor).getWidth() / 2f : 0f) - px,
					actor.getY() - base);
		}
	}

	@Override
	public void dispose() {
		if (collectionPanel != null)
			collectionPanel.forget();
		A.dispose();
		Disposables.gracefullyDisposeOf(backStage, frontStage, guiStage, mountainStage3d, stage3d);
		postProcessor.dispose();

	}

}
