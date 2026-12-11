package ardash.lato;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.profiling.GLProfiler;

/**
 * Desktop-only measuring subclass of the game (the game casts the application listener to LatoGame), active only with {@code -Dlato.probe=<seconds>}. It taps the screen
 * periodically (so a run starts, jumps, crashes and restarts unattended), prints frame statistics every
 * five seconds and exits cleanly after the given time. <b>It plays the game, so always pass a throw-away
 * {@code -Duser.home}</b> or it writes into the real save files.
 */
final class PerfProbe extends LatoGame {

	private static final float TAP_EVERY = 1.6f;
	private static final float TAP_HOLD = 0.2f;
	private static final float REPORT_EVERY = 5f;

	private final float seconds;
	private GLProfiler profiler;

	private static final float SHOT_EVERY = Float.parseFloat(System.getProperty("lato.probe.every", "3"));
	/** -Dlato.probe.shots=<folder>: save a frame every few seconds, to check visuals. */
	private final String shotDir = System.getProperty("lato.probe.shots");
	private float sinceShot;
	private int shots;

	private long start;
	private long last;
	private float sinceTap;
	private boolean touching;

	private Screen screen;
	private int screenChanges;

	private int frames;
	private int slowFrames;
	private float windowTime;
	private float worst;
	private long draws;
	private long binds;

	PerfProbe(float seconds) {
		this.seconds = seconds;
	}

	@Override
	public void create() {
		profiler = new GLProfiler(Gdx.graphics);
		// -Dlato.probe.gl=false: no draw-call counting, so the fps numbers carry no profiling overhead
		if (!"false".equals(System.getProperty("lato.probe.gl")))
			profiler.enable();
		System.out.println("PROBE gpu=" + Gdx.graphics.getGLVersion().getRendererString() + " window="
				+ Gdx.graphics.getWidth() + "x" + Gdx.graphics.getHeight());
		super.create();
		start = last = System.nanoTime();
	}

	@Override
	public void render() {
		final long now = System.nanoTime();
		final float dt = (now - last) / 1e9f; // wall clock: getDeltaTime() is smoothed/capped
		last = now;

		tap(dt);
		profiler.reset();
		super.render();
		sinceShot += dt;
		if (shotDir != null && sinceShot >= SHOT_EVERY) {
			sinceShot = 0f;
			shot();
		}

		if (getScreen() != screen) {
			screen = getScreen();
			screenChanges++;
			System.out.println("PROBE screen " + screenChanges + " = " + name());
		}

		frames++;
		windowTime += dt;
		worst = Math.max(worst, dt);
		if (dt > 0.025f)
			slowFrames++;
		draws += profiler.getDrawCalls();
		binds += profiler.getTextureBindings();
		if (windowTime >= REPORT_EVERY)
			report();

		if ((now - start) / 1e9f >= seconds) {
			System.out.println("PROBE done screens=" + screenChanges);
			Gdx.app.exit();
		}
	}

	private void shot() {
		final Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(),
				Gdx.graphics.getBackBufferHeight());
		final FileHandle f = Gdx.files.absolute(shotDir + "/shot" + (++shots) + ".png");
		PixmapIO.writePNG(f, p, 6, true);
		p.dispose();
	}

	private void report() {
		final Runtime rt = Runtime.getRuntime();
		System.out.println(String.format(java.util.Locale.US,
				"PROBE stats screen=%s fps=%.1f worstMs=%.0f slowFrames=%d draws=%d texBinds=%d heapMB=%d", name(),
				frames / windowTime, worst * 1000f, slowFrames, draws / frames, binds / frames,
				(rt.totalMemory() - rt.freeMemory()) >> 20));
		frames = slowFrames = 0;
		windowTime = worst = 0f;
		draws = binds = 0;
	}

	private String name() {
		return screen == null ? "none" : screen.getClass().getSimpleName();
	}

	/**
	 * -Dlato.probe.taps="seconds,x,y;..." replaces the periodic taps with fixed ones, to visit particular
	 * screens. x and y are fractions of the window width and height, measured from the top left.
	 */
	private final String[] script = System.getProperty("lato.probe.taps") == null ? null
			: System.getProperty("lato.probe.taps").split(";");
	private int step;

	private boolean scrHeld; // a scripted press is down, waiting to be released

	private void scripted(InputProcessor in) {
		if (in == null || step >= script.length)
			return;
		final String[] t = script[step].split(",");
		final int x = (int) (Gdx.graphics.getWidth() * Float.parseFloat(t[1]));
		final int y = (int) (Gdx.graphics.getHeight() * Float.parseFloat(t[2]));
		final float now = (System.nanoTime() - start) / 1e9f;
		if (scrHeld) {
			// hold each press briefly before releasing it, so it reads as a real tap
			// (an instant down+up in one frame never lets the on-ground jump see the input)
			if (now >= Float.parseFloat(t[0]) + 0.12f) {
				in.touchUp(x, y, 0, Input.Buttons.LEFT);
				scrHeld = false;
				step++;
			}
			return;
		}
		if (now < Float.parseFloat(t[0]))
			return;
		in.touchDown(x, y, 0, Input.Buttons.LEFT);
		scrHeld = true;
	}

	/** One short press right of the centre, clear of the menu and pause buttons. */
	private void tap(float dt) {
		final InputProcessor in = Gdx.input.getInputProcessor();
		if (script != null) {
			scripted(in);
			return;
		}
		sinceTap += dt;
		if (in == null)
			return;
		final int x = (int) (Gdx.graphics.getWidth() * 0.86f);
		final int y = (int) (Gdx.graphics.getHeight() * 0.55f);
		if (!touching && sinceTap >= TAP_EVERY) {
			touching = true;
			sinceTap = 0f;
			in.touchDown(x, y, 0, Input.Buttons.LEFT);
		} else if (touching && sinceTap >= TAP_HOLD) {
			touching = false;
			in.touchUp(x, y, 0, Input.Buttons.LEFT);
		}
	}
}
