package ardash.lato.terrain;

import com.badlogic.gdx.math.MathUtils;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.math.Vector2;

import ardash.gdx.scenes.scene3d.Actor3D.Tag;
import ardash.lato.GameManager;
import ardash.lato.actors3.TerrainItem;

public class Section extends TerrainSegList {
	
	private static final long serialVersionUID = 2486525736803783478L;
	/**
	 * List of 3D Actors that are rendered behind the terrain.
	 */
	List<TerrainItem> surroundingItems = new ArrayList<TerrainItem>();

	public List<TerrainItem> getSurroundingItems() {
		return surroundingItems;
	}

	public void addOffsetToSurroundings(Vector2 offsetOfLastSection) {
		for (TerrainItem actor3d : surroundingItems) {
			actor3d.moveBy(offsetOfLastSection.x, offsetOfLastSection.y);
		}
	}
	
	public void addOffsetToSegList(Vector2 offsetOfLastSection) {
		final Vector2 offset = offsetOfLastSection;
		for (TerrainSeg ts : this) {
			ts.fromPoint.add(offset);
			ts.toPoint.add(offset);
		}
		updateSearchIndex();
	}
	
	void addSurroundingItem(TerrainItem ti)
	{
		surroundingItems.add(ti);
		if (ti instanceof ardash.lato.actors3.Farmhouse && ti.getZ() < 0f && ti.getZ() > -14f
				&& MathUtils.randomBoolean(0.5f))
			neighbour((ardash.lato.actors3.Farmhouse) ti);
		if (ti.getTag() == null)
		{
			// set missing tag based on Z value
			if (ti.getZ()>0)
				ti.setTag(Tag.FRONT);
			else if (ti.getZ()<0)
				ti.setTag(Tag.BACK);
			else
				ti.setTag(Tag.CENTER);
		}
	}
	
	/** Somebody at work beside their house. */
	private void neighbour(ardash.lato.actors3.Farmhouse house) {
		final ardash.lato.actors3.Prop person = com.badlogic.gdx.utils.Pools.obtain(ardash.lato.actors3.Prop.class);
		person.init();
		person.setUp(MathUtils.random(ardash.lato.meta.World.DIGGER, ardash.lato.meta.World.CHILD));
		// out by the track beside their house, on the same snow the rider is on
		final float beside = house.getX() + (MathUtils.randomBoolean() ? 1f : -1f) * MathUtils.random(2.6f, 3.8f);
		final float x = MathUtils.clamp(beside, firstX() + 0.5f, lastX() - 0.5f);
		person.translate(x, heightAt(x) - 0.12f, -0.1f);
		person.setTag(Tag.BACK);
		surroundingItems.add(person);
	}

	@Override
	public String toString() {
		return "|- "+first()+" ->"+last();
	}
	
	protected void validate() {
		if (!GameManager.DEBUG_RUNTIME_VALIDATION) 
			return;
		float fX = firstX();
		float lX = lastX();
		if ((int)fX != fX || (int)lX != lX) {
			throw new RuntimeException(String.format("Section %s of Type %s has no integer length, since it gose from %f to %f .", toString(), this.getClass().getSimpleName(), fX, lX));
		}
	}
	
}
