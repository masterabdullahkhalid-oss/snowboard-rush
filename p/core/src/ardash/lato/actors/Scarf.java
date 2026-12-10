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
package ardash.lato.actors;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;

import ardash.gdx.scenes.scene3d.Actor3D;
import ardash.gdx.scenes.scene3d.Group3D;
import ardash.gdx.scenes.scene3d.actions.Actions3D;
import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.A;
import ardash.lato.A.ARAsset;

/**
 * The rider's scarf: a short striped chain of cloth pieces, wide at the neck and narrow at the tail. Each
 * piece is dragged behind the one before it, while wind ripples it and its weight pulls it down.
 */
public class Scarf extends Group3D {

	private static final int SEGMENTS = 14;
	private static final int SHORTEST = 7;         // pieces visible at the lowest speed
	public static final float SEG_LEN = 0.17f;     // longest scarf: SEGMENTS * SEG_LEN = 2.4 m
	private static final float NECK_THICK = 0.24f, TAIL_THICK = 0.13f;
	private static final float OVERLAP = 1.35f;    // pieces overlap, so bends show no gaps
	private static final float WEIGHT = 3.2f;      // metres per second the cloth sinks
	private static final float RIPPLE = 4.5f;      // metres per second of the wave running down it
	public static final Color SCARF_COLOUR_1 = new Color(0xbc6d56ff);
	public static final Color SCARF_COLOUR_2 = new Color(0xa83c40ff);

	private final float[] x = new float[SEGMENTS];
	private final float[] y = new float[SEGMENTS];
	private float anchorX, anchorY;
	private float time;
	private int visibleSegments = -1;

	public Scarf() {
		final TextureRegion sTexture = A.getTextureRegion(ARAsset.FOG_PIX);
		final ModelBuilder mb = new ModelBuilder();
		setName("scarf");
		for (int i = 0; i < SEGMENTS; i++) {
			final Image3D img = new Image3D(SEG_LEN * OVERLAP, thickness(i), sTexture, mb);
			addActor(img);
			img.setColor((isStripe(i) ? SCARF_COLOUR_2 : SCARF_COLOUR_1).cpy());
			img.addAction(Actions3D.fadeOut(0f));
		}
	}

	private static float thickness(int i) {
		return MathUtils.lerp(NECK_THICK, TAIL_THICK, i / (float) (SEGMENTS - 1));
	}

	private static boolean isStripe(int i) {
		return i % 4 >= 2;
	}

	/** Recolour the scarf to a cosmetic theme: the second colour makes the stripes (see {@code Cosmetics}). */
	public void applyTheme(Color c1, Color c2) {
		if (c1 == null || c2 == null)
			return;
		for (int i = 0; i < SEGMENTS; i++) {
			final Actor3D ch = getChild(i);
			final float alpha = i < visibleSegments ? 1f : 0f;
			ch.setColor((isStripe(i) ? c2 : c1).cpy());
			ch.getColor().a = alpha;
		}
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		final float step = Math.min(delta, 1f / 30f); // a slow frame must not fling the cloth
		time += step;
		float fromX = anchorX, fromY = anchorY;
		for (int i = 0; i < SEGMENTS; i++) {
			// wind and weight move the point, then it is pulled back to one piece length
			final float tail = (i + 1) / (float) SEGMENTS;
			y[i] += (MathUtils.sin(time * 15f - i * 0.75f) * RIPPLE * tail - WEIGHT) * step;
			final float angle = MathUtils.atan2(fromY - y[i], fromX - x[i]);
			final float cos = MathUtils.cos(angle), sin = MathUtils.sin(angle);
			x[i] = fromX - cos * SEG_LEN;
			y[i] = fromY - sin * SEG_LEN;
			// the piece runs from this point towards the previous one, centred on that line
			final float half = thickness(i) * 0.5f;
			final Actor3D ch = getChild(i);
			ch.setPosition(x[i] + sin * half, y[i] - cos * half);
			ch.setRotation(angle * MathUtils.radiansToDegrees);
			fromX = x[i];
			fromY = y[i];
		}
	}

	/** Moves the knot at the neck; the rest follows. */
	@Override
	public void setPosition(float x, float y) {
		anchorX = x;
		anchorY = y;
	}

	@Override
	public float getX() {
		return anchorX;
	}

	@Override
	public float getY() {
		return anchorY;
	}

	/** Length by speed, 0 (slowest) to 1 (fastest). */
	public void setLength(float percentage) {
		show(SHORTEST + MathUtils.round((SEGMENTS - SHORTEST) * MathUtils.clamp(percentage, 0f, 1f)));
	}

	/** Take the scarf away, after a crash. */
	public void hide() {
		show(0);
	}

	private void show(int amountOfSegments) {
		if (amountOfSegments == visibleSegments)
			return;
		for (int i = 0; i < SEGMENTS; i++) {
			final Actor3D ch = getChild(i);
			ch.clearActions();
			ch.addAction(i < amountOfSegments ? Actions3D.fadeIn(0.35f) : Actions3D.fadeOut(0.35f));
		}
		visibleSegments = amountOfSegments;
	}
}
