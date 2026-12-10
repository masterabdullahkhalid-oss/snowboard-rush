/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/** Bakes the game's {@link Lettering} into a normal {@link BitmapFont}, at the exact size needed. */
public final class GameFont {

	/**
	 * @param cap    height of a capital in pixels
	 * @param weight stroke thickness as a share of the cap height
	 */
	public static BitmapFont create(int cap, float weight) {
		final float stroke = Math.max(1.8f, cap * weight);
		final int pad = MathUtils.ceil(stroke * 0.5f) + 2;
		final int below = MathUtils.ceil(cap * 0.18f) + pad, above = MathUtils.ceil(cap * 0.12f) + pad;
		final int cellHeight = below + cap + above;
		final int page = cap > 46 ? 2048 : 1024;

		final Pixmap pixels = new Pixmap(page, page / 2, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		pixels.setColor(1f, 1f, 1f, 0f);
		pixels.fill();

		final BitmapFont.BitmapFontData data = new BitmapFont.BitmapFontData();
		data.capHeight = cap;
		data.xHeight = cap;
		data.ascent = 0f;
		data.descent = -cap * 0.22f;
		data.lineHeight = cap * 1.6f;
		data.down = -data.lineHeight;

		int penX = 1, penY = 1;
		for (char ch : (Lettering.characters() + "abcdefghijklmnopqrstuvwxyz").toCharArray()) {
			final Lettering.Glyph shape = Lettering.of(ch);
			final float lean = Lettering.SLANT * cap;
			// room for the slant above the cap height and, to the left, below the baseline
			final int left = pad + MathUtils.ceil(lean * 0.18f);
			final int width = left + MathUtils.ceil(shape.width * Lettering.SQUEEZE * cap + lean * 1.12f) + pad;
			if (penX + width + 1 > page) {
				penX = 1;
				penY += cellHeight + 1;
			}
			bake(pixels, shape, penX + left, penY + above + cap, cap, stroke, penX, penY, width, cellHeight);

			final BitmapFont.Glyph g = new BitmapFont.Glyph();
			g.id = ch;
			g.srcX = penX;
			g.srcY = penY;
			g.width = width;
			g.height = cellHeight;
			g.xoffset = MathUtils.round(stroke * 0.5f) - left;
			g.yoffset = -(cap + below);
			g.xadvance = MathUtils.round(shape.width * Lettering.SQUEEZE * cap + stroke + cap * 0.13f);
			data.setGlyph(ch, g);
			if (ch == ' ')
				data.spaceXadvance = g.xadvance;
			if (ch == '?')
				data.missingGlyph = g;
			penX += width + 1;
		}

		final Texture texture = new Texture(pixels, true);
		texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		pixels.dispose();
		return new BitmapFont(data, new TextureRegion(texture), true);
	}

	/** Anti-aliased strokes: each pixel's coverage comes from its distance to the nearest segment. */
	private static void bake(Pixmap pixels, Lettering.Glyph shape, float originX, float baseline, float cap,
			float stroke, int cellX, int cellY, int cellWidth, int cellHeight) {
		final float radius = stroke * 0.5f;
		final float[] cover = new float[cellWidth * cellHeight];
		for (float[] s : shape.strokes) {
			for (int k = 0; k + 3 < s.length; k += 2) {
				final float x1 = originX + (s[k] * Lettering.SQUEEZE + s[k + 1] * Lettering.SLANT) * cap;
				final float y1 = baseline - s[k + 1] * cap;
				final float x2 = originX + (s[k + 2] * Lettering.SQUEEZE + s[k + 3] * Lettering.SLANT) * cap;
				final float y2 = baseline - s[k + 3] * cap;
				final int fromX = Math.max(cellX, (int) (Math.min(x1, x2) - radius - 1));
				final int toX = Math.min(cellX + cellWidth - 1, (int) (Math.max(x1, x2) + radius + 1));
				final int fromY = Math.max(cellY, (int) (Math.min(y1, y2) - radius - 1));
				final int toY = Math.min(cellY + cellHeight - 1, (int) (Math.max(y1, y2) + radius + 1));
				final float dx = x2 - x1, dy = y2 - y1;
				final float length2 = Math.max(0.0001f, dx * dx + dy * dy);
				for (int y = fromY; y <= toY; y++) {
					for (int x = fromX; x <= toX; x++) {
						final float t = MathUtils.clamp(((x + 0.5f - x1) * dx + (y + 0.5f - y1) * dy) / length2, 0f, 1f);
						final float ex = x + 0.5f - x1 - dx * t, ey = y + 0.5f - y1 - dy * t;
						final float c = MathUtils.clamp(radius + 0.5f - (float) Math.sqrt(ex * ex + ey * ey), 0f, 1f);
						final int i = (y - cellY) * cellWidth + x - cellX;
						if (c > cover[i])
							cover[i] = c;
					}
				}
			}
		}
		for (int y = 0; y < cellHeight; y++)
			for (int x = 0; x < cellWidth; x++)
				pixels.drawPixel(cellX + x, cellY + y, Color.rgba8888(1f, 1f, 1f, cover[y * cellWidth + x]));
	}

	private GameFont() {
	}
}
