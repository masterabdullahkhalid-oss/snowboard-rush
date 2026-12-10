package ardash.gdx.scenes.scene2d.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;

/**
 * A {@link Label} that draws a soft dark drop-shadow behind its text, so white HUD/title text stays
 * legible over bright snow and sky <em>and</em> dark night — a single fixed colour can't do both.
 *
 * <p>Drop-in replacement for {@link Label} with the same {@code (text, style)} constructor, so callers
 * (including anonymous subclasses that override {@code act()}) only change the type name. The shadow is
 * a second, dark, slightly-offset draw of the same text; everything else (font, alignment, colour, the
 * per-frame alpha/scale a caller sets) is inherited unchanged.</p>
 */
public class ShadowLabel extends Label {

	private static final float DX = 2f;           // shadow offset to the right (px)
	private static final float DY = 2f;           // shadow offset downward (px)
	private static final float SHADOW_ALPHA = 0.5f; // shadow darkness relative to the text's own alpha

	public ShadowLabel(CharSequence text, LabelStyle style) {
		super(text, style);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float x = getX();
		final float y = getY();
		final Color c = getColor();
		final float r = c.r, g = c.g, b = c.b, a = c.a;
		// shadow pass: same text, dark, nudged down-right (follows the text's current alpha so it fades with it)
		setColor(0f, 0f, 0f, a * SHADOW_ALPHA);
		setPosition(x + DX, y - DY);
		super.draw(batch, parentAlpha);
		// restore the real colour/position and draw the text on top
		setColor(r, g, b, a);
		setPosition(x, y);
		super.draw(batch, parentAlpha);
	}
}
