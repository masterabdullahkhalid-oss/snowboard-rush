/*******************************************************************************
 * Copyright (C) 2020-2023 Andreas Redmer <ar-lato@abga.be>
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

package ardash.lato;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;

import ardash.gdx.scenes.scene3d.pooling.PoolsManager;
import ardash.lato.screens.SplashScreen;

public class LatoGame extends Game {
	public GameManager gm;

    @Override
    public void create () {
    	// bring the save up to date and repair it before anything reads it
    	for (String note : ardash.lato.meta.SaveSchema.open(new ardash.lato.utils.PrefsStore()))
    		com.badlogic.gdx.Gdx.app.log("save", note);
    	PoolsManager.init();
    	gm = new GameManager(this);
    	ardash.lato.utils.Analytics.sessionStart(); // P10
    	setScreen(new SplashScreen(gm));
    }

    @Override
    public void setScreen(Screen screen) {
    	super.setScreen(screen);
    	System.gc();
    }
    
    @Override
    public void dispose () {
    	super.dispose();
    	screen.dispose();
		ardash.lato.ui.StrokePen.disposeShared();
		ardash.lato.ui.CoinArt.disposeShared();
		ardash.lato.ui.PowerArt.disposeShared();
		ardash.lato.ui.TreasureArt.disposeShared();
		ardash.lato.ui.RiderLook.disposeShared();
		ardash.lato.ui.PropArt.disposeShared();
		ardash.lato.ui.HouseArt.disposeShared();
		ardash.lato.utils.Ambience.disposeShared();
		A.dispose();
	}
}
