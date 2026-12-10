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

import ardash.gdx.scenes.scene3d.Actor3D.Tag;
import ardash.lato.actors3.Spruce;
import ardash.lato.actors3.Prop;
import ardash.lato.meta.World;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pools;

import ardash.lato.meta.PowerUps;
import ardash.lato.meta.Rules;
import ardash.lato.meta.Treasures;
import ardash.lato.actors3.Treasure;
import ardash.lato.actors3.Coin;
import ardash.lato.actors3.PowerUp;
import ardash.lato.actors3.Stone;
import ardash.lato.actors3.TerrainItem;
import ardash.lato.terrain.TerrainSeg.TSType;
import ardash.lato.terrain.distributors.CoinDistributor;
import ardash.lato.terrain.distributors.StoneDistributor;
import ardash.lato.terrain.distributors.TerrainItemDistributor;

/**
 * provides new randomised terrain following different generation-strategies.
 * Supplies, shape of the ground, trees, houses, villages, forests, grind lines, ramps, stones etc.
 * @author z
 *
 */
public class TerrainManager {
	
	public interface TerrainListener {
		void onNewSectionCreated(Section s);
	}
	
	/**
	 * List of all sections of the current terrain. Will be truncated, when a new round starts.
	 * Appends new items but does not delete first items in the beginning, so we an look back of what we have passed in the current round.
	 */
	List<Section> sections = new ArrayList<Section>();
	
	List<TerrainListener> listeners = new ArrayList<TerrainManager.TerrainListener>();
	
	private TerrainItemDistributor cd = new CoinDistributor();
	private TerrainItemDistributor sd = new StoneDistributor();
	
	// screenshot runs only: "-Dlato.probe.powers=6,7" puts exactly these kinds on every section, in turn
	private static final String FORCE_POWERS = System.getProperty("lato.probe.powers");
	private final PowerUps.Spawner powerSpawner = new PowerUps.Spawner();
	private static int forced; // carries on over restarts, so short runs still see every kind

	// screenshot runs only, like the one for power-ups: "-Dlato.probe.treasures=0,1,2,3"
	private static final String FORCE_TREASURES = System.getProperty("lato.probe.treasures");
	private static int forcedTreasure;
	private Treasures.Drops drops;
	private Treasures treasures;

	/** The treasures of this run, and what the player already has of them. */
	public void setTreasures(Treasures.Drops runDrops, Treasures collection) {
		drops = runDrops;
		treasures = collection;
	}

	/** Put the gem, letter, key or chest that is due on this section. */
	private void addTreasure(Section s) {
		if (drops == null)
			return;
		int type;
		float height = 2.0f; // on the jump path
		if (FORCE_TREASURES != null) {
			final String[] types = FORCE_TREASURES.split(",");
			type = Integer.parseInt(types[forcedTreasure++ % types.length].trim());
			height = 0.7f;
		} else {
			type = drops.pick(treasures.keys() > 0, MathUtils.random());
		}
		if (type < 0)
			return;
		final float lo = s.firstX() + 1f;
		final float x = MathUtils.random(lo, Math.max(lo, s.lastX() - 1f));
		final Treasure t = Pools.get(Treasure.class).obtain();
		t.init();
		t.setUp(type, treasures.currentSet(), treasures.missingLetter(MathUtils.random()));
		t.setPosition(x, 0f);
		t.moveBy(0f, s.heightAt(x) + height);
		s.surroundingItems.add(t);
	}

	private World world = new World();

	/** Trees and living things of the land this section lies in; all behind the track. */
	private void addScenery(Section s, final float offsetX) {
		final float lo = s.firstX() + 1f, hi = Math.max(lo, s.lastX() - 1f);
		final int biome = World.biomeAt(offsetX);
		for (int i = World.trees(biome); i > 0; i--) {
			final Spruce tree = new Spruce();
			final float x = MathUtils.random(lo, hi);
			tree.translate(x, s.heightAt(x) + MathUtils.random(-7f, -3f), MathUtils.random(-4f, -1.5f));
			tree.setTag(Tag.BACK);
			s.surroundingItems.add(tree);
		}
		final float x = MathUtils.random(lo, hi);
		final int kind = world.propAt(offsetX + x, MathUtils.random());
		if (kind == World.NONE)
			return;
		final int herd = World.herd(kind, MathUtils.random());
		final float apart = kind == World.BIRD ? 0.8f : 1.9f;
		for (int i = 0; i < herd; i++) {
			final float at = MathUtils.clamp(x + (i - herd / 2) * apart + MathUtils.random(-0.3f, 0.3f), lo, hi);
			final Prop prop = Pools.get(Prop.class).obtain();
			prop.init();
			prop.setUp(kind);
			prop.translate(at, s.heightAt(at) - 0.12f, -0.05f - MathUtils.random(0.1f));
			s.surroundingItems.add(prop);
		}
	}

	public PowerUps.Spawner getPowerSpawner() {
		return powerSpawner;
	}

	public TerrainManager() {
		reset();
	}

	// TODO dont reset, make a new one
	private void reset() {
		for (Section section : sections) {
			for (TerrainItem ti : section.surroundingItems) {
				Pools.free(ti);
			}
		}
		sections.clear();
		listeners.clear();
		world = new World();
		cd.reset();
		sd.reset();
	}

	/** Where the ground made so far begins. */
	public float startX() {
		return sections.isEmpty() ? 0f : sections.get(0).firstX();
	}

	/** The first x at or after {@code x} that has solid ground under and well ahead of it. */
	public float safeX(float x) {
		for (Section section : sections)
			for (TerrainSeg seg : section)
				if (seg.type == TSType.ABYSS && x > seg.fromPoint.x - 14f && x < seg.toPoint.x + 3f)
					x = seg.toPoint.x + 3f;
		return x;
	}

	public Section getLastSection() {
		if (sections.isEmpty())
			throw new RuntimeException("there are no terrain sections yet");
		return sections.get(sections.size()-1);
	}

	public void createNewSection() {
		System.out.println("NEW SEGMENT");
		System.gc();
		Section s;
		if (sections.isEmpty())
		{
			s = new HomeHill();
			sections.add(s);
		}
		else
		{
			// dynamic difficulty: ramp up hazard frequency with distance travelled so the run
			// starts gentle and gets harder. d: 0 near the start, 1 after ~2.5 km (then capped).
			final float dist = this.getLastSection().last().x;
			final float d = MathUtils.clamp(dist / 2500f, 0f, 1f);
			s = new Downer();
			if (MathUtils.randomBoolean(0.10f + 0.08f * d))
				s = new SteepDowner();
			if (MathUtils.randomBoolean(0.1f))
				s = new Hill();
			if (MathUtils.randomBoolean(0.10f + 0.06f * d))
				s = new Canyon();
			if (MathUtils.randomBoolean(0.20f + 0.08f * d))
				s = new Abyss();
			if (MathUtils.randomBoolean(0.1f))
				s = new Village();
			final Vector2 offset = this.getLastSection().last();
			
			// the type and size of the new sections is now final
			
			final float offsetX = offset.x;
			addCoinsAndStones(s, offsetX);
			s.addOffsetToSurroundings(offset);
			s.addOffsetToSegList(offset);
			sections.add(s);
		}
		
		for (TerrainListener listener : listeners) {
			listener.onNewSectionCreated(s);
			s.validate();
		}
	}

	private void addCoinsAndStones(Section s, final float offsetX) {
		Set<Integer> itemsToDelete = new HashSet<>();
		// put some coins on the new section, if there are coins planned for it
		{
			SortedMap<Integer, TerrainItemType> plannedCoinsInRange = cd.getItemsInRange((int)(s.firstX()+offsetX), MathUtils.ceil(s.lastX()+offsetX));
			// collect the planned coin x's (sorted) so consecutive runs can be shaped into flowing jump-arcs
			final java.util.List<Integer> coinXs = new java.util.ArrayList<Integer>();
			for (int plannedCoinX : plannedCoinsInRange.keySet()) {
				if (plannedCoinsInRange.get(plannedCoinX) != TerrainItemType.COIN) {
					continue;
				}
				itemsToDelete.add(plannedCoinX);
				coinXs.add(plannedCoinX);
			}
			// walk the x's, group consecutive integers into one run, and arc each run: ends hug the surface
			// (ride-collectable), the middle lifts into a reachable hop — a choreographed "coin line" feel
			int runStart = 0;
			while (runStart < coinXs.size()) {
				int runEnd = runStart;
				while (runEnd + 1 < coinXs.size() && coinXs.get(runEnd + 1) == coinXs.get(runEnd) + 1)
					runEnd++;
				final int runLen = runEnd - runStart + 1;
				for (int j = 0; j < runLen; j++) {
					final int plannedCoinX = coinXs.get(runStart + j);
					final Coin cti = Pools.get(Coin.class).obtain();
					cti.init();
					// the top of a long arc takes a hop to reach, so it is often worth more
					if (runLen >= 4 && j == runLen / 2 && MathUtils.randomBoolean(0.6f))
						cti.setKind(runLen >= 6 && MathUtils.randomBoolean(0.3f) ? Rules.COIN_AURORA : Rules.COIN_ICE);
					// the CTI are created with a wider view (absolute X correct); move back + ride the surface + arc
					cti.setPosition(plannedCoinX, 0.7f + coinArcOffset(j, runLen));
					cti.moveBy(-offsetX, 0);
					cti.moveBy(0, s.heightAt(cti.getX()));
					s.surroundingItems.add(cti);
				}
				runStart = runEnd + 1;
			}
		}
		
		// put some stones on the new section, if there are stones planned for it
		{
			SortedMap<Integer, TerrainItemType> plannedStonesInRange = sd.getItemsInRange((int)(s.firstX()+offsetX), MathUtils.ceil(s.lastX()+offsetX));
			for (int plannedStoneX : plannedStonesInRange.keySet()) {
				if (plannedStonesInRange.get(plannedStoneX) != TerrainItemType.STONE) {
					continue;
				}
				itemsToDelete.add(plannedStoneX);
				final Stone cti = Pools.get(Stone.class).obtain();
//					cti.init(); // TODO does stone need no init ?
				// the CTI are being created with a wider view, so they already have the absolute X value correct: now move them back
				cti.setPosition(plannedStoneX, -0.5f);
				cti.moveBy(-offsetX, 0);
				cti.moveBy(0, s.heightAt(cti.getX()));
				s.surroundingItems.add(cti);
				addCoinsAboveStones(s, cti);
			}				
			
			// delete is fromt the distributors rangemap
			for (Integer integer : itemsToDelete) {
				plannedStonesInRange.remove(integer);
			}
		}

		addTreasure(s);
		addScenery(s, offsetX);

		// now and then float a power-up orb over this section
		final float lo = s.firstX() + 2f;
		final float localX = MathUtils.random(lo, Math.max(lo, s.lastX() - 2f));
		int kind;
		float height = 2.4f; // floats above the surface, grabbable on a bump or a jump
		if (FORCE_POWERS != null) { // low enough to ride through
			final String[] kinds = FORCE_POWERS.split(",");
			kind = Integer.parseInt(kinds[forced++ % kinds.length].trim());
			height = 0.7f;
		} else {
			kind = powerSpawner.pick(MathUtils.random(), MathUtils.random());
		}
		if (kind >= 0) {
			final PowerUp pu = Pools.get(PowerUp.class).obtain();
			pu.init();
			pu.setKind(kind);
			pu.setPosition(localX, 0f);
			pu.moveBy(0f, s.heightAt(localX) + height);
			s.surroundingItems.add(pu);
		}
	}

	/**
	 * Vertical offset (metres above the base hover) for coin index {@code j} in a run of {@code runLen}
	 * consecutive coins — a shallow parabolic jump-arc. Short runs (&lt;3) stay flat on the surface so they
	 * remain collectable while riding; longer runs bow upward in the middle (capped to a reachable ~1.6 m)
	 * so the line invites a hop and reads as a choreographed arc. Both ends sit at 0 (surface level).
	 */
	private float coinArcOffset(int j, int runLen) {
		if (runLen < 3)
			return 0f;
		final float p = (float) j / (runLen - 1); // 0..1 across the run
		final float parab = 4f * p * (1f - p);    // 0 at the ends, 1 at the centre
		final float peak = Math.min(1.6f, 0.3f * runLen); // taller/wider for longer runs, capped reachable
		return peak * parab;
	}

	private void addCoinsAboveStones(Section s, final Stone stone) {
		// only in 30% of the stones,there shall be coins floating above it
		final boolean putCoinsAboveStone = MathUtils.randomBoolean(0.30f);
		if (!putCoinsAboveStone)
			return;
		
		final int randomPatternIndex = MathUtils.random(1, 3);
		final float heightOverStone = MathUtils.random(0.3f, 4.0f)+2.2f;
		switch (randomPatternIndex) {
		case 1:
			// 1 coin over stone
			{
				final Coin coin = Pools.get(Coin.class).obtain();
				coin.init();
				coin.setPosition(stone.getX(), stone.getY());
				coin.moveBy(1f, heightOverStone);
				coin.setKind(Rules.COIN_ICE); // a lone coin over a rock: the risk pays
				s.surroundingItems.add(coin);
			}
			break;

		case 2:
			// 3 coins over stone
			for (int i =0; i<3 ; i++) {
				final Coin coin = Pools.get(Coin.class).obtain();
				coin.init();
				coin.setPosition(stone.getX(), stone.getY());
				coin.moveBy(i, heightOverStone);
				s.surroundingItems.add(coin);
			}
			break;

		case 3:
			// 6 coins over stone
			for (int i =0; i<3 ; i++) {
				final Coin coin = Pools.get(Coin.class).obtain();
				coin.init();
				coin.setPosition(stone.getX(), stone.getY());
				coin.moveBy(i, heightOverStone);
				s.surroundingItems.add(coin);
			}
			for (float i =0.5f; i<2 ; i+=0.5f) {
				final Coin coin = Pools.get(Coin.class).obtain();
				coin.init();
				coin.setPosition(stone.getX(), stone.getY());
				coin.moveBy(i, (i == 1.0f ? 1f : 0.5f) +heightOverStone );
				if (i == 1.0f)
					coin.setKind(Rules.COIN_ICE); // the crown of the cluster
				s.surroundingItems.add(coin);
			}
			break;
		default:
			break;
		}
	}
	
	public void addListener(TerrainListener listener) {
		this.listeners.add(listener);
	}
	
	public List<Section> getSections() {
		return sections;
	}

}
