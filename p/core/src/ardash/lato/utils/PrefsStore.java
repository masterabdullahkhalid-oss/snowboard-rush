package ardash.lato.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

import ardash.lato.meta.SaveStore;

/** The save in the game's {@link Preferences} file. */
public final class PrefsStore implements SaveStore {

	private Preferences p() {
		return Gdx.app.getPreferences("lato");
	}

	@Override
	public boolean has(String key) {
		return p().contains(key);
	}

	@Override
	public int readInt(String key) {
		return p().getInteger(key);
	}

	@Override
	public long readLong(String key) {
		return p().getLong(key);
	}

	@Override
	public void writeInt(String key, int value) {
		p().putInteger(key, value);
	}

	@Override
	public void writeLong(String key, long value) {
		p().putLong(key, value);
	}

	@Override
	public void flush() {
		p().flush();
	}
}
