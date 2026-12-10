package ardash.lato.utils;

import com.badlogic.gdx.Gdx;

import ardash.lato.Settings;

/**
 * Tiny haptic-feedback helper. {@code Gdx.input.vibrate} vibrates on Android and is a safe
 * no-op on desktop, so these can be called from shared game code. Respects the user setting.
 */
public final class Haptics {

	public static final int COIN = 12;
	public static final int LAND = 28;
	public static final int CRASH = 120;

	public static void pulse(int millis) {
		if (!Settings.isHapticsOn() || millis <= 0)
			return;
		try {
			Gdx.input.vibrate(millis);
		} catch (Throwable ignored) {
			// some platforms/headless backends have no vibrator — never let feedback crash the game
		}
	}

	private Haptics() {}
}
