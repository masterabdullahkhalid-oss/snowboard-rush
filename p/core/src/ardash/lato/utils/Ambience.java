package ardash.lato.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.World;

/** Now and then a sound of the land being ridden through: birds in the forest, a bell by the village, ice. */
public final class Ambience {

	private static final String[] FILE = { null, "sounds/bird.wav", "sounds/bell.mp3", "sounds/ice.wav" };
	private static final float[] LOUD = { 0f, 0.30f, 0.18f, 0.28f };
	private static final Sound[] loaded = new Sound[FILE.length];
	private static float wait = 4f;

	private Ambience() {
	}

	/** One frame of riding through {@code biome} ({@link World}). */
	public static void tick(float delta, int biome) {
		wait -= delta;
		if (wait > 0f)
			return;
		wait = MathUtils.random(6f, 13f);
		if (FILE[biome] == null)
			return;
		if (loaded[biome] == null)
			loaded[biome] = Gdx.audio.newSound(Gdx.files.internal(FILE[biome]));
		SoundPlayer.playSound(loaded[biome], LOUD[biome] * ardash.lato.Settings.getAmbience(), MathUtils.random(0.92f, 1.08f),
				MathUtils.random(-0.8f, 0.8f));
	}

	public static void disposeShared() {
		for (int i = 0; i < loaded.length; i++) {
			if (loaded[i] != null)
				loaded[i].dispose();
			loaded[i] = null;
		}
	}
}
