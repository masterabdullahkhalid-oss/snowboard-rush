package ardash.lato.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import ardash.lato.A;
import ardash.lato.GameManager;
import ardash.lato.LatoGame;
import ardash.lato.weather.EnvColors;

public class LoadingScreen implements Screen {
	GameManager gm;
    private Stage stage;
    private LatoGame game;
    Label title;
    Label hint;

    private static final String[] TIPS = {
        "Tip: Tap and hold in the air to spin.",
        "Tip: Land straight to keep your speed.",
        "Tip: Grab coins along the way.",
        "Tip: Watch out for canyons!",
        "Tip: A smooth landing beats a big jump.",
        "Tip: Grabs score more than plain spins.",
        "Tip: Land on the downslope for a perfect landing bonus.",
        "Tip: Keep your combo alive — don't crash!",
        "Tip: Daily missions double your coin haul.",
        "Tip: Check the Garage to upgrade your board.",
        "Tip: Spin more than 360 for a bigger trick score.",
        "Tip: Near-misses on stones reward bold riders.",
        "Tip: Slide a grind rail right after a jump to stack combos.",
        "Tip: Faster speed = bigger score multiplier.",
        "Tip: Log in every day to build your streak reward.",
    };
    private int tipIdx = 0;
    private float tipTimer = 0f;

    // --- animated loading visuals (no game assets used — they're still loading) ---
    private ShapeRenderer sr;
    private float displayP = 0f;   // smoothed progress (lerps toward real)
    private float time = 0f;
    private boolean exiting = false; // assets done — fading out to black before switching
    private float exitA = 0f;        // exit-fade alpha 0..1
    private static final int SNOW = 54;
    private final float[] snowX = new float[SNOW];
    private final float[] snowY = new float[SNOW];
    private final float[] snowR = new float[SNOW];  // radius
    private final float[] snowV = new float[SNOW];  // fall speed
    private final float[] snowPh = new float[SNOW]; // drift phase

	public LoadingScreen(GameManager gm) {
		this.gm = gm;
		this.game = gm.game;

        stage = new Stage(new ScreenViewport());

        title = new Label("loading ...", A.LabelStyleAsset.DISTANCE_LABEL.style);
        title.setAlignment(Align.center);
        title.setWidth(Gdx.graphics.getWidth());
        title.setY(Gdx.graphics.getHeight() * 0.33f);
        stage.addActor(title);

        hint = new Label(TIPS[0], A.LabelStyleAsset.DISTANCE_LABEL.style);
        hint.setAlignment(Align.center);
        hint.setFontScale(0.6f);
        hint.setWidth(Gdx.graphics.getWidth());
        hint.setY(Gdx.graphics.getHeight() * 0.22f);
        stage.addActor(hint);

        sr = new ShapeRenderer();
        initSnow();
	}

    private void initSnow() {
        final float w = Gdx.graphics.getWidth();
        final float h = Gdx.graphics.getHeight();
        for (int i = 0; i < SNOW; i++) {
            snowX[i] = MathUtils.random(0f, w);
            snowY[i] = MathUtils.random(0f, h);
            snowR[i] = MathUtils.random(1.2f, 3.6f);
            snowV[i] = MathUtils.random(18f, 55f);
            snowPh[i] = MathUtils.random(0f, MathUtils.PI2);
        }
    }

	@Override
	public void show() {
		A.enqueueAll();
	}

	@Override
	public void render(float delta) {
		if (!exiting) {
			if (A.loadAsync()) {
				A.registerSfx(); // assets ready — wire sound effects into the Sfx hub
				exiting = true; // keep showing the (now full) bar and fade out to black
			}
		}
		final float p = A.getProgress();

        time += delta;
        // smooth the progress so the bar glides instead of snapping
        displayP += (p - displayP) * Math.min(1f, delta * 4f);

        // rotating tip text with a gentle fade in/out across a 3 s window
        tipTimer += delta;
        if (tipTimer >= 3.0f) {
            tipTimer = 0f;
            tipIdx = (tipIdx + 1) % TIPS.length;
            hint.setText(TIPS[tipIdx]);
        }
        float hintA = 1f;
        if (tipTimer < 0.4f) hintA = tipTimer / 0.4f;
        else if (tipTimer > 2.6f) hintA = (3.0f - tipTimer) / 0.4f;
        hint.getColor().a = MathUtils.clamp(hintA, 0f, 1f);

        final float w = Gdx.graphics.getWidth();
        final float h = Gdx.graphics.getHeight();

		// background: fade from dark to day-fog as loading completes
		Gdx.gl.glClearColor(0.04f + displayP * EnvColors.DAY.fog.r,
		                    0.06f + displayP * EnvColors.DAY.fog.g,
		                    0.10f + displayP * EnvColors.DAY.fog.b, 1f);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.setProjectionMatrix(stage.getCamera().combined);
        sr.begin(ShapeType.Filled);

        // --- mountain silhouettes (X2) ---
        final float mAlpha = 0.5f + displayP * 0.5f;
        sr.setColor(0.08f + displayP * 0.06f, 0.12f + displayP * 0.05f, 0.18f + displayP * 0.04f, mAlpha);
        sr.triangle(-w*0.05f, h*0.28f, w*0.20f, h*0.65f, w*0.45f, h*0.28f);
        sr.triangle(w*0.30f, h*0.28f, w*0.55f, h*0.74f, w*0.82f, h*0.28f);
        sr.triangle(w*0.65f, h*0.28f, w*0.88f, h*0.60f, w*1.10f, h*0.28f);
        sr.rect(0f, 0f, w, h * 0.28f);
        sr.setColor(1f, 1f, 1f, 0.14f * mAlpha);
        sr.triangle(w*0.165f, h*0.615f, w*0.20f, h*0.65f, w*0.235f, h*0.615f);
        sr.triangle(w*0.510f, h*0.700f, w*0.55f, h*0.74f, w*0.590f, h*0.700f);

        // --- drifting snow behind everything ---
        sr.setColor(1f, 1f, 1f, 0.55f);
        for (int i = 0; i < SNOW; i++) {
            snowY[i] -= snowV[i] * delta;
            final float dx = MathUtils.sin(time * 1.3f + snowPh[i]) * 10f * delta;
            snowX[i] += dx;
            if (snowY[i] < -4f) {
                snowY[i] = h + 4f;
                snowX[i] = MathUtils.random(0f, w);
            }
            sr.circle(snowX[i], snowY[i], snowR[i], 8);
        }

        // --- progress bar ---
        final float barW = w * 0.60f;
        final float barH = Math.max(10f, h * 0.018f);
        final float barX = (w - barW) * 0.5f;
        final float barY = h * 0.5f;
        final float fillW = barW * MathUtils.clamp(displayP, 0f, 1f);

        // track
        sr.setColor(0f, 0f, 0f, 0.28f);
        sr.rect(barX - 3f, barY - 3f, barW + 6f, barH + 6f);
        // fill (bright snow with a soft blue base), eased visually
        final float ease = Interpolation.pow2Out.apply(MathUtils.clamp(displayP, 0f, 1f));
        sr.setColor(0.72f, 0.86f, 1f, 1f);
        sr.rect(barX, barY, barW * ease, barH);
        // bright crest line on top of the fill
        sr.setColor(1f, 1f, 1f, 0.9f);
        sr.rect(barX, barY + barH - 2f, barW * ease, 2f);
        // shimmer sweep along the fill — a soft moving highlight so the bar feels "alive" (reduce-motion: off)
        final float fw = barW * ease;
        if (fw > 6f && !ardash.lato.Settings.isReduceMotion()) {
            final float sw = Math.max(6f, barW * 0.06f);
            final float sweep = ((time * 0.6f) % 1f) * fw;                 // travels across the fill
            final float sx = barX + MathUtils.clamp(sweep - sw * 0.5f, 0f, Math.max(0f, fw - sw));
            sr.setColor(1f, 1f, 1f, 0.22f);
            sr.rect(sx, barY, Math.min(sw, barX + fw - sx), barH);
        }

        // --- snowboarder glyph sliding along the fill ---
        final float gx = barX + fillW;
        final float gy = barY + barH + 10f;
        final float bob = MathUtils.sin(time * 6f) * 2f;
        // soft aura behind the rider (gentle glow)
        sr.setColor(0.72f, 0.86f, 1f, 0.18f);
        sr.circle(gx, gy + 7f + bob, 11f, 16);
        // board
        sr.setColor(0.15f, 0.18f, 0.24f, 1f);
        sr.rect(gx - 11f, gy - 2f + bob, 22f, 3f);
        // body
        sr.circle(gx, gy + 6f + bob, 4.2f, 12);
        // head
        sr.setColor(1f, 1f, 1f, 0.95f);
        sr.circle(gx, gy + 12f + bob, 2.6f, 10);

        sr.end();

        title.setText((int) (MathUtils.clamp(displayP, 0f, 1f) * 100f) + "%");
        stage.act(delta);
        stage.draw();

        // exit transition: fade the whole loading screen out to black, then hand over to the game
        if (exiting) {
            exitA += delta / ardash.lato.meta.Feel.LOADING_EXIT_FADE; // P1
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            sr.setProjectionMatrix(stage.getCamera().combined);
            sr.begin(ShapeType.Filled);
            sr.setColor(0f, 0f, 0f, Math.min(1f, exitA));
            sr.rect(0f, 0f, w, h);
            sr.end();
            if (exitA >= 1f) {
                game.setScreen(new GameScreen(gm));
                return;
            }
        }
	}

	@Override
	public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        title.setWidth(width);
        title.setY(height * 0.33f);
        hint.setWidth(width);
        hint.setY(height * 0.22f);
	}

	@Override
	public void pause() {
	}

	@Override
	public void resume() {
	}

	@Override
	public void hide() {
	}

	@Override
	public void dispose() {
		stage.dispose();
		if (sr != null) sr.dispose();
	}

}
