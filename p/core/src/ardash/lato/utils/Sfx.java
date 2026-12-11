/*******************************************************************************
 * Copyright (C) 2020-2023 Andreas Redmer <ar-lato@abga.be>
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

import java.util.EnumMap;

import com.badlogic.gdx.audio.Sound;

/**
 * Named sound-effect hub. Game code fires semantic events ({@code Sfx.play(Event.JUMP)}); each event
 * maps to a {@link Sound} in a registry that starts empty, so every call is a safe no-op until sounds
 * are registered (via {@link #register}) once the audio assets exist. This keeps every sound trigger
 * point wired in the gameplay code now, so enabling audio later is a pure drop-in — add the files,
 * register them once at load, and the whole game comes alive, with no gameplay edits.
 * <p>
 * Playback goes through {@link SoundPlayer}, so the SFX volume / mute setting is always respected.
 */
public final class Sfx {

	/** Every semantic sound moment in the game. Wire new trigger points here. */
	public enum Event {
		JUMP, LAND, CRASH, TRICK, BIG_AIR, COIN, POWERUP, SHIELD, BUTTON, MILESTONE, NEAR_MISS, COUNT_TICK, HIGHSCORE, GRIND
	}

	private static final EnumMap<Event, Sound> registry = new EnumMap<Event, Sound>(Event.class);

	/** Map an event to a sound (call once at load, when the audio assets are available). */
	public static void register(Event e, Sound sound) {
		if (e != null)
			registry.put(e, sound);
	}

	/** Play the sound for an event; a no-op (silent) until that event has a registered sound. */
	public static void play(Event e) {
		if (e == null)
			return;
		SoundPlayer.playSound(registry.get(e)); // null-safe + obeys the SFX volume setting
	}

	/** Play the sound for an event at a relative volume (0..1). */
	public static void play(Event e, float volume) {
		if (e == null)
			return;
		SoundPlayer.playSound(registry.get(e), volume);
	}

	/** True if a sound is registered for this event (so callers can skip extra work when silent). */
	public static boolean has(Event e) {
		return e != null && registry.get(e) != null;
	}

	private Sfx() {}
}
