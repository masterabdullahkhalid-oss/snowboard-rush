package com.badlogic.gdx.graphics.glutils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.ShortArray;

public class AdvShapeRenderer extends ShapeRenderer {
	EarClippingTriangulator ear = new EarClippingTriangulator();

	/**
	 * Fills the area under a surface polyline with a vertical gradient, so the snow
	 * no longer looks like one flat colour: a {@code band}-meter bright-to-deep
	 * gradient right under the surface (gives the crest a lit edge and depth),
	 * then a solid {@code deep} fill down to {@code bottomY} (off-screen).
	 *
	 * @param surface x0,y0,x1,y1,... ; only the first {@code count} floats are used
	 * @param count   number of valid floats in {@code surface} (must be even)
	 * @param band    gradient height in world units (meters) just below the surface
	 * @param bottomY world Y of the bottom edge of the solid fill (far below screen)
	 * @param top     colour at the surface crest (bright)
	 * @param deep    colour at/below the gradient band (darker, cooler)
	 */
	public void filledTerrain(float[] surface, int count, float band, float bottomY, Color top, Color deep) {
		if (getCurrentType() != ShapeType.Filled)
			throw new GdxRuntimeException("Must call begin(ShapeType.Filled)");
		for (int i = 0; i + 3 < count; i += 2) {
			final float x1 = surface[i],     y1 = surface[i + 1];
			final float x2 = surface[i + 2], y2 = surface[i + 3];
			final float b1 = y1 - band,      b2 = y2 - band;
			// bright-to-deep gradient band just under the surface
			triangle(x1, y1, x2, y2, x2, b2, top, top, deep);
			triangle(x1, y1, x2, b2, x1, b1, top, deep, deep);
			// solid deep fill below the band, down to the (off-screen) bottom
			triangle(x1, b1, x2, b2, x2, bottomY, deep, deep, deep);
			triangle(x1, b1, x2, bottomY, x1, bottomY, deep, deep, deep);
		}
	}

	public void polygon(float[] vertices, int offset, int count)
	{
	    if (getCurrentType() != ShapeType.Filled && getCurrentType() != ShapeType.Line)
	        throw new GdxRuntimeException("Must call begin(ShapeType.Filled) or begin(ShapeType.Line)");
	    if (count < 6)
	        throw new IllegalArgumentException("Polygons must contain at least 3 points.");
	    if (count % 2 != 0)
	        throw new IllegalArgumentException("Polygons must have an even number of vertices.");

//	    check(getCurrentType(), null, count);  // TODO shall we make this checked again?

	    final float firstX = vertices[0];
	    final float firstY = vertices[1];
	    if (getCurrentType() == ShapeType.Line)
	    {
	        for (int i = offset, n = offset + count; i < n; i += 2)
	        {
	            final float x1 = vertices[i];
	            final float y1 = vertices[i + 1];

	            final float x2;
	            final float y2;

	            if (i + 2 >= count)
	            {
	                x2 = firstX;
	                y2 = firstY;
	            } else
	            {
	                x2 = vertices[i + 2];
	                y2 = vertices[i + 3];
	            }

	            getRenderer().color(getColor());
	            getRenderer().vertex(x1, y1, 0);
	            getRenderer().color(getColor());
	            getRenderer().vertex(x2, y2, 0);

	        }
	    } else
	    {
	        ShortArray arrRes = ear.computeTriangles(vertices);

	        for (int i = 0; i < arrRes.size - 2; i = i + 3)
	        {
	            float x1 = vertices[arrRes.get(i) * 2];
	            float y1 = vertices[(arrRes.get(i) * 2) + 1];

	            float x2 = vertices[(arrRes.get(i + 1)) * 2];
	            float y2 = vertices[(arrRes.get(i + 1) * 2) + 1];

	            float x3 = vertices[arrRes.get(i + 2) * 2];
	            float y3 = vertices[(arrRes.get(i + 2) * 2) + 1];

	            this.triangle(x1, y1, x2, y2, x3, y3);
	        }
	    }
	}
	
	
	/** Draws a polygon in the x/y plane using {@link ShapeType#Line}. The vertices must contain at least 3 points (6 floats x,y). */
	public void polygonz (float[] vertices, int offset, int count) {
		if (count < 6) throw new IllegalArgumentException("Polygons must contain at least 3 points.");
		if (count % 2 != 0) throw new IllegalArgumentException("Polygons must have an even number of vertices.");

//		check(ShapeType.Line, null, count);
		float colorBits = getColor().toFloatBits();
//		float colorBits = Color.GREEN.toFloatBits();
		float firstX = vertices[0];
		float firstY = vertices[1];

		for (int i = offset, n = offset + count; i < n; i += 2) {
			float x1 = vertices[i];
			float y1 = vertices[i + 1];

			float x2;
			float y2;

			if (i + 2 >= count) {
				x2 = firstX;
				y2 = firstY;
			} else {
				x2 = vertices[i + 2];
				y2 = vertices[i + 3];
			}
			final ImmediateModeRenderer renderer = getRenderer();
			renderer.color(colorBits);
			renderer.vertex(x1, y1, 0);
			renderer.color(colorBits);
			renderer.vertex(x2, y2, 0);
		}
	}

	/** @see #polygon(float[], int, int) */
	public void polygonz (float[] vertices) {
		polygonz(vertices, 0, vertices.length);
	}

}
