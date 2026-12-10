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
 * Daily-login streak, backed by {@link Preferences}. Call {@link #recordLogin()} once at startup:
 * a consecutive calendar day extends the streak, a gap resets it to 1, and the same day leaves it
 * unchanged. A longer streak can later feed a login reward; for now it is surfaced on the HUD.
 */
public final class LoginStreak {

	private static final String PREFS = "lato_streak";
	private static boolean recordedThisSession = false;

	private static Preferences prefs() { return Gdx.app.getPreferences(PREFS); }

	private static long epochDay() {
		return System.currentTimeMillis() / 86_400_000L;
	}

	/**
	 * Record that the player opened the game today and update the streak. Idempotent within a session.
	 * @return the current streak length in days (at least 1).
	 */
	public static int recordLogin() {
		if (recordedThisSession)
			return getStreak();
		recordedThisSession = true;
		final Preferences p = prefs();
		final long today = epochDay();
		final long last = p.getLong("lastDay", -1L);
		int streak = p.getInteger("streak", 0);
		if (last == today) {
			if (streak < 1) streak = 1;           // already counted today
		} else if (last == today - 1L) {
			streak = Math.max(1, streak) + 1;     // consecutive day
		} else {
			streak = 1;                           // first login or a gap resets
		}
		p.putLong("lastDay", today);
		p.putInteger("streak", streak);
		if (streak > p.getInteger("bestStreak", 0))
			p.putInteger("bestStreak", streak);
		p.flush();
		return streak;
	}

	public static int getStreak() {
		return Math.max(0, prefs().getInteger("streak", 0));
	}

	public static int getBestStreak() {
		return Math.max(0, prefs().getInteger("bestStreak", 0));
	}

	private LoginStreak() {}
}
