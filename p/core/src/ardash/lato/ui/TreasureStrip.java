package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.meta.Treasures;

/**
 * The treasure report at the bottom of the screen, over the snow where nothing happens: the letters of the
 * set being collected, or a gem, key or chest with what it brought. It rises, waits and sinks away.
 */
public class TreasureStrip extends Actor {

	private static final float LIFE = 2.8f, MOVE = 0.3f;

	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color();
	private float centerX, baseY, unit;
	private float age = LIFE;
	private int type, set, have, fresh = -1;
	private String title = "", detail = "";

	public TreasureStrip() {
		setTouchable(Touchable.disabled);
	}

	public void layout(float x, float y, float screenHeight) {
		centerX = x;
		baseY = y;
		unit = screenHeight / 100f;
	}

	/** Where flying treasures should head. */
	public float targetX() {
		return centerX;
	}

	public float targetY() {
		return baseY;
	}

	/** A gem, key or chest. */
	public void show(int treasure, String headline, String more) {
		type = treasure;
		title = headline.toUpperCase();
		detail = more.toUpperCase();
		age = 0f;
	}

	/** The letters of a set: {@code owned} has one bit per position, {@code newest} was just found. */
	public void showLetters(int letterSet, int owned, int newest, String headline, String more) {
		set = letterSet;
		have = owned;
		fresh = newest;
		show(Treasures.LETTER, headline, more);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (age < LIFE)
			age += delta;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (age >= LIFE)
			return;
		final float old = batch.getPackedColor();
		final float in = MathUtils.clamp(age / MOVE, 0f, 1f);
		final float out = MathUtils.clamp((age - (LIFE - MOVE)) / MOVE, 0f, 1f);
		final float a = parentAlpha * in * (1f - out);
		final float y = baseY - unit * 8f * (1f - Interpolation.swingOut.apply(in)) - unit * 4f * out;

		final float tile = unit * 7f, titleH = unit * 2.6f, detailH = unit * 2.2f;
		final String word = type == Treasures.LETTER ? Treasures.SETS[set] : null;
		final float icons = word == null ? tile * 1.2f : word.length() * tile * 0.82f;
		final float words = Math.max(pen.width(title, titleH), pen.width(detail, detailH));
		final float width = Math.max(icons + (word == null ? words + unit * 2f : 0f), words) + unit * 6f;
		final float height = word == null ? tile * 1.35f : tile + titleH + detailH + unit * 3.5f;
		final Color tint = TreasureArt.tint(type);

		pen.roundRect(batch, centerX - width * 0.5f, y - height * 0.5f, width, height, unit * 2f,
				c.set(0.05f, 0.09f, 0.18f, 0.72f * a));
		pen.line(batch, centerX - width * 0.5f + unit * 2f, y + height * 0.5f, centerX + width * 0.5f - unit * 2f,
				y + height * 0.5f, unit * 0.4f, c.set(tint.r, tint.g, tint.b, a));

		if (word != null) {
			text(batch, title, centerX - pen.width(title, titleH) * 0.5f, y + height * 0.5f - titleH - unit, titleH,
					c.set(tint.r, tint.g, tint.b, a));
			final float rowY = y - height * 0.5f + detailH + unit * 1.8f;
			float x = centerX - icons * 0.5f;
			for (int i = 0; i < word.length(); i++) {
				final boolean got = (have & 1 << i) != 0;
				final float pop = i == fresh ? 1f + 0.25f * Math.max(0f, MathUtils.sin(age * 9f)) : 1f;
				final float size = tile * pop, cx = x + tile * 0.41f, cy = rowY + tile * 0.5f;
				final float shade = got ? 1f : 0.35f;
				batch.setColor(shade, shade, shade, got ? a : 0.6f * a);
				batch.draw(TreasureArt.letter(word.charAt(i)), cx - size * 0.5f, cy - size * 0.5f, size, size);
				x += tile * 0.82f;
			}
			text(batch, detail, centerX - pen.width(detail, detailH) * 0.5f, y - height * 0.5f + unit * 0.9f, detailH,
					c.set(1f, 1f, 1f, a));
		} else {
			final float left = centerX - width * 0.5f + unit * 2f;
			final TextureRegion icon = TreasureArt.region(type);
			batch.setColor(1f, 1f, 1f, a);
			batch.draw(icon, left, y - tile * 0.6f, tile * 1.2f, tile * 1.2f);
			final float tx = left + tile * 1.2f + unit;
			text(batch, title, tx, y + unit * 0.4f, titleH, c.set(tint.r, tint.g, tint.b, a));
			text(batch, detail, tx, y - detailH - unit * 0.6f, detailH, c.set(1f, 1f, 1f, a));
		}
		batch.setPackedColor(old);
	}

	private void text(Batch batch, String text, float x, float y, float h, Color color) {
		pen.text(batch, text, x, y, h, h * 0.17f, color);
	}
}
