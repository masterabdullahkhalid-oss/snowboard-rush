package ardash.lato.actors3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;

import ardash.gdx.scenes.scene3d.shape.Image3D;
import ardash.lato.LatoGame;
import ardash.lato.screens.GameScreen;

public class Spruce extends Image3D implements TerrainItem {

	private boolean snowBursted = false; // F6: burst at most once per pass

	public Spruce() {
		super(5, 5, new Color(48 / 255f, 105 / 255f, 105 / 255f, 1f));
		setName("Spruce");
		rotateBy(45f);
		scale(0.01f, 5, 1);
		moveBy(0, -35f);
	}

	@Override
	public void act(float delta) {
		super.act(delta);
		// F6: when the performer rides within ~3 m, shake snow off the tree
		if (!snowBursted) {
			try {
				final GameScreen gs = ((LatoGame) Gdx.app.getApplicationListener()).gm.getGameScreen();
				if (gs != null) {
					final ardash.lato.actors.Performer p = gs.performer;
					if (p != null && p.getState().isStarted() && !p.getState().isCrashed()) {
						final float dx = p.getX() - getX();
						if (dx > -1f && dx < 3f) {
							snowBursted = true;
							gs.treeSnowBurst(getX(), getY() + 2f, getZ());
						}
					}
				}
			} catch (RuntimeException ignored) {}
		}
	}
}
