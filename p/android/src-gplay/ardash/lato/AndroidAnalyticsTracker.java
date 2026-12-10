package ardash.lato;

import java.util.Map;

import android.os.Bundle;

import com.google.firebase.analytics.FirebaseAnalytics;

import ardash.lato.utils.Analytics;

/**
 * Android {@link Analytics.Tracker} that forwards the game's analytics events to Firebase Analytics.
 * Installed from {@link AndroidLauncher}; the core game code stays backend-agnostic.
 */
public class AndroidAnalyticsTracker implements Analytics.Tracker {

	private final FirebaseAnalytics firebaseAnalytics;

	public AndroidAnalyticsTracker(FirebaseAnalytics firebaseAnalytics) {
		this.firebaseAnalytics = firebaseAnalytics;
	}

	@Override
	public void log(String event, Map<String, Object> params) {
		if (firebaseAnalytics == null || event == null)
			return;
		final Bundle b = new Bundle();
		if (params != null) {
			for (Map.Entry<String, Object> e : params.entrySet()) {
				final Object v = e.getValue();
				if (v instanceof Integer)      b.putLong(e.getKey(), ((Integer) v).longValue());
				else if (v instanceof Long)    b.putLong(e.getKey(), (Long) v);
				else if (v instanceof Float)   b.putDouble(e.getKey(), ((Float) v).doubleValue());
				else if (v instanceof Double)  b.putDouble(e.getKey(), (Double) v);
				else if (v != null)            b.putString(e.getKey(), v.toString());
			}
		}
		firebaseAnalytics.logEvent(event, b);
	}
}
