package ardash.lato;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import ardash.lato.utils.ScreenshotUtil;

/**
 * Android implementation of {@link ScreenshotUtil.Saver}: writes screenshots so they appear in the
 * device gallery, without requiring any runtime permission.
 *
 * <ul>
 *   <li>API 29+ (scoped storage): inserts through MediaStore into {@code Pictures/Lato} — shows up in
 *       the Gallery/Photos app, no permission needed.</li>
 *   <li>Older APIs: writes to the app's own external files dir ({@code .../Android/data/&lt;pkg&gt;/files/Pictures/Lato}),
 *       which also needs no permission.</li>
 * </ul>
 */
public class AndroidScreenshotSaver implements ScreenshotUtil.Saver {

	private final Context context;

	public AndroidScreenshotSaver(Context context) {
		this.context = context;
	}

	@Override
	public String save(byte[] pngBytes, String filename) {
		try {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				final ContentValues values = new ContentValues();
				values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
				values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
				values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Lato");
				values.put(MediaStore.Images.Media.IS_PENDING, 1);

				final Uri uri = context.getContentResolver()
						.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
				if (uri == null)
					return null;

				try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
					if (os == null)
						return null;
					os.write(pngBytes);
				}

				values.clear();
				values.put(MediaStore.Images.Media.IS_PENDING, 0);
				context.getContentResolver().update(uri, values, null, null);
				return uri.toString();
			} else {
				final File dir = new File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Lato");
				if (!dir.exists())
					dir.mkdirs();
				final File file = new File(dir, filename);
				try (FileOutputStream fos = new FileOutputStream(file)) {
					fos.write(pngBytes);
				}
				return file.getAbsolutePath();
			}
		} catch (Exception e) {
			return null;
		}
	}
}
