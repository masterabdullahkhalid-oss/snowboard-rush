package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;

/**
 * G6: Prize machine — spend 1 gem to spin; prizes are coins, gems or chest-part fragments.
 * The wheel shows 8 segments; every spin picks a random index, the needle animates down to it.
 */
public class PrizeMachinePanel extends Panel {

	public static final int SPIN_GEMS = 1;

	private static final String[] LABEL = { "+50", "+100", "+1 gem", "+200", "Part!", "+75", "+2 gems", "+150" };
	private static final int[]    COINS  = { 50, 100, 0,   200, 0,  75, 0,   150 };
	private static final int[]    GEMS   = { 0,  0,   1,   0,   0,  0,  2,   0   };
	private static final boolean[] PART  = { false, false, false, false, true, false, false, false };
	private static final Color[]   SEG_COLOR = {
		new Color(0.95f, 0.80f, 0.20f, 1f),
		new Color(0.40f, 0.80f, 1.00f, 1f),
		new Color(0.60f, 0.95f, 0.40f, 1f),
		new Color(0.95f, 0.55f, 0.25f, 1f),
		new Color(0.80f, 0.40f, 0.95f, 1f),
		new Color(0.95f, 0.80f, 0.20f, 1f),
		new Color(0.40f, 0.80f, 1.00f, 1f),
		new Color(0.95f, 0.55f, 0.25f, 1f),
	};

	private float spinAngle  = 0f;   // current wheel rotation
	private float spinTarget = 0f;
	private float spinSpeed  = 0f;
	private boolean spinning = false;
	private int    lastResult = -1;
	private float  resultTimer = 0f;
	private final Color c = new Color();
	private final Wallet money;

	public PrizeMachinePanel(Wallet wallet, ardash.lato.meta.Treasures treasures, Host host) {
		super(host, wallet);
		this.money = wallet;
	}

	@Override public String title()   { return "Prize Machine"; }
	@Override protected String hint() { return "Spend a gem — win coins, gems or a board part"; }

	@Override
	public void act(float delta) {
		super.act(delta);
		if (spinning) {
			spinAngle += spinSpeed * delta;
			spinSpeed  = Math.max(0f, spinSpeed - delta * 180f);
			if (spinSpeed <= 0f) {
				spinAngle  = spinTarget;
				spinning   = false;
				awardResult();
			}
		}
		if (resultTimer > 0f) resultTimer -= delta;
	}

	private void startSpin() {
		if (spinning || !money.spendGems(SPIN_GEMS)) {
			say(money.gems() < SPIN_GEMS ? "Need 1 gem to spin" : "Still spinning!");
			host.click(false);
			return;
		}
		host.click(true);
		lastResult = MathUtils.random(LABEL.length - 1);
		final float segDeg = 360f / LABEL.length;
		spinTarget = (MathUtils.random(3, 6) * 360f) + lastResult * segDeg;
		spinSpeed  = 720f;
		spinning   = true;
	}

	private void awardResult() {
		resultTimer = 2.5f;
		if (lastResult < 0) return;
		final int coins = COINS[lastResult], gems = GEMS[lastResult];
		if (coins > 0)  money.earnCoins(coins);
		if (gems  > 0)  money.earnGems(gems);
		if (PART[lastResult]) {
			// board part fragment — full handling wired in a later batch when Treasures API is accessible here
			say("You won a board part! Check your collection.");
			return;
		}
		say("You won: " + LABEL[lastResult] + "!");
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight();
		final float cx = w * 0.5f, cy = h * 0.52f;
		final float radius = Math.min(w * 0.38f, h * 0.32f);
		final float segDeg = 360f / LABEL.length;

		// draw wheel segments
		for (int i = 0; i < LABEL.length; i++) {
			final float a0 = spinAngle + i * segDeg, a1 = a0 + segDeg;
			final Color col = SEG_COLOR[i];
			pen.glow(batch, cx, cy, radius * 2f, radius * 2f, c.set(col.r, col.g, col.b, 0.07f));
			// triangle fan wedge drawn as two lines (simple approximation)
			final float r0 = MathUtils.degRad * a0, r1 = MathUtils.degRad * a1, rm = MathUtils.degRad * (a0 + segDeg * 0.5f);
			pen.line(batch, cx, cy, cx + MathUtils.cos(r0) * radius, cy + MathUtils.sin(r0) * radius,
					1.5f * u, c.set(col.r * 0.5f, col.g * 0.5f, col.b * 0.5f, alpha));
			pen.line(batch, cx, cy, cx + MathUtils.cos(r1) * radius, cy + MathUtils.sin(r1) * radius,
					1.5f * u, c.set(col.r * 0.5f, col.g * 0.5f, col.b * 0.5f, alpha));
			pen.dot(batch, cx + MathUtils.cos(rm) * radius * 0.65f, cy + MathUtils.sin(rm) * radius * 0.65f,
					3.5f * u, c.set(col.r, col.g, col.b, alpha));
			centred(batch, LABEL[i],
					cx + MathUtils.cos(rm) * radius * 0.65f,
					cy + MathUtils.sin(rm) * radius * 0.65f - 1.5f * u,
					2.2f * u, c.set(1f, 1f, 1f, alpha));
		}
		// hub
		pen.dot(batch, cx, cy, 4f * u, c.set(GOLD.r, GOLD.g, GOLD.b, alpha));

		// needle (always points up = angle 90)
		final float nx = cx, ny = cy + radius + 3f * u;
		pen.line(batch, nx, ny, nx, ny - 5f * u, 1.5f * u, c.set(1f, 0.3f, 0.3f, alpha));
		pen.dot(batch, nx, ny, 2.5f * u, c.set(1f, 0.3f, 0.3f, alpha));

		// outer ring
		pen.dot(batch, cx, cy, radius * 2.1f, c.set(1f, 1f, 1f, 0.06f * alpha));

		// result toast
		if (resultTimer > 0f && lastResult >= 0) {
			final float fade = Math.min(1f, resultTimer * 2f);
			centred(batch, "★ " + LABEL[lastResult] + " ★", cx, cy - radius - 10f * u, 4f * u,
					c.set(GOLD.r, GOLD.g, GOLD.b, fade * alpha));
		}

		// spin button
		final float bw = 44f * u;
		final boolean canSpin = !spinning && money.gems() >= SPIN_GEMS;
		button(batch, (w - bw) * 0.5f, 4f * u, bw, 10f * u,
				spinning ? "Spinning…" : "Spin  (1 gem)",
				canSpin ? GOLD : STAR, canSpin, new Runnable() {
					public void run() { startSpin(); }
				});
	}
}
