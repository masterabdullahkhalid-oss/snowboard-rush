package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import ardash.gdx.scenes.scene3d.pooling.PoolableActor3D;
import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.A;
import ardash.lato.A.ARAsset;
import ardash.lato.Settings;
import ardash.lato.ui.HouseArt;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import ardash.lato.weather.EnvColors;

public class Farmhouse extends PoolableActor3D implements TerrainItem{

	// --- chimney smoke: a few GLOW billboards that rise from the roof and fade, OWNED by the house so
	// pooling/culling reset them for free. Drawn in draw() at the house's world position + chimney offset. ---
	private static final float SCALE = 2.7f;
	private static final int PUFFS = 3;
	private static final float PUFF_DUR = 2.6f;   // seconds for one puff to rise and fade
	private static final float PUFF_RISE = 2.4f;  // how high a puff climbs (world units)
	private final Image3D[] puffs = new Image3D[PUFFS];
	private final float[] puffLife = new float[PUFFS];  // 0..1 progress of each puff
	private final float[] puffDrift = new float[PUFFS]; // sideways drift per puff (wind)
	private final Vector3 tmp = new Vector3();

	// --- lit windows: two warm glows that switch on at night (Alto-style lit cabins), also OWNED by the house.
	// Driven by the global day/night cycle (not per-house), eased so dusk/dawn fade smoothly. ---
	private int kind = HouseArt.CHALET;
	private float mirror = 1f;
	private final Color tint = new Color();
	private final Image3D[] windows = new Image3D[2];
	private float windowGlow = 0f; // 0 by day, 1 at night (eased)
	private Image3D sails; // only a windmill has them
	private float turn;

	public Farmhouse() {
		super(HouseArt.model());
		setName("farmhouse");
		setScale(SCALE);
        translate(0, -0.6f, 0);
        for (int i = 0; i < PUFFS; i++) {
            puffs[i] = new Image3D(0.7f, 0.7f, new Color(0.9f, 0.9f, 0.92f, 0.3f), A.getTextureRegion(ARAsset.GLOW), new ModelBuilder());
            puffLife[i] = (float) i / PUFFS;                 // stagger so they form a steady stream
            puffDrift[i] = MathUtils.random(0.25f, 0.8f) * (MathUtils.randomBoolean() ? 1f : -1f);
        }
        for (int i = 0; i < windows.length; i++)
            windows[i] = new Image3D(0.55f, 0.55f, new Color(1f, 0.74f, 0.33f, 1f), A.getTextureRegion(ARAsset.GLOW), new ModelBuilder()); // warm lit-window glow
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (!hasParent())
			return;
		if (!Settings.isReduceMotion())
			turn = (turn + 38f * delta) % 360f;
		for (int i = 0; i < PUFFS; i++) {
			puffLife[i] += delta / PUFF_DUR;
			if (puffLife[i] > 1f)
				puffLife[i] -= 1f; // loop → continuous stream
		}
		// ease the window glow towards the current day/night state (windows light up at dusk, off by day)
		final float wt = isNight() ? 1f : 0f;
		if (windowGlow < wt) windowGlow = Math.min(wt, windowGlow + delta / 2.5f);
		else if (windowGlow > wt) windowGlow = Math.max(wt, windowGlow - delta / 2.5f);
	}

	/** True when the weather cycle is in its NIGHT colour schema; false (and safe) during teardown. */
	private boolean isNight() {
		try {
			return getGameScreen().weather.getCurrentColorSchema().equals(EnvColors.NIGHT);
		} catch (Exception e) {
			return false;
		}
	}
	@Override
	public void draw(ModelBatch modelBatch, Environment environment) {
		final Environment env = getStage().dirLightenvironment;
		transform.getTranslation(tmp); // the house's actual world position this frame
		// painted unlit: cooled down as night falls, and paler the further back it stands
		final float far = MathUtils.clamp(-tmp.z / 24f, 0f, 1f);
		Daylight.tint(env, tint, windowGlow);
		tint.a = 1f - 0.12f * far;
		((ColorAttribute) materials.get(0).get(ColorAttribute.Diffuse)).color.set(tint);
		super.draw(modelBatch, null);
		final float side = HouseArt.WIDTH * getScaleY(), left = tmp.x - side * 0.5f * mirror;
		final float baseZ = tmp.z + 0.05f;
		if (kind == HouseArt.WINDMILL) {
			if (sails == null)
				sails = new Image3D(1f, 1f, new Color(1f, 1f, 1f, 1f),
						new com.badlogic.gdx.graphics.g2d.TextureRegion(HouseArt.sails()), new ModelBuilder());
			final float wide = side * HouseArt.SAILS / 100f;
			sails.getColor().set(tint.r, tint.g, tint.b, tint.a);
			sails.transform.setToTranslation(left + mirror * side * HouseArt.HUB_X / 100f,
					tmp.y + side * HouseArt.HUB_Y / 100f, baseZ).rotate(0f, 0f, 1f, turn).translate(-wide / 2f, -wide / 2f, 0f)
					.scale(wide, wide, wide);
			sails.draw(modelBatch, env);
		}
		// lit windows at night — cheap (2 quads), kept even on low quality for the atmosphere
		if (windowGlow > 0.02f) {
			final float[] at = HouseArt.WINDOW[kind];
			final float a = windowGlow * 0.8f, ws = 1.1f;
			for (int i = 0; i < windows.length; i++) {
				windows[i].getColor().a = a;
				windows[i].transform.setToTranslationAndScaling(left + mirror * side * at[i * 2] / 100f - 0.3f,
						tmp.y + side * at[i * 2 + 1] / 100f - 0.3f, baseZ, ws, ws, ws);
				windows[i].draw(modelBatch, env);
			}
		}
		// chimney smoke — skip on the lowest quality so weak phones stay smooth
		if (Settings.getQuality() <= Settings.QUALITY_LOW || HouseArt.CHIMNEY[kind] == null)
			return;
		final float baseX = left + mirror * side * HouseArt.CHIMNEY[kind][0] / 100f;
		final float baseY = tmp.y + side * HouseArt.CHIMNEY[kind][1] / 100f;
		for (int i = 0; i < PUFFS; i++) {
			final float life = puffLife[i];
			final float a = MathUtils.sin(life * MathUtils.PI) * 0.3f; // fade in then out as it rises
			if (a <= 0.01f)
				continue;
			final Image3D p = puffs[i];
			p.getColor().a = a;
			final float s = 0.8f + life * 1.4f; // grow as it climbs
			p.transform.setToTranslationAndScaling(baseX + puffDrift[i] * life, baseY + life * PUFF_RISE, baseZ, s, s, s);
			p.draw(modelBatch, env);
		}
	}
	@Override
	public void reset() {
		super.reset();
		for (int i = 0; i < PUFFS; i++)
			puffLife[i] = (float) i / PUFFS; // restart the smoke stream cleanly when the house is reused
	}
	
	@Override
	public void init() {
		super.init();
		// which building, and which way round: mostly homes, the larger places now and then
		final float pick = MathUtils.random();
		kind = pick < 0.22f ? HouseArt.CHALET : pick < 0.40f ? HouseArt.COTTAGE : pick < 0.57f ? HouseArt.LOG_CABIN
				: pick < 0.69f ? HouseArt.HOTEL : pick < 0.80f ? HouseArt.CAFE : pick < 0.90f ? HouseArt.BARN
						: HouseArt.WINDMILL;
		mirror = kind == HouseArt.HOTEL || kind == HouseArt.CAFE || MathUtils.randomBoolean() ? 1f : -1f; // signs read
		materials.get(0).set(TextureAttribute.createDiffuse(HouseArt.texture(kind)));
		materials.get(0).set(ColorAttribute.createDiffuse(Color.WHITE));
		setScale(SCALE * mirror, SCALE, SCALE);
		windowGlow = isNight() ? 1f : 0f;
		setPosition(0, 0, 0);
        translate(0, -0.6f, 0);
	}
	public void init(float rotation) {
		this.init(); // painted houses face the rider; the angle is no longer used
	}
	
//	@Override
//		public boolean remove() {
//		if (hasParent())
//			throw new RuntimeException("tmp");
//		return super.remove();
//		}
}
