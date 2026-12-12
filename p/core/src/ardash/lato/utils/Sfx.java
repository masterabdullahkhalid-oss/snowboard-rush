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
		JUMP, LAND, CRASH, TRICK, BIG_AIR, COIN, POWERUP, SHIELD, BUTTON, MILESTONE, NEAR_MISS, COUNT_TICK, HIGHSCORE, GRIND,
		// A3: new effect triggers
		COIN_LINE,       // coin streak collected in quick succession
		PERFECT_LANDING, // perfect-grade landing
		GRAB,            // grab trick registered
		// A6: UI sounds
		UI_TAP,          // any menu button press
		UI_BACK,         // back / dismiss
		UI_SUCCESS       // positive confirmation (goal unlocked, badge earned)
	}

	private static final EnumMap<Event, Sound> registry = new EnumMap<Event, Sound>(Event.class);

	/**
	 * A8: relative mix volumes for each event (applied on top of the user SFX setting).
	 * Values are 0..1; 1 = full, lower = quieter in the mix.
	 */
	private static final java.util.EnumMap<Event, Float> MIX = new java.util.EnumMap<Event, Float>(Event.class);
	static {
		MIX.put(Event.JUMP,            0.80f);
		MIX.put(Event.LAND,            0.65f);
		MIX.put(Event.CRASH,           1.00f);
		MIX.put(Event.TRICK,           0.90f);
		MIX.put(Event.BIG_AIR,         0.75f);
		MIX.put(Event.COIN,            0.55f);
		MIX.put(Event.POWERUP,         0.90f);
		MIX.put(Event.SHIELD,          0.85f);
		MIX.put(Event.BUTTON,          0.60f);
		MIX.put(Event.MILESTONE,       0.85f);
		MIX.put(Event.NEAR_MISS,       0.80f);
		MIX.put(Event.COUNT_TICK,      0.50f);
		MIX.put(Event.HIGHSCORE,       0.95f);
		MIX.put(Event.GRIND,           0.70f);
		MIX.put(Event.COIN_LINE,       0.80f);
		MIX.put(Event.PERFECT_LANDING, 0.85f);
		MIX.put(Event.GRAB,            0.70f);
		MIX.put(Event.UI_TAP,          0.55f);
		MIX.put(Event.UI_BACK,         0.45f);
		MIX.put(Event.UI_SUCCESS,      0.90f);
	}

	/** Map an event to a sound (call once at load, when the audio assets are available). */
	public static void register(Event e, Sound sound) {
		if (e != null)
			registry.put(e, sound);
	}

	/** Play the sound for an event; a no-op (silent) until that event has a registered sound. */
	public static void play(Event e) {
		if (e == null) return;
		final Float mix = MIX.get(e);
		if (mix != null)
			SoundPlayer.playSound(registry.get(e), mix);
		else
			SoundPlayer.playSound(registry.get(e)); // null-safe + obeys the SFX volume setting
	}

	/** Play the sound for an event at a relative volume (0..1). */
	public static void play(Event e, float volume) {
		if (e == null) return;
		final Float mix = MIX.get(e);
		SoundPlayer.playSound(registry.get(e), mix != null ? volume * mix : volume);
	}

	/** True if a sound is registered for this event (so callers can skip extra work when silent). */
	public static boolean has(Event e) {
		return e != null && registry.get(e) != null;
	}

	private Sfx() {}
}
