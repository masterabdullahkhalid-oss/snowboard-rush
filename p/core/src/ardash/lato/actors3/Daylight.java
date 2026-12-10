package ardash.lato.actors3;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;

/** The colour painted things take from the sky of the moment, so they change with the hour like the rest. */
public final class Daylight {

	private Daylight() {
	}

	/** Write into {@code out} the tint for now; {@code night} 0..1 cools and darkens it further. */
	public static void tint(Environment sky, Color out, float night) {
		out.set(Color.WHITE);
		final ColorAttribute light = sky == null ? null : (ColorAttribute) sky.get(ColorAttribute.AmbientLight);
		if (light != null)
			out.lerp(light.color.r, light.color.g, light.color.b, 1f, 0.45f);
		out.lerp(0.46f, 0.52f, 0.78f, 1f, night * 0.7f);
		out.a = 1f;
	}
}
