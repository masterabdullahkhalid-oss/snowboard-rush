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

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Remembers whether the player has already seen the first-run tutorial (the on-screen coach hints
 * that teach jump + spin). Backed by {@link Preferences} so it only ever shows for genuinely new
 * players. {@link #reset()} is provided for QA to make the tutorial appear again.
 */
public final class Tutorial {

	private static final String PREFS = "lato_tutorial";
	private static final String KEY_SEEN = "seen";

	private static Preferences prefs() { return Gdx.app.getPreferences(PREFS); }

	/** True once the player has completed (or been shown) the coach hints. */
	public static boolean isSeen() { return prefs().getBoolean(KEY_SEEN, false); }

	/** Mark the tutorial as seen so it never shows again. */
	public static void markSeen() {
		final Preferences p = prefs();
		p.putBoolean(KEY_SEEN, true);
		p.flush();
	}

	/** QA helper: forget that the tutorial was seen (so it plays again next run). */
	public static void reset() {
		final Preferences p = prefs();
		p.putBoolean(KEY_SEEN, false);
		p.flush();
	}

	private Tutorial() {}
}
