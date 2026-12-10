package ardash.lato.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.Settings;
import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;

/**
 * A full-screen menu page: night backdrop, heading, wallet, a close button, optional tabs and a line of news
 * at the bottom. The content is drawn by the subclass, which registers what can be tapped as it draws, so
 * what is seen and what reacts cannot drift apart.
 */
public abstract class Panel extends Actor {

	/** What the screen around the pages does. */
	public interface Host {
		/** Something was bought or put on: the rider must show it. */
		void lookChanged();

		/** This page was closed. */
		void closed(Panel panel);

		/** Leave the menu and start a run. */
		void ride();

		/** A tap sound; {@code good} is false for "not enough". */
		void click(boolean good);
	}

	/** Who rides across the menu's backdrop: the player's own rider, set by the game screen. */
	public interface Mascot {
		TextureRegion pose();
	}

	public static Mascot mascot;
	/** The backdrop's own clock, running on from page to page; it stands still under reduce-motion. */
	private static float scene;

	protected static final Color NIGHT = new Color(0.04f, 0.07f, 0.15f, 1f), CARD = new Color(0.12f, 0.18f, 0.32f, 1f),
			ICE = new Color(0.45f, 0.86f, 1f, 1f), GOLD = new Color(1f, 0.82f, 0.28f, 1f),
			GREEN = new Color(0.36f, 0.88f, 0.56f, 1f), GEM = new Color(0.31f, 0.94f, 0.75f, 1f),
			STAR = new Color(0.62f, 0.80f, 1f, 1f), WHITE = new Color(1f, 1f, 1f, 1f),
			VIOLET_RIM = new Color(0.66f, 0.52f, 1f, 1f);

	protected static final Color SHADE = new Color(0f, 0.01f, 0.05f, 1f),
			CARD_TOP = new Color(0.20f, 0.30f, 0.53f, 1f), CARD_FOOT = new Color(0.08f, 0.12f, 0.27f, 1f),
			LIGHT_ICE = new Color(0.78f, 0.95f, 1f, 1f), DEEP_ICE = new Color(0.30f, 0.70f, 0.98f, 1f);
	private static final Color SKY_TOP = new Color(0.035f, 0.045f, 0.14f, 1f),
			SKY_MIDDLE = new Color(0.085f, 0.14f, 0.33f, 1f), SKY_FOOT = new Color(0.13f, 0.34f, 0.46f, 1f),
			AURORA = new Color(0.20f, 0.95f, 0.72f, 1f), VIOLET = new Color(0.62f, 0.38f, 1f, 1f),
			FAR = new Color(0.10f, 0.19f, 0.37f, 1f), FAR_LIT = new Color(0.16f, 0.30f, 0.52f, 1f),
			NEAR = new Color(0.050f, 0.095f, 0.22f, 1f), NEAR_LIT = new Color(0.095f, 0.18f, 0.35f, 1f),
			PINE_FAR = new Color(0.045f, 0.115f, 0.21f, 1f), PINE = new Color(0.018f, 0.050f, 0.11f, 1f),
			SNOW = new Color(0.80f, 0.90f, 1f, 1f), SNOW_TOP = new Color(0.50f, 0.66f, 0.92f, 1f),
			SNOW_FOOT = new Color(0.10f, 0.19f, 0.40f, 1f), MOON = new Color(0.94f, 0.97f, 1f, 1f);

	protected final StrokePen pen = StrokePen.get();
	private final Color ledge = new Color(), lit = new Color();
	protected final Host host;
	private final Wallet wallet;
	private final Color c = new Color(), c2 = new Color(), g1 = new Color(), g2 = new Color();
	private final Matrix4 still = new Matrix4(), moved = new Matrix4();

	private final List<Rectangle> areas = new ArrayList<Rectangle>();
	private final List<Runnable> actions = new ArrayList<Runnable>();
	private int used;

	/** One percent of the screen height (less on narrow screens). */
	protected float u = 10f;
	protected float time, alpha;
	private float open, noteAge = 9f;
	private String note = "";
	private int tab;

	protected Panel(Host host, Wallet wallet) {
		this.host = host;
		this.wallet = wallet;
		setVisible(false);
		setTouchable(Touchable.enabled);
		addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				tap(x, y);
				return true; // nothing behind the page reacts
			}
		});
	}

	public abstract String title();

	/** Names of the tabs, or null for a page without tabs. */
	protected String[] tabs() {
		return null;
	}

	protected final int tab() {
		return tab;
	}

	/** Draw the page below the heading (and tabs). */
	protected abstract void content(Batch batch);

	/** The line shown at the bottom when there is no news. */
	protected String hint() {
		return "";
	}

	public void open() {
		open = 0f;
		noteAge = 9f;
		areas.clear();
		actions.clear();
		used = 0;
		setVisible(true);
		toFront();
	}

	public void close() {
		if (!isVisible())
			return;
		setVisible(false);
		host.closed(this);
	}

	public void layout(float width, float height) {
		setBounds(0f, 0f, width, height);
		u = Math.min(height / 100f, width / 150f);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		open = Math.min(1f, open + delta * 5f);
		time += delta;
		if (!Settings.isReduceMotion())
			scene += delta;
		noteAge += delta;
	}

	private void tap(float x, float y) {
		for (int i = used - 1; i >= 0; i--)
			if (areas.get(i).contains(x, y)) {
				actions.get(i).run();
				return;
			}
	}

	/** Make a rectangle react to a tap, until the next frame is drawn. */
	protected final void area(float x, float y, float w, float h, Runnable action) {
		if (used == areas.size()) {
			areas.add(new Rectangle());
			actions.add(action);
		}
		areas.get(used).set(x, y, w, h);
		actions.set(used, action);
		used++;
	}

	protected final void say(String text) {
		note = text;
		noteAge = 0f;
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		used = 0;
		alpha = open * parentAlpha;
		final float old = batch.getPackedColor();
		final float w = getWidth(), h = getHeight();
		scenery(batch, w, h);
		heading(batch, title(), w * 0.5f, h - 10.5f * u);
		purse(batch);

		final float side = 8f * u, cx = w - 7f * u, cy = h - 7f * u, k = side * 0.2f;
		pen.dot(batch, cx, cy - 0.5f * u, side + u, tint(SHADE, 0.35f));
		pen.dot(batch, cx, cy, side, tint(ICE, 0.55f));
		pen.dot(batch, cx, cy, side - 0.7f * u, tint(CARD, 1f));
		pen.line(batch, cx - k, cy - k, cx + k, cy + k, u * 0.8f, tint(WHITE, 1f));
		pen.line(batch, cx - k, cy + k, cx + k, cy - k, u * 0.8f, tint(WHITE, 1f));
		area(cx - side * 0.7f, cy - side * 0.7f, side * 1.4f, side * 1.4f, new Runnable() {
			public void run() {
				host.click(true);
				close();
			}
		});

		final String[] names = tabs();
		if (names != null) {
			final float tabW = 26f * u, whole = names.length * tabW + (names.length - 1) * u;
			final float left = w * 0.5f - whole * 0.5f, y = h - 23f * u;
			glass(batch, left - u, y - u, whole + 2f * u, 9.4f * u);
			for (int i = 0; i < names.length; i++) {
				final float x = left + i * (tabW + u);
				final boolean on = i == tab;
				if (on) {
					pen.glow(batch, x + tabW * 0.5f, y + 3.7f * u, tabW * 1.4f, 14f * u, tint(ICE, 0.22f));
					gradient(batch, x, y, tabW, 7.4f * u, 3.7f * u, LIGHT_ICE, DEEP_ICE, 1f);
				}
				centred(batch, names[i], x + tabW * 0.5f, y + 2.3f * u, 2.9f * u,
						on ? tint(NIGHT, 1f) : tint(WHITE, 0.75f));
				final int which = i;
				area(x, y, tabW, 7.4f * u, new Runnable() {
					public void run() {
						tab = which;
						noteAge = 9f;
						open = 0f; // the new page rises in
						host.click(true);
					}
				});
			}
		}

		// the page itself rises into place
		still.set(batch.getTransformMatrix());
		final float ease = 1f - (1f - open) * (1f - open) * (1f - open);
		batch.setTransformMatrix(moved.set(still).translate(0f, -(1f - ease) * 7f * u, 0f));
		content(batch);
		batch.setTransformMatrix(still);

		final boolean news = noteAge < 2.5f;
		final String line = news ? note : hint();
		if (line.length() > 0) {
			final float size = news ? 3f * u : 2.3f * u, a2 = news ? MathUtils.clamp(2.5f - noteAge, 0f, 1f) : 1f;
			final float lw = pen.width(line, size) + 8f * u, lh = size + 3.4f * u, ly = 3.6f * u;
			pen.roundRect(batch, w * 0.5f - lw * 0.5f, ly, lw, lh, lh * 0.5f, tint(SHADE, 0.42f * a2));
			centred(batch, line, w * 0.5f, ly + (lh - size) * 0.5f, size,
					news ? tint(GOLD, a2) : tint(WHITE, 0.7f));
		}
		batch.setPackedColor(old);
	}

	/** A winter night: moon, stars, curtains of aurora, snow peaks, a pine forest and falling snow. */
	private void scenery(Batch batch, float w, float h) {
		pen.panel(batch, 0f, h * 0.42f, w, h * 0.58f, 0f, tint(SKY_TOP, 0.99f), tint(SKY_MIDDLE, 0.99f));
		pen.panel(batch, 0f, 0f, w, h * 0.42f, 0f, tint(SKY_MIDDLE, 0.99f), tint(SKY_FOOT, 0.99f));
		for (int i = 0; i < 60; i++) {
			final float x = part(i * 0.618f) * w, y = h * (0.42f + 0.58f * part(i * 0.371f));
			final float a = 0.35f + 0.35f * MathUtils.sin(scene * 1.7f + i);
			pen.dot(batch, x, y, u * (0.25f + 0.45f * part(i * 0.17f)), tint(WHITE, a));
			if (i % 11 == 0) { // a few stars sparkle
				pen.line(batch, x - 1.2f * u, y, x + 1.2f * u, y, 0.18f * u, tint(WHITE, a * 0.7f));
				pen.line(batch, x, y - 1.2f * u, x, y + 1.2f * u, 0.18f * u, tint(WHITE, a * 0.7f));
			}
		}
		final float mx = w * 0.115f, my = h * 0.72f;
		pen.glow(batch, mx, my, 52f * u, 52f * u, tint(LIGHT_ICE, 0.28f));
		pen.dot(batch, mx, my, 13f * u, tint(MOON, 0.95f));
		pen.dot(batch, mx - 2.6f * u, my + 2f * u, 2.8f * u, tint(DEEP_ICE, 0.16f));
		pen.dot(batch, mx + 2.2f * u, my - 1.6f * u, 3.8f * u, tint(DEEP_ICE, 0.13f));
		pen.dot(batch, mx - 1f * u, my - 3.4f * u, 1.8f * u, tint(DEEP_ICE, 0.16f));

		shootingStar(batch, w, h);
		curtain(batch, w, h, 0.76f, 0.20f, 0f, AURORA, 0.20f);
		curtain(batch, w, h, 0.66f, 0.14f, 2.3f, ICE, 0.12f);
		curtain(batch, w, h, 0.84f, 0.13f, 4.1f, VIOLET, 0.22f);

		range(batch, w, h * 0.17f, h * 0.23f, 6, 0.33f, FAR_LIT, FAR);
		pen.glow(batch, w * 0.5f, h * 0.19f, w * 1.4f, h * 0.20f, tint(ICE, 0.12f)); // mist between the ranges
		chairlift(batch, w, h);
		range(batch, w, h * 0.07f, h * 0.20f, 5, 0.81f, NEAR_LIT, NEAR);

		// the forest, thicker towards the sides so the middle stays calm
		for (int i = 0; i < 30; i++) {
			final float at = i / 29f, side = Math.abs(at - 0.5f) * 2f;
			final float x = at * w + (part(i * 0.73f) - 0.5f) * 5f * u;
			pine(batch, x, h * 0.045f, (5f + 11f * side * side + 4f * part(i * 0.41f)) * u, PINE_FAR);
		}
		pen.glow(batch, w * 0.5f, h * 0.05f, w * 1.4f, h * 0.18f, tint(ICE, 0.16f));
		for (int i = 0; i < 12; i++) {
			final float x = i < 6 ? i * 3.6f * u : w - (i - 6) * 3.6f * u;
			pine(batch, x, -u, (21f - 2.4f * (i % 6) + 5f * part(i * 0.57f)) * u, PINE);
		}

		birds(batch, w, h);
		slope(batch, w, h);
		for (int i = 0; i < 56; i++) {
			final float fall = part(i * 0.443f - scene * (0.025f + 0.035f * part(i * 0.29f)));
			final float x = part(i * 0.618f + 0.013f * MathUtils.sin(scene * 0.7f + i)) * w;
			pen.dot(batch, x, fall * h, u * (0.35f + 0.75f * part(i * 0.53f)), tint(WHITE, 0.34f));
		}
		// darker edges draw the eye to the middle
		pen.panel(batch, 0f, h * 0.82f, w, h * 0.18f, 0f, tint(SHADE, 0.42f), tint(SHADE, 0f));
	}

	private void shootingStar(Batch batch, float w, float h) {
		final float at = part(scene / 6.5f) * 6.5f;
		if (at > 0.8f)
			return;
		final int which = (int) (scene / 6.5f);
		final float t = at / 0.8f, x = w * (0.2f + 0.7f * part(which * 0.618f)) - t * 38f * u,
				y = h * (0.94f - 0.1f * part(which * 0.37f)) - t * 14f * u, glow = MathUtils.sin(t * MathUtils.PI);
		pen.slice(batch, x, y, x + 13f * u, y + 4.8f * u, -0.1f * u, 0.28f * u, 0f, 0f, tint(WHITE, 0.9f * glow),
				tint(WHITE, 0f));
		pen.dot(batch, x, y, 0.9f * u, tint(WHITE, glow));
	}

	/** Chairs going up and down the valley on their cable. */
	private void chairlift(Batch batch, float w, float h) {
		final float low = h * 0.25f, high = h * 0.47f;
		for (int k = 1; k <= 3; k++) { // pylons
			final float at = k * 0.25f, x = w * at, y = cable(at, low, high);
			pen.line(batch, x, h * 0.10f, x, y + u, 0.7f * u, tint(NEAR_LIT, 1f));
			pen.line(batch, x - 2.4f * u, y + u, x + 2.4f * u, y + u, 0.6f * u, tint(NEAR_LIT, 1f));
		}
		for (int i = 0; i < 24; i++) {
			final float a = i / 24f, b = (i + 1) / 24f;
			pen.line(batch, w * a, cable(a, low, high), w * b, cable(b, low, high), 0.22f * u, tint(ICE, 0.45f));
		}
		for (int i = 0; i < 9; i++) {
			final float at = part(i / 9f + scene * 0.018f), x = w * at, y = cable(at, low, high);
			final float swing = MathUtils.sin(scene * 2f + i * 2f) * 0.35f * u;
			pen.line(batch, x, y, x + swing, y - 3f * u, 0.25f * u, tint(ICE, 0.6f));
			pen.roundRect(batch, x + swing - 1.5f * u, y - 4.6f * u, 3f * u, 1.8f * u, 0.5f * u,
					tint(i % 3 == 0 ? GOLD : i % 3 == 1 ? ICE : GEM, 0.85f));
		}
	}

	private float cable(float at, float low, float high) {
		final float span = at * 4f - MathUtils.floor(at * 4f);
		return low + (high - low) * at - MathUtils.sin(span * MathUtils.PI) * 1.8f * u;
	}

	private void birds(Batch batch, float w, float h) {
		final float lead = part(scene * 0.030f) * 1.4f - 0.2f;
		for (int i = 0; i < 6; i++) {
			final float x = w * lead - i * 4.2f * u,
					y = h * 0.79f - (i % 2 == 0 ? i : -i) * 1.1f * u + MathUtils.sin(scene * 1.3f + i) * u;
			final float flap = MathUtils.sin(scene * 7f + i * 1.7f) * 0.8f * u;
			pen.line(batch, x - 1.3f * u, y + flap, x, y, 0.35f * u, tint(LIGHT_ICE, 0.65f));
			pen.line(batch, x, y, x + 1.3f * u, y + flap, 0.35f * u, tint(LIGHT_ICE, 0.65f));
		}
	}

	private float ground(float at, float h) {
		return h * (0.105f - 0.060f * at + 0.012f * MathUtils.sin(at * 11f));
	}

	/** A snow slope along the foot of the page with the rider carving across it, flipping off the bumps. */
	private void slope(Batch batch, float w, float h) {
		for (int i = 0; i < 30; i++) {
			final float a = i / 30f, b = (i + 1) / 30f;
			pen.ground(batch, w * a, ground(a, h), w * b, ground(b, h), h * 0.12f, tint(SNOW_TOP, 0.95f),
					tint(SNOW_FOOT, 0.95f));
			pen.line(batch, w * a, ground(a, h), w * b, ground(b, h), 0.55f * u, tint(SNOW, 0.85f));
		}
		if (mascot == null)
			return;
		final float run = part(scene / 8f) * 1.3f - 0.15f, size = 13f * u;
		for (int i = 1; i <= 16; i++) { // the spray behind the board
			final float at = run - i * 0.008f;
			if (jump(at) > u)
				continue;
			final float rise = part(i * 0.37f + scene * 3f);
			pen.dot(batch, w * at, ground(at, h) + rise * i * 0.18f * u, (2.1f - i * 0.1f) * u,
					tint(WHITE, 0.55f * (1f - i / 17f)));
		}
		final float lift = jump(run);
		final float tilt = lift > 0f ? 360f * flight(run)
				: MathUtils.atan2(ground(run + 0.01f, h) - ground(run, h), w * 0.01f) * MathUtils.radiansToDegrees;
		final float x = w * run - size * 0.5f, y = ground(run, h) + lift - size * 0.10f;
		batch.setColor(1f, 1f, 1f, alpha);
		batch.draw(mascot.pose(), x, y, size * 0.5f, lift > 0f ? size * 0.45f : size * 0.10f, size, size, 1f, 1f,
				tilt);
	}

	/** How far through a jump the rider is (0..1), or -1 on the ground. */
	private static float flight(float at) {
		if (at > 0.22f && at < 0.36f)
			return (at - 0.22f) / 0.14f;
		if (at > 0.68f && at < 0.80f)
			return (at - 0.68f) / 0.12f;
		return -1f;
	}

	private float jump(float at) {
		final float t = flight(at);
		return t < 0f ? 0f : MathUtils.sin(t * MathUtils.PI) * 14f * u;
	}

	private static float part(float v) {
		return v - MathUtils.floor(v);
	}

	/** One hanging ribbon of northern light, slowly folding. */
	private void curtain(Batch batch, float w, float h, float base, float depth, float phase, Color color,
			float strength) {
		final int pieces = 40;
		float px = 0f, py = fold(0f, h, base, phase);
		for (int i = 1; i <= pieces; i++) {
			final float at = i / (float) pieces;
			final float x = w * at, y = fold(at, h, base, phase);
			final float ray = strength
					* (0.55f + 0.45f * MathUtils.sin(i * 0.9f + time * 0.8f + phase) * MathUtils.sin(i * 0.31f + phase))
					* MathUtils.sin(MathUtils.PI * (at * 0.9f + 0.05f));
			pen.ground(batch, px, py, x, y, h * depth, tint(color, ray), tint(color, 0f));
			pen.ground(batch, px, py, x, y, -h * 0.035f, tint(color, ray), tint(color, 0f));
			px = x;
			py = y;
		}
	}

	private float fold(float at, float h, float base, float phase) {
		return h * (base + 0.055f * MathUtils.sin(at * 7f + time * 0.35f + phase)
				+ 0.03f * MathUtils.sin(at * 17f - time * 0.22f + phase * 2f));
	}

	private void range(Batch batch, float w, float base, float height, int peaks, float seed, Color lit, Color dark) {
		pen.panel(batch, 0f, 0f, w, base + 1f, 0f, tint(dark, 1f), tint(dark, 1f));
		final float span = w / (peaks - 1);
		for (int i = 0; i < peaks; i++) {
			final float x = i * span + (part(seed + i * 0.37f) - 0.5f) * span * 0.5f;
			final float top = base + height * (0.55f + 0.45f * part(seed * 3f + i * 0.61f));
			final float half = span * 0.78f, ridge = x + half * 0.16f;
			pen.triangle(batch, x - half, base, x, top, ridge, base, tint(lit, 1f));
			pen.triangle(batch, ridge, base, x, top, x + half, base, tint(dark, 1f));
			// snow on the summit, ragged along its foot
			final float cap = 0.30f, drop = (top - base) * cap, foot = top - drop;
			pen.triangle(batch, x - half * cap, foot, x, top, x + half * cap * 0.16f, foot + drop * 0.30f,
					tint(SNOW, 0.62f));
			pen.triangle(batch, x + half * cap * 0.16f, foot + drop * 0.30f, x, top, x + half * cap, foot,
					tint(SNOW, 0.30f));
			pen.triangle(batch, x - half * cap, foot, x - half * cap * 0.45f, foot - drop * 0.28f,
					x - half * cap * 0.2f, foot + drop * 0.2f, tint(SNOW, 0.55f));
		}
	}

	private void pine(Batch batch, float x, float ground, float height, Color color) {
		for (int k = 0; k < 3; k++) {
			final float foot = ground + height * 0.26f * k, half = height * (0.30f - 0.065f * k);
			pen.triangle(batch, x - half, foot, x, foot + height * 0.48f, x + half, foot, tint(color, 1f));
			pen.line(batch, x - half * 0.55f, foot + height * 0.215f, x, foot + height * 0.48f, height * 0.018f,
					tint(SNOW, 0.28f));
		}
	}

	/** A page heading in snow-to-ice lettering with a light behind it and a rule under it. */
	private void heading(Batch batch, String name, float cx, float y) {
		final float size = 5.8f * u, nw = pen.width(name, size);
		pen.glow(batch, cx, y + size * 0.5f, nw * 2.1f, size * 3.6f, tint(ICE, 0.17f));
		pen.text(batch, name, cx - nw * 0.5f + 0.35f * u, y - 0.45f * u, size, size * 0.18f, tint(SHADE, 0.55f));
		pen.text(batch, name, cx - nw * 0.5f, y, size, size * 0.18f, tint(WHITE, 1f), tint(LIGHT_ICE, 1f));
		final float ry = y - 2.1f * u, half = nw * 0.5f + 5f * u;
		pen.line(batch, cx - half, ry, cx - 2.2f * u, ry, 0.35f * u, tint(ICE, 0.55f));
		pen.line(batch, cx + 2.2f * u, ry, cx + half, ry, 0.35f * u, tint(ICE, 0.55f));
		final float d = 0.95f * u;
		pen.triangle(batch, cx - d, ry, cx, ry + d, cx + d, ry, tint(GOLD, 1f));
		pen.triangle(batch, cx - d, ry, cx, ry - d, cx + d, ry, tint(GOLD, 1f));
	}

	private void purse(Batch batch) {
		final float y = getHeight() - 9.5f * u, size = 5f * u;
		float x = 3f * u;
		x = amount(batch, CoinArt.region(0), String.valueOf(wallet.coins()), x, y, size);
		x = amount(batch, TreasureArt.region(Treasures.GEM), String.valueOf(wallet.gems()), x, y, size);
		x = amount(batch, null, String.valueOf(wallet.stars()), x, y, size);
	}

	/** One currency in its own glass pill; a null icon is the star. */
	private float amount(Batch batch, TextureRegion icon, String value, float x, float y, float size) {
		final float wide = size + pen.width(value, 3f * u) + 3.4f * u;
		glass(batch, x, y - 0.7f * u, wide, size + 1.4f * u);
		if (icon != null)
			picture(batch, icon, x + 0.8f * u, y, size, 1f);
		else
			star(batch, x + 0.8f * u + size * 0.5f, y + size * 0.5f, size * 0.44f, tint(GOLD, 1f));
		text(batch, value, x + size + 1.5f * u, y + 1.1f * u, 3f * u, tint(WHITE, 1f));
		return x + wide + 1.4f * u;
	}

	// ---- drawing helpers ----

	/** {@code color} at the page's opacity times {@code a}; valid until two more calls. */
	private boolean flip;

	protected final Color tint(Color color, float a) {
		flip = !flip;
		return (flip ? c : c2).set(color.r, color.g, color.b, a * alpha);
	}

	protected final void picture(Batch batch, TextureRegion region, float x, float y, float size, float shade) {
		batch.setColor(shade, shade, shade, alpha);
		batch.draw(region, x, y, size, size);
	}

	/** A raised card: shadow, shaded face, a light along the top and, if asked, a glowing rim. */
	protected final void card(Batch batch, float x, float y, float w, float h, Color edge) {
		final float r = Math.min(3.4f * u, h * 0.32f);
		pen.roundRect(batch, x - 0.4f * u, y - 1.7f * u, w + 0.8f * u, h + u, r + 0.6f * u, tint(SHADE, 0.22f));
		pen.roundRect(batch, x + 0.2f * u, y - 0.9f * u, w - 0.4f * u, h, r, tint(SHADE, 0.30f));
		if (edge != null) {
			pen.glow(batch, x + w * 0.5f, y + h * 0.5f, w * 1.45f, h * 1.7f, tint(edge, 0.24f));
			pen.roundRect(batch, x - 0.55f * u, y - 0.55f * u, w + 1.1f * u, h + 1.1f * u, r + 0.55f * u,
					tint(edge, 1f));
		} else {
			pen.roundRect(batch, x - 0.25f * u, y - 0.25f * u, w + 0.5f * u, h + 0.5f * u, r + 0.25f * u,
					tint(ICE, 0.24f));
		}
		gradient(batch, x, y, w, h, r, CARD_TOP, CARD_FOOT, 1f);
		pen.line(batch, x + r, y + h - 0.45f * u, x + w - r, y + h - 0.45f * u, 0.3f * u, tint(WHITE, 0.26f));
	}

	/** A quiet see-through pill. */
	protected final void glass(Batch batch, float x, float y, float w, float h) {
		pen.roundRect(batch, x - 0.2f * u, y - 0.2f * u, w + 0.4f * u, h + 0.4f * u, h * 0.5f + 0.2f * u,
				tint(ICE, 0.20f));
		pen.roundRect(batch, x, y, w, h, h * 0.5f, tint(SHADE, 0.50f));
	}

	/** A rounded face shaded from {@code top} to {@code foot}. */
	protected final void gradient(Batch batch, float x, float y, float w, float h, float r, Color top, Color foot,
			float a) {
		pen.panel(batch, x, y, w, h, r, g1.set(top.r, top.g, top.b, a * alpha),
				g2.set(foot.r, foot.g, foot.b, a * alpha));
	}

	protected final void bar(Batch batch, float x, float y, float w, float h, float part, Color color) {
		pen.roundRect(batch, x, y, w, h, h * 0.5f, tint(SHADE, 0.55f));
		pen.line(batch, x + h * 0.5f, y + h * 0.28f, x + w - h * 0.5f, y + h * 0.28f, h * 0.16f, tint(WHITE, 0.12f));
		if (part <= 0f)
			return;
		final float done = Math.max(h, w * Math.min(1f, part));
		pen.glow(batch, x + done - h * 0.5f, y + h * 0.5f, h * 5f, h * 5f, tint(color, 0.45f));
		pen.roundRect(batch, x, y, done, h, h * 0.5f, tint(color, 1f));
		pen.line(batch, x + h * 0.5f, y + h * 0.7f, x + done - h * 0.5f, y + h * 0.7f, h * 0.22f, tint(WHITE, 0.45f));
	}

	/** A button standing on a ledge; reacts if {@code action} is given. Unfilled means "just telling". */
	protected final void button(Batch batch, float x, float y, float w, float h, String label, Color color,
			boolean filled, Runnable action) {
		final float size = Math.min(2.8f * u, h * 0.42f);
		if (filled) {
			pen.roundRect(batch, x, y - 0.9f * u, w, h, h * 0.5f, tint(SHADE, 0.35f));
			pen.roundRect(batch, x, y - 0.55f * u, w, h, h * 0.5f, ledge.set(color.r * 0.55f, color.g * 0.55f,
					color.b * 0.60f, alpha));
			gradient(batch, x, y, w, h, h * 0.5f, lit.set(color).lerp(WHITE, 0.45f), color, 1f);
			pen.line(batch, x + h * 0.5f, y + h - 0.8f * u, x + w - h * 0.5f, y + h - 0.8f * u, 0.35f * u,
					tint(WHITE, 0.6f));
		} else {
			pen.roundRect(batch, x, y, w, h, h * 0.5f, tint(color, 0.45f));
			pen.roundRect(batch, x + 0.3f * u, y + 0.3f * u, w - 0.6f * u, h - 0.6f * u, h * 0.5f - 0.3f * u,
					tint(CARD_FOOT, 1f));
		}
		centred(batch, label, x + w * 0.5f, y + (h - size) * 0.5f, size, filled ? tint(NIGHT, 1f) : tint(color, 1f));
		if (action != null)
			area(x, y, w, h, action);
	}

	/** A round badge with a coloured rim to hold an icon. */
	protected final void medal(Batch batch, float cx, float cy, float d, Color color) {
		pen.glow(batch, cx, cy, d * 1.9f, d * 1.9f, tint(color, 0.36f));
		pen.dot(batch, cx, cy - d * 0.06f, d * 1.04f, tint(SHADE, 0.40f));
		pen.dot(batch, cx, cy, d, tint(color, 1f));
		pen.dot(batch, cx, cy, d * 0.84f, tint(NIGHT, 1f));
		pen.dot(batch, cx, cy, d * 0.74f, tint(color, 0.22f));
	}

	/** Slowly turning beams of light behind something precious. */
	protected final void rays(Batch batch, float cx, float cy, float radius, Color color, float a) {
		for (int k = 0; k < 10; k++) {
			final float at = time * 14f + k * 36f;
			pen.triangle(batch, cx, cy, cx + MathUtils.cosDeg(at - 8f) * radius,
					cy + MathUtils.sinDeg(at - 8f) * radius, cx + MathUtils.cosDeg(at + 8f) * radius,
					cy + MathUtils.sinDeg(at + 8f) * radius, tint(color, a));
		}
		pen.glow(batch, cx, cy, radius * 2f, radius * 2f, tint(color, a * 2.5f));
	}

	protected final void star(Batch batch, float cx, float cy, float r, Color color) {
		for (int k = 0; k < 5; k++) {
			final float tip = 90f + 72f * k;
			final float lx = cx + MathUtils.cosDeg(tip - 36f) * r * 0.45f,
					ly = cy + MathUtils.sinDeg(tip - 36f) * r * 0.45f;
			final float rx = cx + MathUtils.cosDeg(tip + 36f) * r * 0.45f,
					ry = cy + MathUtils.sinDeg(tip + 36f) * r * 0.45f;
			pen.triangle(batch, lx, ly, cx + MathUtils.cosDeg(tip) * r, cy + MathUtils.sinDeg(tip) * r, rx, ry, color);
			pen.triangle(batch, cx, cy, lx, ly, rx, ry, color);
		}
	}

	protected final void text(Batch batch, String s, float x, float y, float h, Color color) {
		pen.text(batch, s, x, y, h, h * 0.17f, color);
	}

	protected final void centred(Batch batch, String s, float x, float y, float h, Color color) {
		text(batch, s, x - pen.width(s, h) * 0.5f, y, h, color);
	}
}
