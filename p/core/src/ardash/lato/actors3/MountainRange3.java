package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import ardash.gdx.scenes.scene3d.Actor3D;
import ardash.gdx.scenes.scene3d.Camera3D;
import ardash.gdx.scenes.scene3d.Group3D;
import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.screens.GameScreen;
import ardash.lato.weather.EnvColors;

public class MountainRange3 extends Group3D{

	/**
	 * actual speed in units per sec, eased towards {@link #targetSpeed} in {@link #act(float)}
	 */
	private float speed = 0f;
	
	/**
	 * requested speed in units per sec (set via {@link #setSpeed(float)})
	 */
	private float targetSpeed = 0f;
	
	/**
	 * maximum speed in units per sec of this range, i.e. when the performer runs at Performer.MAX_SPEED
	 */
	private float maxSpeed = 0f;
	
	/** smoothing time constant (sec) for the speed, so per-frame speed fluctuations don't make the parallax jitter */
	private static final float SPEED_SMOOTHING_TAU = 0.4f;
	
	/**
	 * number of mountains in the mountain range
	 */
	private final int numPieces;
	private final float STRETCH_X;
	public static final float MOUNT_SIZE = GameScreen.WORLD_WIDTH * 1.19275f;//0.275f;
	private final float distanceBetweenPieces = MOUNT_SIZE*0.77f; //0.77 of above
	private final float VARIANCE = (MOUNT_SIZE + distanceBetweenPieces) / 16f; //(avg of 2 val above) / 4
	/** Default teal color kept for the backward-compatible no-color constructor. */
	private static final Color DEFAULT_MOUNT_COLOR = new Color(68 / 255f, 145 / 255f, 140 / 255f, 1f);
	private Color ambientColor = EnvColors.DAY.ambient;

	public MountainRange3(int numPieces, float stretchX) {
		this(numPieces, stretchX, DEFAULT_MOUNT_COLOR);
	}

	/** @param baseColor body colour of every peak in this range (use progressively lighter colours for farther layers). */
	public MountainRange3(int numPieces, float stretchX, Color baseColor) {
		this.numPieces = numPieces;
		this.STRETCH_X = stretchX;
		// master mountain — all peaks are copies of this mesh
		Image3D masterimg = new Image3D(1, 1, baseColor, new ModelBuilder()) {
			private Vector3 position = new Vector3();
			@Override
			public boolean isCulled(Camera3D cam) {
		        this.transform.getTranslation(position);
		        return !cam.frustum.pointInFrustum(position);
			}
		};
		// master snow cap — small white diamond placed above each peak
		final Color capColor = new Color(0.90f, 0.94f, 1f, 1f);
		Image3D masterCap = new Image3D(1, 1, capColor, new ModelBuilder()) {
			private Vector3 position = new Vector3();
			@Override
			public boolean isCulled(Camera3D cam) {
		        this.transform.getTranslation(position);
		        return !cam.frustum.pointInFrustum(position);
			}
		};
		for (int i = 0; i < numPieces; i++) {
			final float px = distanceBetweenPieces * i + MathUtils.random(-VARIANCE, VARIANCE);
			final float py = MathUtils.random(-VARIANCE, VARIANCE);
			final float pz = 3 + (i % 2) * 0.01f;

			// main mountain body
			Image3D img = new Image3D(1, 1, masterimg) {
				private Vector3 position = new Vector3();
				@Override
				public boolean isCulled(Camera3D cam) {
			        this.transform.getTranslation(position);
			        if (cam.frustum.pointInFrustum(position)) return false;
			        position.x += MOUNT_SIZE;
			        if (cam.frustum.pointInFrustum(position)) return false;
			        position.x -= MOUNT_SIZE * 2f;
			        if (cam.frustum.pointInFrustum(position)) return false;
			        return true;
				}
			};
			img.rotateYaw(45f + 180f);
			img.rotateYaw(MathUtils.random(-2f, 2f));
			img.setScale(MOUNT_SIZE);
			img.translate(px, py, pz);
			addActor(img);
			img.setName("Mountain" + i);

			// snow cap: smaller white diamond sitting over the upper third of the peak
			Image3D cap = new Image3D(1, 1, masterCap) {
				private Vector3 position = new Vector3();
				@Override
				public boolean isCulled(Camera3D cam) {
			        this.transform.getTranslation(position);
			        return !cam.frustum.pointInFrustum(position);
				}
			};
			cap.rotateYaw(45f + 180f);
			cap.rotateYaw(MathUtils.random(-1.5f, 1.5f));
			cap.setScale(MOUNT_SIZE * 0.38f);
			// offset upward by ~20 % of full mountain height so cap sits at the peak
			cap.translate(px, py + MOUNT_SIZE * 0.19f, pz - 0.05f);
			addActor(cap);
			cap.setName("SnowCap" + i);
		}
		setScale(STRETCH_X, 1f, 1f); // stretch all sidewards: long mountains
//		rotateYaw(45f);
//		scale(0.00500f);
//		translate(60, -60, 0);
	
		// TODO bring the fog sprites back
//		// add gradiant fog at bottom
//		Image img = new Image(getAssets().getSTexture(SceneTexture.MOUNTAINFOG));
//		img.setSize(MOUNT_SIZE*numPieces, MOUNT_SIZE*1.4f);
//		addActor(img);
//		img.setName("groundFogBelowMountains");
//		img.setTouchable(Touchable.disabled);
//		
////		brighter clouds missing at bottom. otherwise blue-ish clouds too visible, see screenshots
//		Image imgBrightClouds = new Image(getAssets().getSTexture(SceneTexture.MOUNTAINFOG));
//		imgBrightClouds.setSize(MOUNT_SIZE*numPieces, MOUNT_SIZE*1.4f);
//		addActor(imgBrightClouds);
//		imgBrightClouds.setName("groundFogBelowMountains");
//		imgBrightClouds.setTouchable(Touchable.disabled);
//		imgBrightClouds.moveBy(0, -5f);
	}

	public float getSpeed() {
		return speed;
	}

	/**
	 * sets the requested speed; the actual speed eases towards it in {@link #act(float)}
	 */
	public void setSpeed(float speed) {
		this.targetSpeed = speed;
	}
	
	public float getMaxSpeed() {
		return maxSpeed;
	}
	
	public void setMaxSpeed(float maxSpeed) {
		this.maxSpeed = maxSpeed;
	}
	
	@Override
	public void act(float delta) {
		super.act(delta);
		// ease towards the target speed (GameScreen updates it each frame from the performer's speed)
		speed = MathUtils.lerp(speed, targetSpeed, 1f - (float)Math.exp(-delta / SPEED_SMOOTHING_TAU));
//		int i = 0;
//		translate(0.1f, 0, 0);
//		rotateYaw(1.1f);
//		scale(0.01f, 0, 0);
		for (int i=0; i< numPieces; i++)
		{
			final Actor3D child = getChild(i);
			child.translate(-speed*delta, 0,0);
			
			// all mountains will eventually move beyond -0. If that happens too far, send them back to the end.
			if (child.getX() < - MOUNT_SIZE/2f )
			{
				child.translate(distanceBetweenPieces*numPieces , 0,0);
			}
			
		}
		
//		final Vector3 gp = getChild(2).getGlobalPosition();
//		System.out.println("GP XXXXXXXXXXXXXXOOOOO: " + gp);

//		System.out.println(child.getX());
//		System.out.println(child.getWidth());
	}
	
}