package ardash.lato.utils;

import java.io.ByteArrayOutputStream;

import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;

/**
 * Captures the current frame as a PNG, cross-platform.
 *
 * <p>The capture + PNG encoding is platform-agnostic (libGDX {@link ScreenUtils} / {@link PixmapIO}).
 * <b>Where</b> the PNG is written is platform-specific and pluggable via {@link Saver}:
 * <ul>
 *   <li><b>Android</b>: the launcher registers a saver that writes through MediaStore so the shot
 *       lands in the gallery (Pictures/Lato) with no runtime permission on API 29+ (and app-scoped
 *       external storage below that).</li>
 *   <li><b>Desktop</b>: no saver is registered, so the built-in fallback writes to
 *       {@code ~/Lato/screenshots/}.</li>
 * </ul>
 * Triggered by F12 on desktop and by the "Save screenshot" button on the pause screen (touch).
 */
public final class ScreenshotUtil {

	/** Platform hook that persists the encoded PNG. Registered by the Android launcher; desktop uses the fallback. */
	public interface Saver {
		/** Persist {@code pngBytes} as {@code filename}. Returns a user-facing path/uri, or null on failure. */
		String save(byte[] pngBytes, String filename);
	}

	private static Saver saver;

	/** Register the platform saver (called once from the platform launcher). */
	public static void setSaver(Saver s) {
		saver = s;
	}

	/** The back buffer as an opaque, upright picture. */
	private static Pixmap grab() {
		final int w = Gdx.graphics.getBackBufferWidth();
		final int h = Gdx.graphics.getBackBufferHeight();
		final byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true); // flipped upright
		// force every pixel opaque — the scene is cleared with alpha 0, which would otherwise
		// make background regions transparent in the PNG
		for (int i = 3; i < pixels.length; i += 4)
			pixels[i] = (byte) 0xff;
		final Pixmap pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
		BufferUtils.copy(pixels, 0, pixmap.getPixels(), pixels.length);
		return pixmap;
	}

	private static String write(Pixmap pixmap, String folder, String filename) throws Exception {
		final byte[] png = encodePng(pixmap);
		if (saver != null)
			return saver.save(png, filename);
		// fallback (desktop): home dir on desktop, app-internal on Android
		final boolean android = Gdx.app != null && Gdx.app.getType() == ApplicationType.Android;
		final FileHandle fh = android ? Gdx.files.local(folder + "/" + filename)
				: Gdx.files.external("Lato/" + folder + "/" + filename);
		fh.writeBytes(png, false);
		return fh.file().getAbsolutePath();
	}

	/** Where the small copy of a milestone's postcard is kept. */
	public static FileHandle thumbnail(int metres) {
		final String path = "postcards-small/" + metres + ".png";
		return Gdx.app.getType() == ApplicationType.Android ? Gdx.files.local(path)
				: Gdx.files.external("Lato/" + path);
	}

	/**
	 * A milestone postcard of the current frame. Only the capture happens now; the picture is written on
	 * another thread so the ride does not stutter.
	 */
	public static void savePostcard(final int metres) {
		final Pixmap pixmap = grab();
		final FileHandle small = thumbnail(metres);
		new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					final String path = write(pixmap, "postcards",
							"postcard_" + metres + "m_" + System.currentTimeMillis() + ".png");
					// a small copy for the collection page; one per milestone, the newest wins
					final int w = 480, h = Math.max(1, w * pixmap.getHeight() / pixmap.getWidth());
					final Pixmap copy = new Pixmap(w, h, Pixmap.Format.RGBA8888);
					copy.setFilter(Pixmap.Filter.BiLinear);
					copy.drawPixmap(pixmap, 0, 0, pixmap.getWidth(), pixmap.getHeight(), 0, 0, w, h);
					PixmapIO.writePNG(small, copy);
					copy.dispose();
					Gdx.app.log("Lato", "postcard saved: " + path);
				} catch (Exception e) {
					Gdx.app.error("Lato", "postcard failed", e);
				} finally {
					pixmap.dispose();
				}
			}
		}, "postcard").start();
	}

	/** Capture the back buffer and save it as a timestamped PNG. Returns the saved path/uri, or null on failure. */
	public static String take() {
		Pixmap pixmap = null;
		try {
			pixmap = grab();
			final String result = write(pixmap, "screenshots", "lato_" + System.currentTimeMillis() + ".png");

			Gdx.app.log("Lato", "screenshot saved: " + result);
			return result;
		} catch (Exception e) {
			Gdx.app.error("Lato", "screenshot failed", e);
			return null;
		} finally {
			if (pixmap != null)
				pixmap.dispose();
		}
	}

	/** Encode a pixmap to PNG bytes (platform-agnostic, so a platform {@link Saver} can place them anywhere). */
	private static byte[] encodePng(Pixmap pixmap) throws Exception {
		final PixmapIO.PNG writer = new PixmapIO.PNG((int) (pixmap.getWidth() * pixmap.getHeight() * 1.5f));
		try {
			writer.setFlipY(false); // pixels were already captured upright
			final ByteArrayOutputStream bos = new ByteArrayOutputStream();
			writer.write(bos, pixmap);
			return bos.toByteArray();
		} finally {
			writer.dispose();
		}
	}

	private ScreenshotUtil() {}
}
