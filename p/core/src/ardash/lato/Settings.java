package ardash.lato;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Persistent user settings (audio volumes, reduce-motion, graphics quality), backed by
 * libGDX {@link Preferences}. All heavy/animated effects should respect {@link #isReduceMotion()}
 * and {@link #getQuality()} so the game stays comfortable and smooth on low-end devices.
 */
public final class Settings {
	private static final String PREFS = "lato_settings";

	public static final int QUALITY_LOW = 0;
	public static final int QUALITY_MEDIUM = 1;
	public static final int QUALITY_HIGH = 2;

	private static Preferences p;
	private static Preferences prefs() {
		if (p == null) p = Gdx.app.getPreferences(PREFS);
		return p;
	}

	// --- reduce motion (accessibility) ---
	public static boolean isReduceMotion() { return prefs().getBoolean("reduceMotion", false); }
	public static void setReduceMotion(boolean v) { prefs().putBoolean("reduceMotion", v); prefs().flush(); }

	// --- colorblind mode (accessibility): forces max-contrast HUD text that doesn't rely on hue ---
	public static boolean isColorblind() { return prefs().getBoolean("colorblind", false); }
	public static void setColorblind(boolean v) { prefs().putBoolean("colorblind", v); prefs().flush(); }

	// --- haptics (Android vibration) ---
	public static boolean isHapticsOn() { return prefs().getBoolean("haptics", true); }
	public static void setHapticsOn(boolean v) { prefs().putBoolean("haptics", v); prefs().flush(); }

	// --- sound effects ---
	public static boolean isSfxOn() { return prefs().getBoolean("sfxOn", true); }
	public static void setSfxOn(boolean v) { prefs().putBoolean("sfxOn", v); prefs().flush(); }
	public static float getSfxVolume() { return isSfxOn() ? prefs().getFloat("sfxVol", 1f) : 0f; }
	public static void setSfxVolume(float v) { prefs().putFloat("sfxVol", clamp01(v)); prefs().flush(); }

	// --- music ---
	public static boolean isMusicOn() { return prefs().getBoolean("musicOn", true); }
	public static void setMusicOn(boolean v) { prefs().putBoolean("musicOn", v); prefs().flush(); }
	public static float getMusicVolume() { return isMusicOn() ? prefs().getFloat("musicVol", 0.7f) : 0f; }
	public static void setMusicVolume(float v) { prefs().putFloat("musicVol", clamp01(v)); prefs().flush(); }

	// --- ambience (wind and the sounds of each land), 0..4 quarters ---
	public static int getAmbienceLevel() { return prefs().getInteger("ambience", 4); }
	public static void setAmbienceLevel(int q) { prefs().putInteger("ambience", Math.max(0, Math.min(4, q))); prefs().flush(); }
	public static float getAmbience() { return getAmbienceLevel() / 4f; }

	// --- how fast the rider flips while the screen is held: 0 gentle, 1 normal, 2 quick ---
	public static int getFlipSpeed() { return prefs().getInteger("flipSpeed", 1); }
	public static void setFlipSpeed(int v) { prefs().putInteger("flipSpeed", Math.max(0, Math.min(2, v))); prefs().flush(); }
	public static float flipFactor() { return 0.8f + 0.2f * getFlipSpeed(); }

	// --- camera: 0 near, 1 normal, 2 wide ---
	public static int getCamera() { return prefs().getInteger("camera", 1); }
	public static void setCamera(int v) { prefs().putInteger("camera", Math.max(0, Math.min(2, v))); prefs().flush(); }
	/** Metres added to the camera's distance. */
	public static float cameraOffset() { return getCamera() == 0 ? -9f : getCamera() == 2 ? 16f : 0f; }

	// --- mirrored display: pause button on the left, counters on the right ---
	public static boolean isHudMirrored() { return prefs().getBoolean("hudMirrored", false); }
	public static void setHudMirrored(boolean v) { prefs().putBoolean("hudMirrored", v); prefs().flush(); }

	// --- ads: opt-in rewarded ads only; this flag lets the player remove the (already rare) interstitials ---
	public static boolean isForcedAdsRemoved() { return prefs().getBoolean("forcedAdsRemoved", false); }
	public static void setForcedAdsRemoved(boolean v) { prefs().putBoolean("forcedAdsRemoved", v); prefs().flush(); }

	/** Persistent coin-doubler ("magical scarf", Alto-style): every coin counts double, forever, once owned. */
	public static boolean isCoinDoublerOwned() { return prefs().getBoolean("coinDoublerOwned", false); }
	public static void setCoinDoublerOwned(boolean v) { prefs().putBoolean("coinDoublerOwned", v); prefs().flush(); }

	// --- graphics quality: 0 = low, 1 = medium, 2 = high ---
	/** Default quality by device: desktop gets HIGH, phones/tablets default to MEDIUM for smoothness. */
	private static int defaultQuality() {
		return (Gdx.app != null && Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Android)
				? QUALITY_MEDIUM : QUALITY_HIGH;
	}
	public static int getQuality() { return prefs().getInteger("quality", defaultQuality()); }
	public static void setQuality(int q) { prefs().putInteger("quality", Math.max(0, Math.min(2, q))); prefs().flush(); }

	/** True when extra decorative particles (sparkle, bursts) should be drawn. */
	public static boolean particlesEnabled() { return getQuality() >= QUALITY_MEDIUM; }

	/** C7: safe-zone rotation guide ring drawn around the performer while airborne. On by default to help newcomers. */
	public static boolean isSafeZoneVisible() { return prefs().getBoolean("safeZone", true); }
	public static void setSafeZoneVisible(boolean on) { prefs().putBoolean("safeZone", on); prefs().flush(); }

	// P8: accessibility — large text and one-handed mode
	/** Large-text mode: scale HUD text by 1.35x for low-vision users. */
	public static boolean isLargeText() { return prefs().getBoolean("largeText", false); }
	public static void setLargeText(boolean v) { prefs().putBoolean("largeText", v); prefs().flush(); }

	/** One-handed mode: tap anywhere on the screen (not just right half) to jump. */
	public static boolean isOneHanded() { return prefs().getBoolean("oneHanded", false); }
	public static void setOneHanded(boolean v) { prefs().putBoolean("oneHanded", v); prefs().flush(); }

	/** Returns the HUD text scale multiplier: 1.35 when largeText is on, 1.0 otherwise. */
	public static float hudTextScale() { return isLargeText() ? 1.35f : 1.0f; }

	private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

	private Settings() {}
}
