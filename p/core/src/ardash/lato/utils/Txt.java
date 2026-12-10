package ardash.lato.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.I18NBundle;

/**
 * Tiny localization helper: looks UI strings up in {@code i18n/strings[_lang].properties} so the
 * game is translatable, but always falls back to an in-code English default. This keeps the game
 * safe even if the bundle or a key is missing — nothing ever shows blank or crashes.
 *
 * <p>Add a translation by dropping e.g. {@code strings_ur.properties} next to the base file; the
 * device locale selects it automatically.
 */
public final class Txt {

	private static I18NBundle bundle;
	private static boolean loaded;

	private static I18NBundle bundle() {
		if (!loaded) {
			loaded = true;
			try {
				bundle = I18NBundle.createBundle(Gdx.files.internal("i18n/strings"));
			} catch (Exception e) {
				bundle = null; // no bundle on the classpath — fall back to in-code defaults
			}
		}
		return bundle;
	}

	/** Localized string for {@code key}, or {@code fallback} if the bundle or key is missing. */
	public static String get(String key, String fallback) {
		final I18NBundle b = bundle();
		if (b == null)
			return fallback;
		try {
			return b.get(key);
		} catch (Exception e) {
			return fallback;
		}
	}

	private Txt() {}
}
