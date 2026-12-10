/*******************************************************************************
 * Copyright (C) 2023 Andreas Redmer <ar-lato@abga.be>
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/
package ardash.lato.terrain;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;

import ardash.lato.actors3.AbyssCollider;
import ardash.lato.actors3.CliffLeft;
import ardash.lato.actors3.CliffRight;
import ardash.lato.actors3.TerrainItem;
import ardash.lato.terrain.TerrainSeg.TSType;

/**
 * A straight gap: unlike an {@link Abyss} the terrain does not fall down
 * between the two sides - the edge you land on is at the same height as the
 * one you leave. The gap is only 75 % as wide as the one of an {@link Abyss}.
 */
public class Canyon extends Section {
	public Canyon() {
		add (new Vector2(0,0), new Vector2(10,3), Interpolation.smooth);
		add (new Vector2(10,-30), new Vector2(21.25f,-30), Interpolation.smooth, TSType.ABYSS);
		add (new Vector2(21.25f,3),new Vector2(40,1), Interpolation.smooth);

		// kills the performer when he falls into the gap: same 1 m overhang on both sides
		// and top 0.5 m below the landing edge as the abyss
		surroundingItems.add(new AbyssCollider(9, -30, 13.25f, 32.5f));
		// cliffs can't be attached perfectly to the edge, because the share renderer moves it slightly, especially when removing old items
		TerrainItem cliffLeft = new CliffLeft(3.90f,-27.695f); 
		surroundingItems.add(cliffLeft);
		// the right cliff is moved 3.75 m to the left (gap is narrower) and 8 m up (landing edge is higher)
		TerrainItem cliffRight = new CliffRight(17.75f,-27.4595f); 
		surroundingItems.add(cliffRight);
	}
}
