/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;

/** The coin total at the top left: the snow coin and the number in the ride display's lettering. */
public final class CoinCounter {

	private static final Color c = new Color(), TMP = new Color();
	private static final StringBuilder digits = new StringBuilder();

	/**
	 * @param label    text ending in the number, e.g. "Coins: 12"
	 * @param left     left edge of the counter
	 * @param top      top edge of the counter
	 * @param scale    1 normally, larger while a pickup pops
	 */
	public static void draw(Batch batch, CharSequence label, float left, float top, float screenH, float scale,
			float alpha) {
		digits.setLength(0);
		for (int i = 0; i < label.length(); i++) {
			final char ch = label.charAt(i);
			if (ch >= '0' && ch <= '9')
				digits.append(ch);
		}
		final StrokePen pen = StrokePen.get();
		final float old = batch.getPackedColor();
		final float h = screenH * 0.036f * scale;
		final float cx = left + h * 0.75f, cy = top - h * 0.75f;

		// a dark glass capsule, like the speed and distance rings: the number reads on any sky
		final float tw = pen.width(digits, h);
		final float capH = h * 1.86f, capW = h * 2.55f + tw;
		final float capX = cx - capH * 0.5f, capY = cy - capH * 0.5f;
		final float rim = Math.max(1.5f, h * 0.07f);
		pen.roundRect(batch, capX - rim, capY - rim, capW + rim * 2f, capH + rim * 2f, capH * 0.5f + rim,
				c.set(1f, 0.84f, 0.42f, 0.55f * alpha));
		pen.roundRect(batch, capX, capY, capW, capH, capH * 0.5f, c.set(0.07f, 0.11f, 0.23f, 0.86f * alpha));
		pen.roundRect(batch, capX + capH * 0.3f, cy + capH * 0.08f, capW - capH * 0.6f, capH * 0.3f, capH * 0.15f,
				c.set(1f, 1f, 1f, 0.07f * alpha));

		pen.glow(batch, cx, cy, h * 2.6f, h * 2.6f, c.set(1f, 0.80f, 0.25f, 0.30f * alpha));
		batch.setColor(1f, 1f, 1f, alpha);
		batch.draw(CoinArt.region(), cx - h * 0.8f, cy - h * 0.8f, h * 1.6f, h * 1.6f);

		final float x = cx + h * 1.12f, y = cy - h * 0.5f;
		pen.text(batch, digits, x, y, h, h * 0.165f, c.set(1f, 0.97f, 0.86f, alpha), TMP.set(1f, 0.80f, 0.36f, alpha));
		batch.setPackedColor(old);
	}

	private CoinCounter() {
	}
}
