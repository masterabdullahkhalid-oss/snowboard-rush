package ardash.lato.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/**
 * Painting little pictures in code. Coordinates are percent of the picture, x from the left and y up from the
 * foot; the pictures are painted large and smoothed down by their mip maps.
 */
public final class Brush {

	private final Pixmap p;
	private final float k;

	private final int below;

	public Brush(int size) {
		this(size, size, 0);
	}

	/** A picture that also reaches {@code below} pixels under its foot (negative y). */
	public Brush(int width, int height, int below) {
		this.below = below;
		p = new Pixmap(width, height, Pixmap.Format.RGBA8888);
		p.setColor(0f, 0f, 0f, 0f);
		p.fill();
		k = width / 100f;
	}

	public Texture finish() {
		final Texture t = new Texture(p, true);
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		p.dispose();
		return t;
	}

	private int x(float v) {
		return Math.round(v * k);
	}

	private int y(float v) {
		return Math.round(p.getHeight() - below - v * k);
	}

	/** A colour as 0xRRGGBB. */
	public Brush ink(int rgb) {
		return ink(rgb, 1f);
	}

	public Brush ink(int rgb, float alpha) {
		p.setColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, alpha);
		return this;
	}

	public Brush rect(float left, float foot, float w, float h) {
		p.fillRectangle(x(left), y(foot + h), Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)));
		return this;
	}

	public Brush dot(float cx, float cy, float r) {
		p.fillCircle(x(cx), y(cy), Math.max(1, Math.round(r * k)));
		return this;
	}

	public Brush tri(float x1, float y1, float x2, float y2, float x3, float y3) {
		p.fillTriangle(x(x1), y(y1), x(x2), y(y2), x(x3), y(y3));
		return this;
	}

	/** A filled shape of four corners, in order. */
	public Brush quad(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4) {
		tri(x1, y1, x2, y2, x3, y3);
		return tri(x1, y1, x3, y3, x4, y4);
	}

	/** A round-ended stroke that may taper from radius {@code r1} to {@code r2}. */
	public Brush limb(float x1, float y1, float x2, float y2, float r1, float r2) {
		final float len = (float) Math.hypot(x2 - x1, y2 - y1);
		final int steps = Math.max(2, (int) (len / Math.max(0.35f, Math.min(r1, r2) * 0.4f)));
		for (int i = 0; i <= steps; i++) {
			final float t = i / (float) steps;
			dot(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, r1 + (r2 - r1) * t);
		}
		return this;
	}

	/** A filled ellipse. */
	public Brush oval(float cx, float cy, float rx, float ry) {
		for (float row = -ry; row <= ry; row += 1f / k) {
			final float half = rx * (float) Math.sqrt(Math.max(0f, 1f - row * row / (ry * ry)));
			rect(cx - half, cy + row, half * 2f, 1f / k);
		}
		return this;
	}
}
