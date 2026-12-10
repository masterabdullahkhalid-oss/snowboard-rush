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

import com.badlogic.gdx.physics.box2d.Contact;
import com.badlogic.gdx.physics.box2d.ContactImpulse;
import com.badlogic.gdx.physics.box2d.Manifold;

import ardash.lato.actors.Performer;

/**
 * Detects when the Performer's physics body touches (or leaves) the ground,
 * in order to let him land.
 */
public class ContactListener implements com.badlogic.gdx.physics.box2d.ContactListener {

	@Override
	public void beginContact(Contact contact) {
		final Object uda = contact.getFixtureA().getUserData();
		final Object udb = contact.getFixtureB().getUserData();
		if (uda instanceof Performer) {
			Performer p = (Performer) uda;
			p.currentContacts++;
			// land only after being in the air for a while (otherwise the first contact right
			// after jumping or a tiny bounce would be registered as landing)
			if (p.getTimeInState() >= 0.1f)
				p.land();
		}
		if (udb instanceof Performer) {
			Performer p = (Performer) udb;
			p.currentContacts++;
			if (p.getTimeInState() >= 0.1f)
				p.land();
		}
	}

	@Override
	public void endContact(Contact contact) {
		final Object uda = contact.getFixtureA().getUserData();
		final Object udb = contact.getFixtureB().getUserData();
		if (uda instanceof Performer) {
			Performer p = (Performer) uda;
			p.currentContacts--;
		}
		if (udb instanceof Performer) {
			Performer p = (Performer) udb;
			p.currentContacts--;
		}
	}

	@Override
	public void preSolve(Contact contact, Manifold oldManifold) {
	}

	@Override
	public void postSolve(Contact contact, ContactImpulse impulse) {
	}

}
