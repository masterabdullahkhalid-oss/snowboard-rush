package ardash.lato.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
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

/**
 * A short studio/brand splash shown before the loading screen: the logo text fades and scales
 * in over gently drifting snow, holds, then fades out to black and hands over to {@link LoadingScreen}.
 * Uses only primitives + the eagerly-available label font, so it is safe before any game asset loads.
 */
public class SplashScreen implements Screen {
    private final GameManager gm;
    private final LatoGame game;
    private Stage stage;
    private ShapeRenderer sr;
    private Label logo;
    private Label tagline;

    private float time = 0f;
    private boolean switched = false;

    private static final float IN_END = 0.55f;   // fade/scale-in done
    private static final float HOLD_END = 1.45f;  // start fading out
    private static final float OUT_END = 1.95f;   // fully out → switch

    private static final int SNOW = 48;
    private final float[] snowX = new float[SNOW];
    private final float[] snowY = new float[SNOW];
    private final float[] snowR = new float[SNOW];
    private final float[] snowV = new float[SNOW];
    private final float[] snowPh = new float[SNOW];

    public SplashScreen(GameManager gm) {
        this.gm = gm;
        this.game = gm.game;

        stage = new Stage(new ScreenViewport());

        logo = new Label("SNOWBOARD RUSH", A.LabelStyleAsset.DISTANCE_LABEL.style);
        logo.setAlignment(Align.center);
        logo.setWidth(Gdx.graphics.getWidth());
        logo.setY(Gdx.graphics.getHeight() * 0.52f);
        stage.addActor(logo);

        tagline = new Label("Mountain Adventure", A.LabelStyleAsset.DISTANCE_LABEL.style);
        tagline.setAlignment(Align.center);
        tagline.setFontScale(0.5f);
        tagline.setWidth(Gdx.graphics.getWidth());
        tagline.setY(Gdx.graphics.getHeight() * 0.44f);
        stage.addActor(tagline);

        sr = new ShapeRenderer();
        final float w = Gdx.graphics.getWidth();
        final float h = Gdx.graphics.getHeight();
        for (int i = 0; i < SNOW; i++) {
            snowX[i] = MathUtils.random(0f, w);
            snowY[i] = MathUtils.random(0f, h);
            snowR[i] = MathUtils.random(1.2f, 3.4f);
            snowV[i] = MathUtils.random(16f, 48f);
            snowPh[i] = MathUtils.random(0f, MathUtils.PI2);
        }
    }

    /** Draw layered mountain silhouettes using triangles (no assets needed). */
    private void drawMountains(ShapeRenderer sr, float w, float h, float alpha) {
        // back layer — large pale peaks
        sr.setColor(0.12f, 0.16f, 0.22f, 0.70f * alpha);
        triangle(sr, w * 0.0f, h * 0.3f,  w * 0.22f, h * 0.72f, w * 0.44f, h * 0.3f);
        triangle(sr, w * 0.28f, h * 0.3f, w * 0.55f, h * 0.80f, w * 0.82f, h * 0.3f);
        triangle(sr, w * 0.60f, h * 0.3f, w * 0.82f, h * 0.68f, w * 1.05f, h * 0.3f);
        // fill below mountains to horizon
        sr.rect(0f, 0f, w, h * 0.3f);
        // mid layer — slightly brighter
        sr.setColor(0.17f, 0.21f, 0.28f, 0.80f * alpha);
        triangle(sr, -w*0.1f, h*0.25f, w*0.18f, h*0.60f, w*0.46f, h*0.25f);
        triangle(sr, w*0.35f, h*0.25f, w*0.62f, h*0.70f, w*0.90f, h*0.25f);
        triangle(sr, w*0.72f, h*0.25f, w*0.95f, h*0.58f, w*1.18f, h*0.25f);
        sr.rect(0f, 0f, w, h * 0.25f);
        // snow caps — white tips
        sr.setColor(1f, 1f, 1f, 0.18f * alpha);
        triangle(sr, w*0.17f, h*0.665f, w*0.22f, h*0.72f, w*0.27f, h*0.665f);
        triangle(sr, w*0.50f, h*0.755f, w*0.55f, h*0.80f, w*0.60f, h*0.755f);
        triangle(sr, w*0.57f, h*0.645f, w*0.62f, h*0.70f, w*0.67f, h*0.645f);
    }

    private static void triangle(ShapeRenderer sr, float x1, float y1, float x2, float y2, float x3, float y3) {
        sr.triangle(x1, y1, x2, y2, x3, y3);
    }

    @Override
    public void show() {
    }

    @Override
    public void render(float delta) {
        time += delta;

        Gdx.gl.glClearColor(0.05f, 0.07f, 0.11f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        final float w = Gdx.graphics.getWidth();
        final float h = Gdx.graphics.getHeight();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.setProjectionMatrix(stage.getCamera().combined);
        sr.begin(ShapeType.Filled);

        // --- mountain silhouettes (X1) ---
        drawMountains(sr, w, h, Math.min(1f, time / IN_END));

        sr.setColor(1f, 1f, 1f, 0.5f);
        for (int i = 0; i < SNOW; i++) {
            snowY[i] -= snowV[i] * delta;
            snowX[i] += MathUtils.sin(time * 1.2f + snowPh[i]) * 9f * delta;
            if (snowY[i] < -4f) {
                snowY[i] = h + 4f;
                snowX[i] = MathUtils.random(0f, w);
            }
            sr.circle(snowX[i], snowY[i], snowR[i], 8);
        }
        sr.end();

        // logo fade + scale in, hold, then fade out
        float a;
        float scale;
        if (time < IN_END) {
            final float f = Interpolation.pow2Out.apply(time / IN_END);
            a = f;
            scale = 0.7f + 0.3f * f;
        } else if (time < HOLD_END) {
            a = 1f;
            scale = 1f;
        } else {
            final float f = MathUtils.clamp((time - HOLD_END) / (OUT_END - HOLD_END), 0f, 1f);
            a = 1f - f;
            scale = 1f + 0.08f * f;
        }
        logo.getColor().a = a;
        logo.setFontScale(scale);
        tagline.getColor().a = a * 0.9f;
        tagline.setFontScale(0.5f * scale);

        stage.act(delta);
        stage.draw();

        // final fade to black then hand over
        if (time >= HOLD_END) {
            final float k = MathUtils.clamp((time - HOLD_END) / (OUT_END - HOLD_END), 0f, 1f);
            sr.begin(ShapeType.Filled);
            sr.setColor(0f, 0f, 0f, k);
            sr.rect(0f, 0f, w, h);
            sr.end();
        }
        if (time >= OUT_END && !switched) {
            switched = true;
            game.setScreen(new LoadingScreen(gm));
        }
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        logo.setWidth(width);
        logo.setY(height * 0.52f);
        tagline.setWidth(width);
        tagline.setY(height * 0.44f);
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
