package ardash.lato.actors3;

import com.badlogic.gdx.math.MathUtils;

import ardash.gdx.scenes.scene3d.Actor3D;
import ardash.gdx.scenes.scene3d.Stage3D;
import ardash.lato.actors.Performer;

/** Sends the other riders out: now one that comes past from behind, now one the player catches up with. */
public class Racers extends Actor3D {

	private static final int MOST = 2;

	private final Stage3D stage;
	private final Racer[] out = new Racer[MOST];
	private float wait = 3f;
	private boolean fromBehind = true;

	public Racers(Stage3D stage) {
		this.stage = stage;
		setName("racers");
		setTag(Tag.CENTER);
		setVisible(false);
		Racer.warmUp();
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		final Performer player = getGameScreen().performer;
		if (player.getState().isCrashed())
			return;
		wait -= delta;
		if (wait > 0f)
			return;
		wait = MathUtils.random(4f, 9f);
		for (int i = 0; i < out.length; i++) {
			if (out[i] != null && out[i].hasParent())
				continue;
			final boolean riding = player.getState().isStarted();
			final float speed = riding ? player.getGroundSpeed() : 7f;
			final boolean behind = fromBehind || !riding;
			// never from before where the mountain begins
			final float from = Math.max(getGameScreen().gm.tm.startX() + 1f, player.getX() - (riding ? 22f : 30f));
			final Racer racer = behind ? Racer.on(from, speed * 1.25f + 1f)
					: Racer.on(player.getX() + 34f, Math.max(6f, speed * 0.65f));
			fromBehind = !fromBehind;
			stage.addActor(racer);
			if (racer.place())
				out[i] = racer;
			else
				racer.remove();
			return;
		}
	}
}
