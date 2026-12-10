/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

import ardash.lato.A;

/**
 * One row of the pause / settings panel: a rounded tile with the name on the left and the value on the
 * right. ON / OFF values are drawn as a switch. A text without ": " is a centred action button.
 */
public class SettingRow extends Widget {

	private static final Color ICE = Theme.ICE; // (U3) shared palette

	private final String on, off;
	private final Color c = new Color();
	private final GlyphLayout glyphs = new GlyphLayout();
	private String name = "", value;
	private String text = "";

	public SettingRow(String on, String off) {
		this.on = on;
		this.off = off;
		setTouchable(Touchable.enabled);
	}

	/** The row's content as "Name: value", or just "Name" for an action. */
	public void setText(String newText) {
		if (text.equals(newText))
			return;
		text = newText;
		final int split = newText.indexOf(": ");
		name = split < 0 ? newText : newText.substring(0, split);
		value = split < 0 ? null : newText.substring(split + 2);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float a = getColor().a * parentAlpha;
		final float old = batch.getPackedColor();
		final StrokePen pen = StrokePen.get();
		final BitmapFont font = A.FontAsset.F1_15.font;
		final float x = getX(), y = getY(), w = getWidth(), h = getHeight();

		pen.roundRect(batch, x, y, w, h, h * 0.34f, c.set(1f, 1f, 1f, 0.11f * a));

		final float textY = y + h * 0.5f + font.getCapHeight() * 0.5f;
		font.setColor(1f, 1f, 1f, a);
		glyphs.setText(font, name);
		font.draw(batch, glyphs, value == null ? x + (w - glyphs.width) * 0.5f : x + h * 0.45f, textY);

		if (value != null && (value.equals(on) || value.equals(off))) {
			final boolean isOn = value.equals(on);
			final float sw = h * 1.05f, sh = h * 0.52f;
			final float sx = x + w - h * 0.4f - sw, sy = y + (h - sh) * 0.5f;
			if (isOn)
				pen.roundRect(batch, sx, sy, sw, sh, sh * 0.5f, c.set(ICE.r, ICE.g, ICE.b, a));
			else
				pen.roundRect(batch, sx, sy, sw, sh, sh * 0.5f, c.set(0f, 0f, 0f, 0.45f * a));
			pen.dot(batch, isOn ? sx + sw - sh * 0.5f : sx + sh * 0.5f, sy + sh * 0.5f, sh * 0.8f,
					c.set(1f, 1f, 1f, (isOn ? 1f : 0.6f) * a));
		} else if (value != null && value.startsWith("~")) { // a level in quarters
			final int level = value.charAt(1) - '0';
			final float bw = w * 0.34f, bh = h * 0.16f, bx = x + w - h * 0.45f - bw, by = y + (h - bh) * 0.5f;
			pen.roundRect(batch, bx, by, bw, bh, bh * 0.5f, c.set(0f, 0f, 0f, 0.45f * a));
			if (level > 0)
				pen.roundRect(batch, bx, by, bw * level / 4f, bh, bh * 0.5f, c.set(ICE.r, ICE.g, ICE.b, a));
			pen.dot(batch, bx + bw * level / 4f, by + bh * 0.5f, h * 0.42f, c.set(1f, 1f, 1f, a));
		} else if (value != null) {
			font.setColor(ICE.r, ICE.g, ICE.b, a);
			glyphs.setText(font, value);
			font.draw(batch, glyphs, x + w - h * 0.45f - glyphs.width, textY);
		}
		font.setColor(Color.WHITE);
		batch.setPackedColor(old);
	}
}
