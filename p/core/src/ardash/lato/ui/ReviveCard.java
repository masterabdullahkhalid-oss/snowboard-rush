package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import ardash.lato.meta.Revive;
import ardash.lato.meta.Treasures;

/** After a fall: a few seconds to buy a second chance before the results come up. */
public class ReviveCard extends Actor {

	public interface Choice {
		void yes();

		void no();
	}

	private static final float WAIT = 6f;
	private static final Color GOLD = new Color(1f, 0.82f, 0.28f, 1f), ICE = new Color(0.55f, 0.90f, 1f, 1f);

	private final StrokePen pen = StrokePen.get();
	private final Color c = new Color(), d = new Color();
	private final int offer;
	private final int have; // the rider's current balance in the currency being asked for
	private final Choice choice;
	private float age;
	private boolean done;

	public ReviveCard(int offer, int have, Choice choice) {
		this.offer = offer;
		this.have = have;
		this.choice = choice;
		addListener(new InputListener() {
			@Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				tap(x, y);
				return true; // nothing underneath may be tapped
			}
		});
	}

	private void tap(float x, float y) {
		if (done || age < 0.5f) // the finger that was holding a flip must not buy anything
			return;
		final float w = getWidth(), u = getHeight() / 100f;
		if (Math.abs(x - w * 0.5f) < 24f * u && y > 24f * u && y < 35f * u)
			finish(true);
		else if (Math.abs(x - w * 0.5f) < 18f * u && y > 11f * u && y < 21f * u)
			finish(false);
	}

	private void finish(boolean yes) {
		done = true;
		remove();
		if (yes)
			choice.yes();
		else
			choice.no();
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		if (getStage() != null)
			setSize(getStage().getWidth(), getStage().getHeight());
		age += delta;
		if (!done && age >= WAIT)
			finish(false);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		final float old = batch.getPackedColor();
		final float w = getWidth(), h = getHeight(), u = h / 100f;
		final float a = Math.min(1f, age * 4f) * parentAlpha, mid = w * 0.5f;
		pen.panel(batch, 0f, 0f, w, h, 0f, c.set(0.02f, 0.04f, 0.10f, 0.45f * a), d.set(0.02f, 0.04f, 0.10f, 0.8f * a));

		centred(batch, "Second chance?", mid, 78f * u, 7f * u, c.set(1f, 1f, 1f, a));

		// the time left drains away round the heart of it
		final float cy = 55f * u, r = 13f * u, rest = 1f - age / WAIT;
		pen.glow(batch, mid, cy, 46f * u, 46f * u, c.set(ICE.r, ICE.g, ICE.b, 0.20f * a));
		pen.dot(batch, mid, cy, r * 2f, c.set(0.08f, 0.13f, 0.26f, 0.96f * a));
		for (int i = 0; i < 60; i++) {
			final float from = 90f - i * 6f, to = from - 4.5f;
			pen.line(batch, mid + MathUtils.cosDeg(from) * r, cy + MathUtils.sinDeg(from) * r,
					mid + MathUtils.cosDeg(to) * r, cy + MathUtils.sinDeg(to) * r, 1.4f * u,
					i < rest * 60f ? c.set(GOLD.r, GOLD.g, GOLD.b, a) : c.set(1f, 1f, 1f, 0.14f * a));
		}
		centred(batch, String.valueOf((int) Math.ceil(WAIT - age)), mid, cy - 4f * u, 8f * u, c.set(1f, 1f, 1f, a));

		final boolean gems = offer == Revive.FOR_GEMS;
		// (U1) the rider's current wallet, so the asked price reads against what they own
		final float wy = 38.5f * u, ws = 3f * u, wi = 4.4f * u;
		final String lead = "You have", bal = String.valueOf(have);
		final float lw = pen.width(lead, ws), bw2 = pen.width(bal, ws);
		float wx = mid - (lw + 1.4f * u + wi + 0.8f * u + bw2) * 0.5f;
		pen.text(batch, lead, wx, wy - ws * 0.5f, ws, ws * 0.16f, c.set(1f, 1f, 1f, 0.6f * a));
		wx += lw + 1.4f * u;
		batch.setColor(1f, 1f, 1f, a);
		batch.draw(gems ? TreasureArt.region(Treasures.GEM) : CoinArt.region(0), wx, wy - wi * 0.5f, wi, wi);
		wx += wi + 0.8f * u;
		pen.text(batch, bal, wx, wy - ws * 0.5f, ws, ws * 0.16f, c.set(GOLD.r, GOLD.g, GOLD.b, a));

		final float beat = 1f + 0.03f * MathUtils.sin(age * 6f), bw = 46f * u * beat, bh = 10f * u * beat;
		pen.glow(batch, mid, 29.5f * u, bw * 1.5f, bh * 2.2f, c.set(GOLD.r, GOLD.g, GOLD.b, 0.28f * a));
		pen.panel(batch, mid - bw * 0.5f, 29.5f * u - bh * 0.5f, bw, bh, bh * 0.5f, c.set(1f, 0.90f, 0.45f, a),
				d.set(0.96f, 0.66f, 0.16f, a));
		final String price = "Revive   " + (gems ? Revive.GEMS : Revive.COINS);
		final float size = 3.6f * u, icon = 6f * u, tw = pen.width(price, size), x = mid - (tw + icon + u) * 0.5f;
		pen.text(batch, price, x, 29.5f * u - size * 0.5f, size, size * 0.16f, c.set(0.05f, 0.08f, 0.18f, a));
		batch.setColor(1f, 1f, 1f, a);
		batch.draw(gems ? TreasureArt.region(Treasures.GEM) : CoinArt.region(0), x + tw + u, 29.5f * u - icon * 0.5f,
				icon, icon);

		centred(batch, "No thanks", mid, 14.5f * u, 3f * u, c.set(1f, 1f, 1f, 0.7f * a));
		batch.setPackedColor(old);
	}

	private void centred(Batch batch, String text, float x, float y, float size, Color color) {
		pen.text(batch, text, x - pen.width(text, size) * 0.5f, y, size, size * 0.16f, color);
	}
}
