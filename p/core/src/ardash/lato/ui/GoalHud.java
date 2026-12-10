package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import ardash.lato.meta.RunGoal;

/** The run's goal under the ride display: what is asked, how far along and the clock. */
public class GoalHud extends Actor {

	private final Color c = new Color(), top = new Color(), foot = new Color();
	private RunGoal goal;
	private float u = 10f;

	public GoalHud() {
		setTouchable(Touchable.disabled);
		setVisible(false);
	}

	public void show(RunGoal now) {
		goal = now != null && now.mode != RunGoal.ZEN ? now : null;
		setVisible(goal != null);
	}

	public void layout(float width, float height) {
		u = height / 100f;
		setBounds(width * 0.5f - 22f * u, height * 0.78f, 44f * u, 7.4f * u);
	}

	@Override
	public void draw(Batch batch, float parentAlpha) {
		if (goal == null)
			return;
		final StrokePen pen = StrokePen.get();
		final float old = batch.getPackedColor(), a = getColor().a * parentAlpha;
		final float x = getX(), y = getY(), w = getWidth(), h = getHeight();
		final boolean won = goal.state() == RunGoal.WON, lost = goal.state() == RunGoal.LOST;
		pen.panel(batch, x, y, w, h, h * 0.5f, top.set(0.12f, 0.20f, 0.40f, 0.72f * a),
				foot.set(0.04f, 0.07f, 0.17f, 0.72f * a));
		final String what = RunGoal.NAME[goal.mode];
		pen.text(batch, what, x + 3f * u, y + h - 3.4f * u, 2f * u, 0.36f * u, c.set(0.55f, 0.88f, 1f, a));
		final String value = won ? "Done!" : lost ? "Missed"
				: goal.progress() + "/" + goal.target + (goal.limit > 0 ? "   " + goal.secondsLeft() + "s" : "");
		final float vw = pen.width(value, 2.2f * u);
		if (won)
			c.set(0.36f, 0.88f, 0.56f, a);
		else if (lost || goal.limit > 0 && goal.secondsLeft() <= 5)
			c.set(1f, 0.50f, 0.40f, a);
		else
			c.set(1f, 1f, 1f, a);
		pen.text(batch, value, x + w - 3f * u - vw, y + h - 3.5f * u, 2.2f * u, 0.40f * u, c);
		final float bx = x + 3f * u, bw = w - 6f * u, by = y + 1.5f * u;
		pen.roundRect(batch, bx, by, bw, 1.1f * u, 0.55f * u, c.set(1f, 1f, 1f, 0.15f * a));
		final float part = won ? 1f : goal.progress() / (float) Math.max(1, goal.target);
		if (part > 0f)
			pen.roundRect(batch, bx, by, Math.max(1.1f * u, bw * part), 1.1f * u, 0.55f * u,
					c.set(won ? 0.36f : 1f, won ? 0.88f : 0.82f, won ? 0.56f : 0.28f, a));
		batch.setPackedColor(old);
	}
}
