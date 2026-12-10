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
import com.badlogic.gdx.graphics.Color;

/**
 * Cosmetic scarf themes, unlocked by lifetime coins (cosmetic only — never pay-to-win, no IAP).
 * <p>
 * Each theme is a two-colour scarf. Theme 0 (Classic) is always available; the rest unlock once the
 * player's lifetime coin total crosses the theme's threshold (earned by playing, not spent, so the
 * coin bank is never debited). The selected theme persists via {@link Preferences} and is read by
 * {@code Scarf} when a run begins.
 */
public final class Cosmetics {

	private static final String PREFS = "lato_cosmetics";
	private static final String KEY_SELECTED = "scarf";

	public static final class Theme {
		public final String name;
		public final Color color1;
		public final Color color2;
		public final int coinThreshold; // lifetime coins needed to unlock (0 = always unlocked)
		Theme(String name, int rgba1, int rgba2, int coinThreshold) {
			this.name = name;
			this.color1 = new Color(rgba1);
			this.color2 = new Color(rgba2);
			this.coinThreshold = coinThreshold;
		}
	}

	/** The scarf themes, in unlock order. Index 0 is the default (free). */
	public static final Theme[] THEMES = {
		new Theme("Classic", 0xbc6d56ff, 0xa83c40ff, 0),
		new Theme("Ocean",   0x5aa0c8ff, 0x2c6f9eff, 100),
		new Theme("Mint",    0x7fd1a0ff, 0x3fa877ff, 300),
		new Theme("Sunset",  0xf2a65aff, 0xe3672eff, 600),
	};

	private static Preferences prefs() { return Gdx.app.getPreferences(PREFS); }

	public static boolean isUnlocked(int index, long lifetimeCoins) {
		if (index < 0 || index >= THEMES.length)
			return false;
		return lifetimeCoins >= THEMES[index].coinThreshold;
	}

	/** The selected theme index, clamped to a currently-unlocked theme (falls back to Classic). */
	public static int getSelectedIndex(long lifetimeCoins) {
		int i = prefs().getInteger(KEY_SELECTED, 0);
		if (i < 0 || i >= THEMES.length || !isUnlocked(i, lifetimeCoins))
			i = 0;
		return i;
	}

	public static void setSelectedIndex(int index) {
		final Preferences p = prefs();
		p.putInteger(KEY_SELECTED, Math.max(0, Math.min(THEMES.length - 1, index)));
		p.flush();
	}

	/**
	 * Advance the selection to the next unlocked theme (wrapping) and persist it.
	 * @return the newly-selected theme (for a HUD confirmation).
	 */
	public static Theme cycleSelected(long lifetimeCoins) {
		final int start = getSelectedIndex(lifetimeCoins);
		for (int step = 1; step <= THEMES.length; step++) {
			final int cand = (start + step) % THEMES.length;
			if (isUnlocked(cand, lifetimeCoins)) {
				setSelectedIndex(cand);
				return THEMES[cand];
			}
		}
		return THEMES[start]; // nothing else unlocked yet
	}

	public static Theme selected(long lifetimeCoins) {
		return THEMES[getSelectedIndex(lifetimeCoins)];
	}

	/** How many themes are currently unlocked (for a "2/4" style display). */
	public static int unlockedCount(long lifetimeCoins) {
		int n = 0;
		for (int i = 0; i < THEMES.length; i++)
			if (isUnlocked(i, lifetimeCoins)) n++;
		return n;
	}

	private Cosmetics() {}
}
