/*******************************************************************************
 * Copyright (C) 2023 Andreas Redmer <ar-lato@abga.be>
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/
package ardash.lato.actors;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;

import ardash.lato.Settings;


/**
 * Regulates the type and volume of Music. Uses the internal Actions and Interpolators to do a bit of simple fading (in and out).
 * Implemented as Singleton, so we can easily reach the instance from everywhere.
 * @author Andreas Redmer
 */
public class MusicProvider extends Actor {
	private static MusicProvider INSTANCE;
	private Music currentMusic = null;
	/** Extra multiplier for temporary ducking (e.g. music lowered while the game is paused); lerps towards duckTarget. */
	private float duck = 1f;
	private float duckTarget = 1f;
	/** The music is softer while the ride is calm and swells when it gets lively. */
	private float lively = 1f, livelyTarget = 1f;

	public void setIntensity(float excitement) {
		livelyTarget = 0.65f + 0.35f * Math.max(0f, Math.min(1f, excitement));
	}

	private MusicProvider () {
		setX(0); // we use x for the volume
		setVisible(false);
		setTouchable(Touchable.disabled);
	}

	/** Duck (lower) or restore the music volume smoothly — used while paused so the track doesn't blare over the menu. */
	public void setDucked(boolean ducked) {
		duckTarget = ducked ? 0.3f : 1f;
	}

	// A1: intro layer — plays first, then fades to the main BG after a delay
	private Music introMusic = null;
	private float introTimer = 0f;
	private static final float INTRO_DURATION = 22f;

	/**
	 * A1: start the intro layer, then auto-crossfade to {@code mainMusic} after {@link #INTRO_DURATION} seconds.
	 * Falls back to jumping straight to mainMusic if introMusic is null (asset not yet available).
	 */
	public void playWithIntro(final Music intro, final Music main) {
		introMusic = intro;
		introTimer = INTRO_DURATION;
		if (intro != null) {
			fadeToMusic(intro);
		} else {
			fadeToMusic(main);
		}
		this.pendingMain = main;
	}
	private Music pendingMain = null;

	// A2: area ambience layer (second looping track, quieter, behind the music)
	private Music areaMusic = null;
	private static final float AREA_VOL = 0.18f;

	/** A2: crossfade the area ambience to a new section sound (null = silence the layer). */
	public void setAreaAmbience(Music area) {
		if (areaMusic != null) { areaMusic.stop(); areaMusic = null; }
		if (area != null) {
			areaMusic = area;
			areaMusic.setLooping(true);
			areaMusic.setVolume(AREA_VOL * Settings.getMusicVolume());
			areaMusic.play();
		}
	}
	
	public static MusicProvider getInstance() {
		if (INSTANCE == null)
			INSTANCE = new MusicProvider();
		return INSTANCE;
	}
	
	@Override
	public void act(float delta) {
		super.act(delta);
		// smooth the duck multiplier towards its target (time-based, frame-rate independent)
		duck += (duckTarget - duck) * Math.min(1f, delta * 6f);
		lively += (livelyTarget - lively) * Math.min(1f, delta * 0.8f);
		if (currentMusic != null) {
			// getX() is the fade envelope (0..1); scale it by the user's music-volume setting and the duck multiplier
			currentMusic.setVolume(Math.max(0f, getX()) * Settings.getMusicVolume() * duck * lively);
		}
		// A1: intro countdown — when it expires, crossfade to the pending main track
		if (introTimer > 0f && pendingMain != null) {
			introTimer -= delta;
			if (introTimer <= 0f) {
				final Music m = pendingMain;
				pendingMain = null;
				fadeToMusic(m);
			}
		}
		// A2: keep area ambience volume in sync with the music-volume setting
		if (areaMusic != null)
			areaMusic.setVolume(AREA_VOL * Settings.getMusicVolume() * duck);
	}
	
	/**
	 * fade out the current music and fade in the new one
	 */
	public void fadeToMusic(final Music newMusic) {
		if (currentMusic == null) {
			currentMusic = newMusic;
			currentMusic.play();
			currentMusic.setVolume(1f);
			setX(1f);
			return;
		}
		final float fadeDuration = 1f;
		clearActions();
		addAction(Actions.sequence(
				Actions.moveTo(0f, -1f, fadeDuration), // fade out 
				Actions.run(new Runnable() {
					@Override
					public void run() {
						// this is the procedure to switch over from one to another music
						if (currentMusic != null)
							currentMusic.pause();
						newMusic.setVolume(0f);
						newMusic.play();
						currentMusic = newMusic;
					}
				}),
				Actions.moveTo(1f, -1f, fadeDuration) // fade in 
				));
	}
}
