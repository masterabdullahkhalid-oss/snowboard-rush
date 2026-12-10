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
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pools;

import ardash.lato.actors3.AbyssCollider;
import ardash.lato.actors3.CliffLeft;
import ardash.lato.actors3.CliffRight;
import ardash.lato.actors3.Coin;
import ardash.lato.actors3.TerrainItem;
import ardash.lato.terrain.TerrainSeg.TSType;

/**
 * A deep abyss: the terrain falls straight down, leaving a gap with a far
 * below floor that has no physical ground, so the performer can fall into it.
 */
public class Abyss extends Section {
	public Abyss() {
		add (new Vector2(0,0), new Vector2(10,3), Interpolation.smooth);
		add (new Vector2(10,-30), new Vector2(25,-30), Interpolation.smooth, TSType.ABYSS);
		add (new Vector2(25,-5),new Vector2(40,-7), Interpolation.smooth);
	// TODO add cliff-sides
		// TODO add fog in bottom
		// TODO 
		
		// note: we can't use the collider to show fog
		surroundingItems.add(new AbyssCollider(9, -30, 17, 24.5f));
		// cliffs can't be attached perfectly to the edge, because the share renderer moves it slightly, especially when removing old items
		TerrainItem cliffLeft = new CliffLeft(3.90f,-27.695f); 
		surroundingItems.add(cliffLeft);
		TerrainItem cliffRight = new CliffRight(21.50f,-35.4595f); 
		surroundingItems.add(cliffRight);
		// TODO don't do culling the t segments when an abyss is on the screen

		// for a certain percentage of all abysses put a large array of coins above
		final boolean putCoinsAboveAbyss = MathUtils.randomBoolean(0.4f);
		if (!putCoinsAboveAbyss)
			return;

		final float centerXofAbyss = 17.5f;
		final int amountOfCoins = 15;
		float xOfCoin = centerXofAbyss;
		float yOfCoin = 7f;
		for (int i =0; i<amountOfCoins ; i++) {
			final Coin coin = Pools.get(Coin.class).obtain();
			coin.init();
			if (i == 0)
				coin.setKind(ardash.lato.meta.Rules.COIN_AURORA); // the highest coin over the canyon
			coin.setPosition(xOfCoin, yOfCoin);
			surroundingItems.add(coin);
			xOfCoin+=1;
			
			switch (i) {
			case 0:
				yOfCoin-=1f;
				xOfCoin=centerXofAbyss-0.5f;
				break;
			case 2:
				yOfCoin-=1f;
				xOfCoin=centerXofAbyss-1.0f;
				break;
			case 5:
				yOfCoin-=1f;
				xOfCoin=centerXofAbyss-1.5f;
				break;
			case 9:
				yOfCoin-=1f;
				xOfCoin=centerXofAbyss-2.0f;
				break;

			default:
				break;
			}
		}

	}
}
