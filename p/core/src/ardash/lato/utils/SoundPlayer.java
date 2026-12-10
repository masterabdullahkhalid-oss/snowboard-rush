/*******************************************************************************
 * Copyright (C) 2015-2023 Andreas Redmer <ar-lato@abga.be>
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
package ardash.lato.utils;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

import ardash.lato.A;
import ardash.lato.A.MusicAsset;
import ardash.lato.Settings;

/**
 * Warpper for play sound and music. Obeys the Sound-on-off-setting
 */
public class SoundPlayer {
	
	public static void playSound(Sound sound)
	{
		if (sound == null)
				return;
		final float vol = Settings.getSfxVolume();
		if (vol > 0f)
			sound.play(vol);
	}
	
	public static void stopSound(Sound sound)
	{
		if (sound == null)
				return;
//		if (Pref.getSoundOn())
			sound.stop();
	}
	
	public static void playSound(Sound sound, float volume)
	{
		if (sound == null)
			return;
		final float vol = volume * Settings.getSfxVolume();
		if (vol > 0f)
			sound.play(vol);
	}

	/** Play a sound at a given pitch (1 = normal, &gt;1 higher). Obeys the SFX volume setting. */
	public static void playSound(Sound sound, float volume, float pitch, float pan)
	{
		if (sound == null)
			return;
		final float vol = volume * Settings.getSfxVolume();
		if (vol > 0f)
			sound.play(vol, pitch, pan);
	}

	public static void playMusic(Music music)
	{
		if (music == null)
			return;
		music.setVolume(Settings.getMusicVolume());
		if (Settings.isMusicOn() && !music.isPlaying())
			music.play();
	}

	public static void stopMusic(Music music)
	{
		if (music == null)
			return;
		if (music.isPlaying())
			music.stop();
	}
	
	public static void pauseMusic(Music music)
	{
		if (music == null)
			return;
			music.pause();
	}

	public static void swapMusicTo(MusicAsset musicAsset)
	{
		if (musicAsset == null)
			return;
		// stop all other musics
		for (MusicAsset ma : MusicAsset.values()) {
			A.getMusic(ma).pause();
		}
		final Music music = A.getMusic(musicAsset);
		music.setVolume(Settings.getMusicVolume());
		if (Settings.isMusicOn() && !music.isPlaying()) {
			music.play();
			music.setLooping(true);
		}
	}

}
