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

	// (U3) one shared palette (Theme) instead of a per-card copy
	private static final Color PANEL = Theme.NIGHT;
	private static final Color WHITE = Theme.WHITE;
	private static final Color MUTED = Theme.MUTED;
	private static final Color ICE = Theme.ICE;
	private static final Color GOLD = Theme.GOLD;
	private static final Color GREEN = Theme.GREEN;

	/** Everything the card shows. */
	public static class Data {
		public String runLine;
		public String title, cause, bestLine, rankName, footer, missionsTitle;
		public String nextGoal;  // M8: next incomplete goal hint
		public String bankLine;  // N6: coins banked this run
		public String whatsNew;  // O4: shown once after update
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

		// (U2) the sections cascade in — each fades and rises a touch into place, one after another,
		// so the end-of-run reads like a little celebration. End state is unchanged; respects reduce-motion.
		final boolean rm = ardash.lato.Settings.isReduceMotion();
		final float sl = u * 2.2f;
		float e;

		float y = top - u * 4f;
		e = rm ? 1f : ease(0);
		text(batch, big, data.title, cx, y - (1f - e) * sl, Align.center, WHITE, a * e);
		y -= u * 6.6f;
		e = rm ? 1f : ease(1);
		text(batch, small, data.cause, cx, y - (1f - e) * sl, Align.center, MUTED, a * e);

		// hero distance, counting up, in the lettering of the ride display
		e = rm ? 1f : ease(2);
		final int shown = Math.round(data.distance * Interpolation.pow2Out.apply(Math.min(1f, t / 0.9f)));
		number.setLength(0);
		number.append(shown);
		final float h = u * 11f, uh = u * 3.4f;
		final float numberWidth = pen.width(number, h) + u * 1.4f + pen.width("M", uh);
		final float nx = cx - numberWidth * 0.5f, nyBase = y - u * 5f - h, ny = nyBase - (1f - e) * sl;
		pen.glow(batch, cx, ny + h * 0.5f, numberWidth * 1.9f, h * 2.1f, tone(data.newBest ? GOLD : ICE, 0.16f * a * e));
		pen.text(batch, number, nx, ny, h, h * 0.13f, tone(WHITE, a * e),
				c.cpy().set(data.newBest ? GOLD : ICE).mul(1f, 1f, 1f, a * e));
		pen.text(batch, "M", nx + pen.width(number, h) + u * 1.4f, ny, uh, uh * 0.17f, tone(MUTED, a * e));

		y = nyBase - u * 2.4f;
		final float pulse = 0.75f + 0.25f * MathUtils.sin(t * 5f);
		text(batch, small, data.bestLine, cx, y - (1f - e) * sl, Align.center, data.newBest ? GOLD : MUTED,
				(data.newBest ? a * pulse : a) * e);

		// statistics
		y -= u * 5.5f;
		final int n = data.statValues.length;
		final float inner = w - 2f * pad;
		final float tileGap = u * 1.4f;
		final float tile = (inner - tileGap * (n - 1)) / n;
		for (int i = 0; i < n; i++) {
			final float te = rm ? 1f : easeAt(0.30f + i * 0.05f);
			final float ty = y - (1f - te) * sl;
			final float tx = x + pad + i * (tile + tileGap);
			pen.roundRect(batch, tx, ty - u * 11.5f, tile, u * 11.5f, u * 2f, tone(WHITE, 0.07f * a * te));
			text(batch, big, data.statValues[i], tx + tile * 0.5f, ty - u * 1.8f, Align.center, WHITE, a * te);
			text(batch, small, data.statLabels[i], tx + tile * 0.5f, ty - u * 7.8f, Align.center, MUTED, a * te);
		}
		y -= u * 14f;
		e = rm ? 1f : ease(4);
		text(batch, small, data.runLine, cx, y - (1f - e) * sl, Align.center, WHITE, a * e);
		y -= u * 4.6f;

		// daily missions
		e = rm ? 1f : ease(5);
		text(batch, small, data.missionsTitle, x + pad, y - (1f - e) * sl, Align.left, ICE, a * e);
		y -= u * 4.6f;
		for (int i = 0; i < data.missionTexts.length; i++) {
			final float me = rm ? 1f : easeAt(0.60f + i * 0.06f);
			final float my = y - (1f - me) * sl;
			final boolean done = data.missionDone[i] >= 1f;
			text(batch, small, data.missionTexts[i], x + pad, my, Align.left, WHITE, a * me);
			text(batch, small, data.missionCounts[i], x + w - pad, my, Align.right, done ? GREEN : MUTED, a * me);
			final float barY = my - u * 4.1f;
			pen.roundRect(batch, x + pad, barY, inner, u * 0.7f, u * 0.35f, tone(WHITE, 0.12f * a * me));
			if (data.missionDone[i] > 0f)
				pen.roundRect(batch, x + pad, barY, Math.max(u * 0.7f, inner * data.missionDone[i]), u * 0.7f,
						u * 0.35f, tone(done ? GREEN : ICE, a * me));
			y -= u * 6f;
		}

		// rank medal and totals
		y -= u * 1.6f;
		e = rm ? 1f : ease(6);
		final float ry = y - (1f - e) * sl;
		final Color medal = data.grade >= 3 ? GOLD
				: data.grade == 2 ? c.cpy().set(0.80f, 0.86f, 0.94f, 1f) : c.cpy().set(0.86f, 0.58f, 0.36f, 1f);
		final Color medalColor = new Color(medal);
		pen.dot(batch, x + pad + u * 1.7f, ry - u * 1.1f, u * 3.4f, tone(medalColor, a * e));
		pen.dot(batch, x + pad + u * 1.7f, ry - u * 1.1f, u * 2.2f, tone(PANEL, 0.35f * a * e));
		pen.dot(batch, x + pad + u * 1.7f, ry - u * 1.1f, u * 1.3f, tone(medalColor, a * e));
		text(batch, small, data.rankName, x + pad + u * 4.6f, ry, Align.left, medalColor, a * e);
		text(batch, small, data.footer, x + w - pad, ry, Align.right, MUTED, a * e);

		// O4: "What's new" banner — shown only once after update
		if (data.whatsNew != null) {
			text(batch, small, data.whatsNew, cx, ry + u * 10.5f, Align.center, GOLD, a * ease(8));
		}
		// M8: next goal hint — just above the footer row
		if (data.nextGoal != null) {
			text(batch, small, data.nextGoal, cx, ry + u * 4.5f, Align.center, GREEN, a * ease(7));
		}
		// N6: coins banked line
		if (data.bankLine != null) {
			text(batch, small, data.bankLine, cx, ry + u * 7.5f, Align.center, ICE, a * ease(7));
		}

		// (the buttons along the bottom are the dialog's, see GameOverDialog)

		batch.setPackedColor(oldColor);
	}

	/** (U2) staggered entrance: section {@code step} eases 0→1 starting a little after the one before. */
	private float ease(int step) {
		return easeAt(0.1f + step * 0.1f);
	}

	private float easeAt(float start) {
		return Interpolation.pow3Out.apply(MathUtils.clamp((t - start) / 0.35f, 0f, 1f));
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
