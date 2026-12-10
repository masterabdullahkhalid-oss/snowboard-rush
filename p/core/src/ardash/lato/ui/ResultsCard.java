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
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.utils.Align;

import ardash.lato.A;

/**
 * The end-of-run card: title and cause, the distance as the hero number, a row of run statistics, the
 * daily missions with progress bars, the rank and the restart prompt. All values are given by the caller.
 */
public class ResultsCard extends Widget {

	private static final Color PANEL = new Color(0.05f, 0.09f, 0.18f, 1f);
	private static final Color WHITE = new Color(1f, 1f, 1f, 1f);
	private static final Color MUTED = new Color(0.68f, 0.76f, 0.88f, 1f);
	private static final Color ICE = new Color(0.45f, 0.86f, 1f, 1f);
	private static final Color GOLD = new Color(1f, 0.80f, 0.30f, 1f);
	private static final Color GREEN = new Color(0.45f, 0.92f, 0.60f, 1f);

	/** Everything the card shows. */
	public static class Data {
		public String runLine;
		public String title, cause, bestLine, rankName, footer, missionsTitle;
		public int distance, grade;
		public boolean newBest;
		public String[] statValues, statLabels;
		public String[] missionTexts, missionCounts;
		public float[] missionDone;   // 0..1 per mission
	}

	private final Data data;
	private final float u;            // layout unit: 1% of the screen height
	private final float cardWidth, cardHeight;
	private final Color c = new Color();
	private final GlyphLayout glyphs = new GlyphLayout();
	private final StringBuilder number = new StringBuilder();
	private float t;

	public ResultsCard(Data data, float screenWidth, float screenHeight) {
		this.data = data;
		u = screenHeight / 100f;
		cardWidth = Math.min(u * 92f, screenWidth * 0.92f);
		cardHeight = u * (73f + 6f * data.missionTexts.length);
	}

	@Override
	public float getPrefWidth() {
		return cardWidth;
	}

	@Override
	public float getPrefHeight() {
		return cardHeight;
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		t += delta;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float a = parentAlpha * getColor().a;
		final float oldColor = batch.getPackedColor();
		final StrokePen pen = StrokePen.get();
		final BitmapFont big = A.FontAsset.F1_30_BOLD.font;
		final BitmapFont small = A.FontAsset.F1_15.font;
		final float x = getX(), w = getWidth(), top = getY() + getHeight(), cx = x + w * 0.5f;
		final float pad = u * 5f;

		// panel: soft shadow, hairline rim, dark glass
		pen.glow(batch, cx, getY() + getHeight() * 0.5f, w * 1.5f, getHeight() * 1.4f, tone(Color.BLACK, 0.45f * a));
		pen.roundRect(batch, x - 2f, getY() - 2f, w + 4f, getHeight() + 4f, u * 4.2f, tone(WHITE, 0.16f * a));
		pen.roundRect(batch, x, getY(), w, getHeight(), u * 4f, tone(PANEL, 0.88f * a));

		float y = top - u * 4f;
		text(batch, big, data.title, cx, y, Align.center, WHITE, a);
		y -= u * 6.6f;
		text(batch, small, data.cause, cx, y, Align.center, MUTED, a);

		// hero distance, counting up, in the lettering of the ride display
		final int shown = Math.round(data.distance * Interpolation.pow2Out.apply(Math.min(1f, t / 0.9f)));
		number.setLength(0);
		number.append(shown);
		final float h = u * 11f, uh = u * 3.4f;
		final float numberWidth = pen.width(number, h) + u * 1.4f + pen.width("M", uh);
		final float nx = cx - numberWidth * 0.5f, ny = y - u * 5f - h;
		pen.glow(batch, cx, ny + h * 0.5f, numberWidth * 1.9f, h * 2.1f, tone(data.newBest ? GOLD : ICE, 0.16f * a));
		pen.text(batch, number, nx, ny, h, h * 0.13f, tone(WHITE, a), c.cpy().set(data.newBest ? GOLD : ICE).mul(1f, 1f, 1f, a));
		pen.text(batch, "M", nx + pen.width(number, h) + u * 1.4f, ny, uh, uh * 0.17f, tone(MUTED, a));

		y = ny - u * 2.4f;
		final float pulse = 0.75f + 0.25f * MathUtils.sin(t * 5f);
		text(batch, small, data.bestLine, cx, y, Align.center, data.newBest ? GOLD : MUTED, data.newBest ? a * pulse : a);

		// statistics
		y -= u * 5.5f;
		final int n = data.statValues.length;
		final float inner = w - 2f * pad;
		final float tileGap = u * 1.4f;
		final float tile = (inner - tileGap * (n - 1)) / n;
		for (int i = 0; i < n; i++) {
			final float tx = x + pad + i * (tile + tileGap);
			pen.roundRect(batch, tx, y - u * 11.5f, tile, u * 11.5f, u * 2f, tone(WHITE, 0.07f * a));
			text(batch, big, data.statValues[i], tx + tile * 0.5f, y - u * 1.8f, Align.center, WHITE, a);
			text(batch, small, data.statLabels[i], tx + tile * 0.5f, y - u * 7.8f, Align.center, MUTED, a);
		}
		y -= u * 14f;
		text(batch, small, data.runLine, cx, y, Align.center, WHITE, a);
		y -= u * 4.6f;

		// daily missions
		text(batch, small, data.missionsTitle, x + pad, y, Align.left, ICE, a);
		y -= u * 4.6f;
		for (int i = 0; i < data.missionTexts.length; i++) {
			final boolean done = data.missionDone[i] >= 1f;
			text(batch, small, data.missionTexts[i], x + pad, y, Align.left, WHITE, a);
			text(batch, small, data.missionCounts[i], x + w - pad, y, Align.right, done ? GREEN : MUTED, a);
			final float barY = y - u * 4.1f;
			pen.roundRect(batch, x + pad, barY, inner, u * 0.7f, u * 0.35f, tone(WHITE, 0.12f * a));
			if (data.missionDone[i] > 0f)
				pen.roundRect(batch, x + pad, barY, Math.max(u * 0.7f, inner * data.missionDone[i]), u * 0.7f,
						u * 0.35f, tone(done ? GREEN : ICE, a));
			y -= u * 6f;
		}

		// rank medal and totals
		y -= u * 1.6f;
		final Color medal = data.grade >= 3 ? GOLD
				: data.grade == 2 ? c.cpy().set(0.80f, 0.86f, 0.94f, 1f) : c.cpy().set(0.86f, 0.58f, 0.36f, 1f);
		final Color medalColor = new Color(medal);
		pen.dot(batch, x + pad + u * 1.7f, y - u * 1.1f, u * 3.4f, tone(medalColor, a));
		pen.dot(batch, x + pad + u * 1.7f, y - u * 1.1f, u * 2.2f, tone(PANEL, 0.35f * a));
		pen.dot(batch, x + pad + u * 1.7f, y - u * 1.1f, u * 1.3f, tone(medalColor, a));
		text(batch, small, data.rankName, x + pad + u * 4.6f, y, Align.left, medalColor, a);
		text(batch, small, data.footer, x + w - pad, y, Align.right, MUTED, a);

		// (the buttons along the bottom are the dialog's, see GameOverDialog)

		batch.setPackedColor(oldColor);
	}

	private Color tone(Color base, float alpha) {
		return c.set(base.r, base.g, base.b, alpha);
	}

	/** One line of text whose cap top is at {@code top}, aligned on {@code x}. */
	private void text(Batch batch, BitmapFont font, String value, float x, float top, int align, Color color,
			float alpha) {
		font.setColor(color.r, color.g, color.b, alpha);
		glyphs.setText(font, value);
		final float left = align == Align.center ? x - glyphs.width * 0.5f
				: align == Align.right ? x - glyphs.width : x;
		font.draw(batch, glyphs, left, top);
		font.setColor(Color.WHITE);
	}
}
