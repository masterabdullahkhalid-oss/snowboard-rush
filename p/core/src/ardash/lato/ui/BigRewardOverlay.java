package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;

/**
 * U6: inaam lamha — a full-width golden banner that slides in from the top, holds
 * for 2 s, then fades out and removes itself. Used for mission completions and other
 * major reward moments during and after a run.
 */
public class BigRewardOverlay extends Actor {

	private static final float IN_T   = 0.35f;
	private static final float HOLD_T = 2.0f;
	private static final float OUT_T  = 0.4f;
	private static final float TOTAL  = IN_T + HOLD_T + OUT_T;

	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color();
	private final String headline;
	private final String sub;
	private float t = 0f;

	private static final Color GOLD   = new Color(1.00f, 0.84f, 0.22f, 1f);
	private static final Color WHITE  = new Color(1f, 1f, 1f, 1f);
	private static final Color BG     = new Color(0.10f, 0.08f, 0.02f, 0.88f);

	public BigRewardOverlay(String headline, String sub) {
		this.headline = headline;
		this.sub      = sub;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		t += delta;
		if (t >= TOTAL) {
			remove();
		}
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (getStage() == null) return;
		final float w = getStage().getWidth(), h = getStage().getHeight(), u = h / 100f;

		// compute alpha + slide-in offset
		float alpha, dy;
		if (t < IN_T) {
			final float f = Interpolation.bounceOut.apply(t / IN_T);
			alpha = f;
			dy = (1f - f) * 12f * u;
		} else if (t < IN_T + HOLD_T) {
			alpha = 1f;
			dy = 0f;
		} else {
			final float f = (t - IN_T - HOLD_T) / OUT_T;
			alpha = 1f - f;
			dy = f * 8f * u;
		}
		alpha = MathUtils.clamp(alpha, 0f, 1f);

		final float bandH = 16f * u;
		final float bandY = h * 0.72f + dy;
		final float cx    = w * 0.5f;

		// background band — wide glow oval as fill
		c.set(BG); c.a = BG.a * alpha;
		pen.glow(batch, cx, bandY + bandH * 0.5f, w * 1.1f, bandH * 1.6f, c);
		// gold rim lines
		c.set(GOLD); c.a = alpha;
		pen.line(batch, 0f, bandY + bandH, w, bandY + bandH, 0.6f * u, c);
		pen.line(batch, 0f, bandY, w, bandY, 0.6f * u, c);

		// animated star particles along top rim
		for (int i = 0; i < 5; i++) {
			final float px = w * (0.1f + i * 0.2f);
			final float py = bandY + bandH - 0.3f * u;
			final float pulse = 0.6f + 0.4f * MathUtils.sin(t * 4f + i * 1.3f);
			c.set(GOLD); c.a = alpha * pulse * 0.7f;
			pen.dot(batch, px, py, 1.4f * u * pulse, c);
		}

		// headline text
		final float hSize = 5.5f * u;
		c.set(GOLD); c.a = alpha;
		final float hW = pen.width(headline, hSize);
		pen.text(batch, headline, cx - hW * 0.5f, bandY + bandH * 0.52f, hSize, 0.8f, c);

		// subtitle
		final float sSize = 2.8f * u;
		c.set(WHITE); c.a = alpha * 0.9f;
		final float sW = pen.width(sub, sSize);
		pen.text(batch, sub, cx - sW * 0.5f, bandY + bandH * 0.17f, sSize, 0.8f, c);
	}
}
