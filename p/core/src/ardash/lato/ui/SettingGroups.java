package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;

/** The three headed cards behind the settings rows (the rows are laid out by the game screen to match). */
public class SettingGroups extends Actor {

	private static final String[] NAME = { "Sound", "Play", "Display" };

	private final Color c = new Color(), d = new Color();

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (getStage() == null)
			return;
		final StrokePen pen = StrokePen.get();
		final float old = batch.getPackedColor();
		final float w = getStage().getWidth(), h = getStage().getHeight();
		final float cell = Math.min(h * 0.46f, w * 0.30f), gap = h * 0.04f, pad = h * 0.015f;
		for (int i = 0; i < NAME.length; i++) {
			final float x = w * 0.5f - cell * 0.5f + (i - 1) * (cell + gap) - pad;
			final float y = h * 0.285f, cw = cell + 2f * pad, ch = h * 0.485f;
			pen.panel(batch, x, y, cw, ch, h * 0.035f, c.set(0.20f, 0.32f, 0.55f, 0.55f * parentAlpha),
					d.set(0.06f, 0.11f, 0.24f, 0.65f * parentAlpha));
			final float size = h * 0.028f;
			pen.text(batch, NAME[i], x + (cw - pen.width(NAME[i], size)) * 0.5f, h * 0.715f, size, size * 0.17f,
					c.set(0.55f, 0.90f, 1f, parentAlpha));
		}
		batch.setPackedColor(old);
	}
}
