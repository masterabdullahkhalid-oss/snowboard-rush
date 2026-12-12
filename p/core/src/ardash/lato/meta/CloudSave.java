package ardash.lato.meta;

/**
 * P5: Cloud save bridge — platform provides an implementation; desktop and F-Droid get a no-op stub.
 * The contract is simple: upload the whole save blob as a JSON string, and fetch the latest when
 * the app starts.  Conflict resolution: "highest version wins" (the same as most casual games).
 */
public interface CloudSave {

	/** Upload the full save as a compact JSON blob.  Called after every run end and purchase. */
	void upload(String saveJson);

	/**
	 * Fetch the latest cloud save and merge it into the local store.  Called once on app start,
	 * after {@link SaveSchema#open}.  The callback fires on the GL thread with the fetched JSON,
	 * or null if unavailable.
	 */
	void fetch(Callback callback);

	interface Callback {
		void onFetched(String saveJson); // null = no cloud save / not signed in
	}

	/** Returns true if cloud save is available and the user is signed in. */
	boolean isAvailable();

	/** No-op stub used on desktop and F-Droid. */
	CloudSave NONE = new CloudSave() {
		@Override public void upload(String saveJson) {}
		@Override public void fetch(Callback callback) { if (callback != null) callback.onFetched(null); }
		@Override public boolean isAvailable() { return false; }
	};
}
