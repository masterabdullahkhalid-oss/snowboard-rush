package ardash.lato.actors;

import java.util.LinkedList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Disposable;
import com.github.czyzby.kiwi.util.gdx.asset.Disposables;

import ardash.lato.A;
import ardash.lato.A.ARAsset;
import ardash.lato.actions.MoreActions;
import ardash.lato.weather.EnvColors;
import ardash.lato.weather.FogColorChangeListener;
import ardash.lato.weather.SODChangeListener;
import ardash.lato.weather.SkyColorChangeListener;
import ardash.lato.weather.SunColorChangeListener;
import ardash.lato.weather.WeatherProvider;

public class SkyPlane extends Group implements StageAccessor, Disposable, SkyColorChangeListener, SunColorChangeListener, SODChangeListener, FogColorChangeListener {

	private static final float SUN_WIDTH = 2;
	private static final float MIN_STAR_SIZE = 0.1f;
	private static final float MAX_STAR_SIZE = 0.2f;
	private ShapeRenderer sr;
	private Group sunRotor, stars;
	private Image iSunGlow, iSun, iMoonGlow, iMoon;
	private Actor sunFlare, moonFlare;
	private Actor topColorHolder, bottomColorHolder, fogColorHolder;
	private List<SkyPlaneListener> listeners = new LinkedList<SkyPlane.SkyPlaneListener>();
	RandomXS128 rand = new RandomXS128(8793246527834L);

	// --- ambient life: occasional flocks of birds glide across the daytime sky. Drawn in the sky's own
	// ShapeRenderer pass (screen space, behind the stars/sun/mountains) as flapping silhouettes; only by
	// day. Self-contained: plain state + the sky's existing ShapeRenderer, nothing outside the sky touched. ---
	private final java.util.ArrayList<float[]> birds = new java.util.ArrayList<float[]>(); // {x, y, vx(px/s), flapPhase, flapSpeed, span(px)}
	private float birdCooldown = 6f;   // seconds until the next flock may appear
	private float birdDayAlpha = 1f;   // 0 at night, 1 by day (eased)
	private float birdDayTarget = 1f;  // where birdDayAlpha is heading (set from the day/night cycle)

	// drifting clouds: soft pale clusters that slide across the upper sky on a gentle wind. Same self-contained
	// ShapeRenderer idiom as the birds (screen space, in front of the sky gradient, behind sun/stars). ---
	private final java.util.ArrayList<float[]> clouds = new java.util.ArrayList<float[]>(); // {x, y, radius(px), vx(px/s)}
	private float cloudDayAlpha = 1f;   // 1 by day, dimmer at night (eased)
	private float cloudDayTarget = 1f;

	// Aurora Borealis: animated curtains of green/cyan/purple light, visible at night in cold biomes.
	// Self-contained: ShapeRenderer pass with additive blending, nothing outside the sky touched.
	private float auroraAlpha = 0f;        // current opacity (eased toward target)
	private float auroraTarget = 0f;       // 1f when night + cold biome, else 0f
	private float auroraPhase = 0f;        // animation phase advancing each frame
	private boolean auroraInColdBiome = false; // set by GameScreen when biome >= ICE

	public interface SkyPlaneListener{
		void onSunDirectionChanged(float newAngle);
	}
	
	public SkyPlane(float width, float height) {
		setSize(width, height);
		final float width2 = getWidth()/2f;
		final float height2 = getHeight()/2f;
		moveBy(-width2, 0f);// self center
		sr = new ShapeRenderer();
		sr.setAutoShapeType(true);
		setName("skyplane");
		this.setTouchable(Touchable.childrenOnly);
		
		stars = new Group(); // to manage general star visiblity and fading
		sunRotor = new Group();
		addActor(stars);
		addActor(sunRotor);
		sunRotor.setPosition(width2, height2); // center on plane
		stars.addAction(Actions.sequence(Actions.fadeOut(0f), Actions.visible(false)));
		
		// move a bit down, so sun moved behind mountains
		sunRotor.moveBy(0, -15);
		
		// STARS
		
		MathUtils.random = rand; // make always the same stars
		for ( int i=0; i<50; i++)
		{
			final Image img = new Image(A.getTextureRegion(ARAsset.FOG_PIX));
			final float size = MathUtils.random(MIN_STAR_SIZE, MAX_STAR_SIZE);
			final float ch = MathUtils.randomTriangular(237f, 298f, 237f); // red to blue
//			final float ch = MathUtils.random(55f, 62f); // mostly yellow
			final float cs = MathUtils.randomTriangular(0f, 30f, 0f)/100f; // more 0
			final float cv = 100f/100f;
			
			final float ang = MathUtils.random(0f, 360f);
			final float radius = MathUtils.random(10f, 30f);
			final Group rotor = new Group();
			stars.addActor(rotor);
			rotor.setPosition(sunRotor.getX(), sunRotor.getY());
			rotor.addActor(img);
			img.setWidth(size);
			img.setHeight(size);
			img.getColor().fromHsv(ch, cs, cv);
			img.setPosition(0, radius); // moon rotation radius, stars are above and next to moon
			rotor.setRotation(ang);
			img.setRotation(45f);
			img.setName("star");
			
			Action ra = Actions.run(new Runnable() {
				@Override
				public void run() {
					float r = rotor.getRotation();
					if (r<0) {
						r+=360f;
						rotor.setRotation(r);
					}
					if (r>90 && r<270)
					{
						// makes all stars invisbile that are currently in the bottom half
						rotor.setVisible(false);
					}
					else
					{
						rotor.setVisible(true);
						// apply 2 cos lookups
						// 1. cos: fades all stars in when they appear from the bottom, and fade out when they set
						// 2. cosDeg: lets all stars fade in and out every PI*2 degrees. That makes them flicker.
						rotor.getChild(0).getColor().a = MathUtils.cos(r)*MathUtils.cosDeg(r)*3;//*radius*1.01f;
						
					}
				}
			});
			rotor.addAction(Actions.forever(ra));
			rotor.addAction(Actions.forever(Actions.rotateBy(-360,WeatherProvider.SECONDS_PER_DAY)));
//			img.addAction(Actions.forever(Actions.rotateBy(360,WeatherProvider.SECONDS_PER_DAY)));
		}

		// SHOOTING STAR — an occasional streak across the night sky. Added to the `stars` group so it
		// inherits the night fade-in/out (hidden during the day). Self-contained: its own timer + alpha
		// envelope in act(), one reused Image, no Actions to leak, nothing outside the sky touched.
		final Image shootingStar = new Image(A.getTextureRegion(ARAsset.FOG_PIX)) {
			private static final float DUR = 0.55f;   // length of one streak (sec)
			private float cooldown = MathUtils.random(5f, 14f); // time until the next streak
			private float life = 0f;                  // remaining time of the current streak (0 = idle)
			private float vx, vy;                      // streak velocity (plane units/sec)
			@Override
			public void act(float delta) {
				super.act(delta);
				if (life > 0f) {
					life -= delta;
					moveBy(vx * delta, vy * delta);
					final float f = 1f - Math.max(0f, life) / DUR;        // 0..1 progress
					getColor().a = MathUtils.sin(f * MathUtils.PI);        // fade 0 -> 1 -> 0
					if (life <= 0f) { getColor().a = 0f; setVisible(false); }
					return;
				}
				cooldown -= delta;
				// only ignite while the star field is actually faded in (i.e. at night)
				if (cooldown <= 0f && getParent() != null && getParent().getColor().a > 0.5f) {
					cooldown = MathUtils.random(7f, 18f);
					life = DUR;
					// start in the upper sky, near the star field, and streak down-sideways
					final float startX = width2 + MathUtils.random(-26f, 26f);
					final float startY = height2 + MathUtils.random(14f, 30f);
					final float dir = MathUtils.randomBoolean() ? 1f : -1f;
					final float dx = dir * MathUtils.random(11f, 18f);
					final float dy = -MathUtils.random(5f, 9f);
					vx = dx / DUR;
					vy = dy / DUR;
					setPosition(startX, startY);
					setSize(1.6f, 0.28f);
					setOrigin(com.badlogic.gdx.utils.Align.center);
					setRotation(MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees);
					getColor().set(1f, 1f, 1f, 0f);
					setVisible(true);
				} else if (cooldown <= 0f) {
					cooldown = MathUtils.random(2f, 5f); // daytime: re-check soon, don't fire
				}
			}
		};
		shootingStar.setColor(1f, 1f, 1f, 0f);
		shootingStar.setVisible(false);
		shootingStar.setTouchable(Touchable.disabled);
		stars.addActor(shootingStar);


		// SUN
		
		// add sun glow
		iSunGlow = new Image(A.getTextureRegion(ARAsset.GLOW));
		iSunGlow.setWidth(SUN_WIDTH*26);
		iSunGlow.setHeight(SUN_WIDTH*26);
		sunRotor.addActor(iSunGlow);
		iSunGlow.setColor(new Color(1,1,1,0.51f)); // adjusting glow intensity here, changes appearance of max fog
		iSunGlow.setName("sunglow");

		
		// add sun shape
		iSun = new Image(A.getTextureRegion(ARAsset.SUN_SHAPE));
		iSun.setWidth(SUN_WIDTH);
		iSun.setHeight(SUN_WIDTH);
		sunRotor.addActor(iSun);
		iSun.setPosition(0, -20f); // sun rotation radius
		sunFlare = spawnFlareInForeground(iSun, 500f);
		iSun.setTouchable(Touchable.enabled);
		iSun.setName("sunshape");

		// move glow to sun
		iSunGlow.setPosition(iSun.getX()-iSunGlow.getWidth()/2f, iSun.getY()-iSunGlow.getHeight()/2f);

		
		// MOON

		// add moon glow
		iMoonGlow = new Image(A.getTextureRegion(ARAsset.GLOW));
		iMoonGlow.setWidth(SUN_WIDTH*26);
		iMoonGlow.setHeight(SUN_WIDTH*26);
		sunRotor.addActor(iMoonGlow);
		iMoonGlow.setColor(new Color(1,1,1,0.1f)); // adjusting glow intensity here, changes appearance of max fog
		iMoonGlow.setName("moonglow");

		
		// add moon shape
		iMoon = new Image(A.getTextureRegion(ARAsset.MOON_SHAPE));
		iMoon.setWidth(SUN_WIDTH);
		iMoon.setHeight(SUN_WIDTH);
		sunRotor.addActor(iMoon);
		iMoon.setPosition(0, 15f); // moon rotation radius
		moonFlare = spawnFlareInForeground(iMoon, 500f);
		moonFlare.getColor().mul(0.5f);
		moonFlare.setVisible(false);
		iMoon.setTouchable(Touchable.enabled);
		iMoon.setName("moonshape");

		// move moon glow to moon
		iMoonGlow.setPosition(iMoon.getX()-iMoonGlow.getWidth()/2f, iMoon.getY()-iMoonGlow.getHeight()/2f);

		
		// add dummy Actor to hold the color, so the color can be changed by an Action
		topColorHolder = new Actor();
		topColorHolder.setColor(EnvColors.DAY.skyTop);
		bottomColorHolder = new Actor();
		bottomColorHolder.setColor(EnvColors.DAY.skyBottom);
		fogColorHolder = new Actor();
		fogColorHolder.setColor(EnvColors.DAY.fog);
		addActor(topColorHolder);
		addActor(bottomColorHolder);
		addActor(fogColorHolder);
		
		MathUtils.random = new RandomXS128(); // bring randomness back
	}
	
	@Override
	public void act(float delta) {
		super.act(delta);
		updateBirds(delta);
		updateClouds(delta);
		auroraPhase += delta * 0.35f;
		if (auroraAlpha < auroraTarget) auroraAlpha = Math.min(auroraTarget, auroraAlpha + delta / 10f);
		else if (auroraAlpha > auroraTarget) auroraAlpha = Math.max(auroraTarget, auroraAlpha - delta / 10f);
	}

	/** Called by GameScreen when the biome changes — enables or disables the aurora based on whether we
	 *  are in a cold biome (ICE / TUNDRA / GLACIER, indices 3-5 in World.Biome). */
	public void setAuroraInColdBiome(boolean inColdBiome) {
		auroraInColdBiome = inColdBiome;
	}

	/** Ease the cloud day/night alpha, seed the clouds on first use, and drift them across the sky with wrap-around. */
	private void updateClouds(float delta) {
		if (cloudDayAlpha < cloudDayTarget) cloudDayAlpha = Math.min(cloudDayTarget, cloudDayAlpha + delta / 3f);
		else if (cloudDayAlpha > cloudDayTarget) cloudDayAlpha = Math.max(cloudDayTarget, cloudDayAlpha - delta / 3f);
		final float w = Gdx.graphics.getWidth();
		final float h = Gdx.graphics.getHeight();
		if (w <= 0f) return;
		if (clouds.isEmpty()) seedClouds(w, h);
		for (int i = 0; i < clouds.size(); i++) {
			final float[] c = clouds.get(i);
			c[0] += c[3] * delta; // drift on the wind
			final float cw = c[2] * 2.6f; // half-span of the cluster
			if (c[3] > 0f && c[0] - cw > w) c[0] = -cw;          // wrapped off the right → re-enter left
			else if (c[3] < 0f && c[0] + cw < 0f) c[0] = w + cw; // ...and vice versa
		}
	}

	/** Place a handful of clouds across the upper sky, all drifting the same way (one wind direction). */
	private void seedClouds(float w, float h) {
		final float dir = MathUtils.randomBoolean() ? 1f : -1f;
		for (int i = 0; i < 4; i++) {
			final float x = MathUtils.random(0f, w);
			final float y = h * MathUtils.random(0.60f, 0.9f);        // upper sky, above the mountain line
			final float r = h * MathUtils.random(0.03f, 0.055f);      // radius scales with screen height
			final float vx = dir * MathUtils.random(4f, 11f);         // slow drift
			clouds.add(new float[] { x, y, r, vx });
		}
	}

	/** Advance the bird flock and, in daylight, occasionally launch a new one. */
	private void updateBirds(float delta) {
		if (birdDayAlpha < birdDayTarget) birdDayAlpha = Math.min(birdDayTarget, birdDayAlpha + delta / 2.5f);
		else if (birdDayAlpha > birdDayTarget) birdDayAlpha = Math.max(birdDayTarget, birdDayAlpha - delta / 2.5f);

		final float w = Gdx.graphics.getWidth();
		for (int i = birds.size() - 1; i >= 0; i--) {
			final float[] b = birds.get(i);
			b[0] += b[2] * delta; // x += vx
			b[3] += b[4] * delta; // flap phase advances
			if ((b[2] > 0f && b[0] > w + 90f) || (b[2] < 0f && b[0] < -90f))
				birds.remove(i);
		}
		birdCooldown -= delta;
		if (birds.isEmpty() && birdCooldown <= 0f && birdDayTarget > 0.5f) {
			birdCooldown = MathUtils.random(14f, 32f);
			spawnFlock();
		}
	}

	/** Launch one loose V-formation of birds from one edge, crossing the upper sky. */
	private void spawnFlock() {
		final float w = Gdx.graphics.getWidth();
		final float h = Gdx.graphics.getHeight();
		final float dir = MathUtils.randomBoolean() ? 1f : -1f;
		final float speed = MathUtils.random(70f, 120f) * dir; // px/sec
		final float baseX = dir > 0f ? -40f : w + 40f;
		final float baseY = h * MathUtils.random(0.62f, 0.9f);
		final int n = MathUtils.random(3, 7);
		for (int i = 0; i < n; i++) {
			final float x = baseX - dir * i * MathUtils.random(26f, 40f);        // trailing birds sit behind
			final float y = baseY - i * MathUtils.random(5f, 11f) + MathUtils.random(-4f, 4f); // ...and fan into a V
			final float span = MathUtils.random(10f, 16f);
			final float flapSpeed = MathUtils.random(7f, 11f);
			birds.add(new float[] { x, y, speed, MathUtils.random(0f, MathUtils.PI2), flapSpeed, span });
		}
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {

		batch.end();

		Color color = getColor();
		sr.setColor(color.r, color.g, color.b, color.a * parentAlpha);

//		Gdx.gl.glEnable(GL20.GL_BLEND);
//		Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		sr.begin(ShapeRenderer.ShapeType.Filled);

		final Color bc = bottomColorHolder.getColor();
		final Color tc = topColorHolder.getColor();
		final Color fc = fogColorHolder.getColor();
		sr.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()/2f, bc, bc, fc, fc);
		sr.rect(0, Gdx.graphics.getHeight()/2f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()*10f, fc, fc, tc, tc);
		sr.end();

		// batch.end() switched blending off; without it the alpha of clouds and birds is ignored
		Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);

		// drifting clouds — soft pale clusters sliding across the upper sky (in front of the gradient, behind sun/stars)
		if (cloudDayAlpha > 0.02f && !clouds.isEmpty()) {
			sr.begin(ShapeRenderer.ShapeType.Filled);
			final float ca = 0.035f * cloudDayAlpha * color.a * parentAlpha;
			sr.setColor(0.96f, 0.97f, 1f, ca);
			for (int i = 0; i < clouds.size(); i++) {
				final float[] c = clouds.get(i);
				final float x = c[0], y = c[1], r = c[2];
				// three faint layers, each a little smaller, so the edge fades out instead of ending hard
				for (float k = 1.15f; k > 0.7f; k -= 0.2f) {
					sr.circle(x, y, r * k, 24);
					sr.circle(x - 1.3f * r, y - 0.18f * r, 0.70f * r * k, 20);
					sr.circle(x + 1.35f * r, y - 0.16f * r, 0.72f * r * k, 20);
					sr.circle(x - 0.6f * r, y + 0.30f * r, 0.82f * r * k, 20);
					sr.circle(x + 0.65f * r, y + 0.28f * r, 0.80f * r * k, 20);
				}
			}
			sr.end();
		}

		// ambient birds — distant flapping silhouettes gliding across the daytime sky
		if (birdDayAlpha > 0.02f && !birds.isEmpty()) {
			Gdx.gl.glLineWidth(2f);
			sr.begin(ShapeRenderer.ShapeType.Line);
			sr.setColor(0.12f, 0.13f, 0.17f, birdDayAlpha * 0.6f * color.a * parentAlpha);
			for (int i = 0; i < birds.size(); i++) {
				final float[] b = birds.get(i);
				final float x = b[0], y = b[1], span = b[5];
				final float flap = MathUtils.sin(b[3]);                                   // -1..1 wing beat
				final float wingY = span * (0.18f + 0.26f * Math.abs(flap)) * (flap >= 0f ? 1f : 0.55f);
				sr.line(x - span, y + wingY, x, y);  // left wing down to the body
				sr.line(x, y, x + span, y + wingY);  // body up to the right wing
			}
			sr.end();
		}

		// Aurora Borealis curtains (additive blending, only when alpha > 0)
		if (auroraAlpha > 0.01f) {
			drawAurora(auroraAlpha * color.a * parentAlpha);
		}

		Gdx.gl.glLineWidth(1f);
		Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
		sr.setColor(Color.WHITE);

//		batch.setBlendFunction(GL20.GL_ZERO, GL20.GL_ZERO);
		batch.begin();
		super.draw(batch, parentAlpha);

	}

	@Override
	public void onSkyColorChangeTriggered(Color targetTop, Color targetBottom, float seconds) {
		topColorHolder.addAction(Actions.color(targetTop, seconds));
		bottomColorHolder.addAction(Actions.color(targetBottom, seconds));
	}
	
	@Override
	public void onFogColorChangeTriggered(Color target, float seconds) {
		fogColorHolder.addAction(Actions.color(target, seconds));
	}

	@Override
	public void onSunColorChangeTriggered(Color target, float seconds) {
		iSunGlow.addAction(MoreActions.noAlphaColor(target, seconds));
		if (!getGameScreen().weather.getCurrentColorSchema().equals(EnvColors.NIGHT))
			sunFlare.addAction(MoreActions.noAlphaColor(target, seconds));
//		imgSun.addAction(Actions.color(target, seconds));
	}

//	boolean fading = false;
	@Override
	public void onSODChange(float newSOD, float hourOfDay, float delta, float percentOfDayOver, EnvColors currentColorSchema) {
		sunRotor.setRotation(percentOfDayOver * -360f);
		birdDayTarget = (hourOfDay > 6f && hourOfDay < 18.5f) ? 1f : 0f; // birds fly by day, roost at night
		cloudDayTarget = (hourOfDay > 6f && hourOfDay < 18.5f) ? 1f : 0.3f; // clouds dim but linger through the night
		final boolean isNight = (hourOfDay < 5f || hourOfDay > 19.5f);
		auroraTarget = (isNight && auroraInColdBiome) ? 0.85f : 0f;
		for (SkyPlaneListener listener : listeners) {
			listener.onSunDirectionChanged(sunRotor.getRotation());
		}
		
		// fadeOut doesn't work because the flare is not alpha-blended, it must be faded to black
		if (hourOfDay < 6.5f || hourOfDay > 18.1f)
			sunFlare.setVisible(false);
		else
			sunFlare.setVisible(true);
			
		if (hourOfDay < 4.9f || hourOfDay > 18.5f)
		{
			moonFlare.setVisible(true);
//			stars.addAction(Actions.fadeIn(3f));
			stars.addAction(Actions.sequence(Actions.visible(true), Actions.fadeIn(3f)));
		}
		else
		{
			moonFlare.setVisible(false);
			stars.addAction(Actions.sequence(Actions.fadeOut(3f), Actions.visible(false)));
		}
			
	}
	
	public void addListener (SkyPlaneListener l)
	{
		listeners.add(l);
	}

	/** Draw 3 animated sine-wave light curtains in additive blending. Each band has its own colour and phase
	 *  offset so they ripple independently, giving the classic aurora shimmer. */
	private void drawAurora(float alpha) {
		final float w = Gdx.graphics.getWidth();
		final float h = Gdx.graphics.getHeight();
		// additive blending: src + dst — colours accumulate to white, never darken, giving a glow feel
		Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);

		// band definition: { baseYFraction, amplitude(h fraction), freq, phaseOffset, r, g, b, bandAlpha }
		final float[][] bands = {
			{ 0.73f, 0.07f, 2.3f, 0f,    0.05f, 0.85f, 0.40f, 0.60f }, // green
			{ 0.66f, 0.05f, 1.7f, 1.4f,  0.05f, 0.75f, 0.90f, 0.45f }, // cyan
			{ 0.79f, 0.04f, 3.0f, 2.8f,  0.55f, 0.25f, 0.90f, 0.30f }, // purple
		};
		final int SEG = 80;
		final float dx = w / SEG;

		Gdx.gl.glLineWidth(3f);
		sr.begin(ShapeRenderer.ShapeType.Line);
		for (final float[] b : bands) {
			final float baseY   = h * b[0];
			final float amp     = h * b[1];
			final float freq    = b[2];
			final float phOff   = b[3];
			final float bandA   = alpha * b[7];
			// primary bright band
			sr.setColor(b[4], b[5], b[6], bandA);
			for (int i = 0; i < SEG; i++) {
				final float x1 = i * dx, x2 = (i + 1) * dx;
				final float y1 = baseY + amp * MathUtils.sin(x1 / w * MathUtils.PI2 * freq + auroraPhase + phOff);
				final float y2 = baseY + amp * MathUtils.sin(x2 / w * MathUtils.PI2 * freq + auroraPhase + phOff);
				sr.line(x1, y1, x2, y2);
			}
			// softer halo band slightly above — gives vertical depth
			sr.setColor(b[4], b[5], b[6], bandA * 0.28f);
			for (int i = 0; i < SEG; i++) {
				final float x1 = i * dx, x2 = (i + 1) * dx;
				final float y1 = baseY + h * 0.025f + amp * MathUtils.sin(x1 / w * MathUtils.PI2 * freq + auroraPhase + phOff + 0.3f);
				final float y2 = baseY + h * 0.025f + amp * MathUtils.sin(x2 / w * MathUtils.PI2 * freq + auroraPhase + phOff + 0.3f);
				sr.line(x1, y1, x2, y2);
			}
		}
		sr.end();
		Gdx.gl.glLineWidth(1f);
		// restore normal alpha blending for whatever follows
		Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	@Override
	public void dispose() {
		Disposables.gracefullyDisposeOf(sr);
	}

}
