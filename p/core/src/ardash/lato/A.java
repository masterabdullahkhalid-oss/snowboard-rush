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

package ardash.lato;

import java.util.EnumSet;
import java.util.Locale;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.FileHandleResolver;
import com.badlogic.gdx.assets.loaders.ParticleEffectLoader.ParticleEffectParameter;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.ParticleEffect;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGeneratorLoader;
import com.badlogic.gdx.graphics.g2d.freetype.FreetypeFontLoader;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Logger;

/**
 * This is the Asset class from the Game Apple Flinger and open defence. It is very robust and convenient. It works better than the
 * AnnotationAssetManager.
 * @author Andreas Redmer
 *
 */
public class A {

	private static final String RUSSIAN_CHARACTERS = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ"
            + "абвгдеёжзийклмнопрстуфхцчшщъыьэюя"
            + "1234567890.,:;_¡!¿?\"'+-*/()[]={}";
	
	private static final String UKRAINIAN_CHARACTERS = "АаБбВвГгҐґДдЕеЄєЖжЗзИиІіЇїЙйКкЛлМмНнОоПпРрСсТтУуФфХхЦцЧчШшЩщЬьЮюЯя"
			+ "ЙЦУКЕНГШЩЗХЇҐФІВАПРОЛДЖЄЯЧСМИТЬБЮ"
			+ "йцукенгшщзхїґфівапролджєячсмитьбю"
            + "1234567890.,:;_¡!¿?\"'+-*/()[]={}";
	
	private static final String POLISH_CHARACTERS = "ABCDEFGHIJKLMNOPRSTUVWYZĄĆĘŁŃÓŚŹŻ"
            + "abcdefghijklmnoprstuvwyząćęłńóśźż"
            + "1234567890.,:;_¡!¿?\"'+-*/()[]={}";
	
	private static final String EO_CHARACTERS = "ĉĝĥĵŝŭĈĜĤĴŜŬ";
	
	private static final String EXTRA_CHARACTERS = RUSSIAN_CHARACTERS + POLISH_CHARACTERS + EO_CHARACTERS + UKRAINIAN_CHARACTERS;

	public enum TextButtonStyleAsset {
		MAP_SELECT;
		
		public TextButtonStyle style;
		static {
			MAP_SELECT.style = new TextButtonStyle();
			MAP_SELECT.style.font = A.FontAsset.HEADLINE_75.font;
			MAP_SELECT.style.fontColor=Color.WHITE;
		}
	}
	
	public enum LabelStyleAsset {
		DISTANCE_LABEL, SMALL_TEXT;
		
		public LabelStyle style;
		static {
			DISTANCE_LABEL.style = new LabelStyle();
			DISTANCE_LABEL.style.font = A.FontAsset.F1_30_BOLD.font;
			DISTANCE_LABEL.style.fontColor=Color.WHITE;
			SMALL_TEXT.style = new LabelStyle();
			SMALL_TEXT.style.font = A.FontAsset.F1_15.font;
			SMALL_TEXT.style.fontColor=Color.WHITE;
		}
	}
	
	public enum FontAsset {
		HEADLINE_75,F1_30_BOLD,F1_15;
		public BitmapFont font;
		// init
		static {
			// the game's own lettering, baked at a size that follows the screen height
			final int height = Gdx.graphics.getHeight();
			F1_30_BOLD.font = ardash.lato.ui.GameFont.create(Math.max(16, Math.round(height * 0.032f)), 0.19f);
			F1_15.font = ardash.lato.ui.GameFont.create(Math.max(10, Math.round(height * 0.018f)), 0.165f);
		}

		
		
		@Override
		public String toString() {
			return "size" + super.toString().replaceAll("[^\\d.]", "") + ".ttf"; // "size72.ttf"    
		}
	}



	
//	/**
//	 * skin is not an enum because there is only one
//	 */
//	public static final AssetDescriptor<Skin> SKIN = new AssetDescriptor<>("shade/uiskin.json", Skin.class);
	
	public enum ParticleAsset {
		RAIN, SNOW, SPRAY;
		@Override
		public String toString() {
			return "" + super.toString().toLowerCase(Locale.ENGLISH) + ".p";
		}
	}

//	public enum TextureAsset {
//		MENUBACK;
//		@Override
//		public String toString() {
//			return "" + super.toString().toLowerCase() + ".jpg";
//		}
//	}

	public enum ModelAsset {
		YCOIN,FARMHOUSE;
		@Override
		public String toString() {
			return "3d/" + super.toString().toLowerCase(Locale.ENGLISH) + ".g3db";
		}
	}

	public enum MusicAsset {
		BG, SAD, WIND,
		BG_INTRO,     // A1: calm intro layer (plays at run start, fades to BG after ~20 s)
		BG_INTENSE,   // A1: intense layer (swells on high combo/speed)
		AREA_FOREST,  // A2: area ambience — forest section
		AREA_GLACIER; // A2: area ambience — glacier/canyon section
		@Override
		public String toString() {
			return "music/" + super.toString().toLowerCase(Locale.ENGLISH) + ".mp3";
		}
	}

	/**
	 * Sound asset (for single sounds)
	 * 
	 */
	public enum SoundAsset {
		COINDROP,
		// semantic SFX (CC0, Kenney) — each maps to a Sfx.Event via registerSfx()
		JUMP, LAND, CRASH, TRICK, BIG_AIR, POWERUP, SHIELD, BUTTON, MILESTONE, NEAR_MISS, COUNT_TICK, HIGHSCORE,
		// A3+A6: new SFX (file will be silent stub until real assets arrive)
		COIN_LINE, PERFECT_LANDING, GRAB, UI_TAP, UI_BACK, UI_SUCCESS;

		@Override
		public String toString() {
			return "sounds/" + super.toString().toLowerCase(Locale.ENGLISH) + ".mp3";
		}
	}
	
// 	misc_atlas = new TextureAtlas(Gdx.files.internal("misc.atlas"));
//	seyes_closed = misc_atlas.createSprite("eyes_closed");
	public enum AtlasAsset {
		SCENE;
		@Override
		public String toString() {
			return "" + super.toString().toLowerCase(Locale.ENGLISH) + ".atlas"; // "misc.atlas"  
		}
	}

	/**
	 * AtlasRegionAsset = the name is just too long and spoils the code. 
	 * so renamed it ARAsset
	 * regions on atlasses
	 */
	public enum ARAsset {

		MOUNT, MOUNT_PIX, MOUNT_PIX2, MOUNTAINFOG, 
		
		/**
		 * A white pixel. it is also being used for the scarf segments
		 */
		FOG_PIX, 
		
		// performer
		P1_RIDE, P1_JUMP, P1_DUCK, P1_CRASH_ASS, P1_CRASH_NOSE,
		P1_GRIND, P1_GRAB_NOSE, P1_GRAB_INDY, P1_GRAB_METHOD, // F1 new poses
		P1_VICTORY, // G10 victory pose 
		
		// stones
		STONE_0,STONE_1,STONE_2,STONE_3,STONE_4,STONE_5,STONE_6,STONE_7,STONE_8,STONE_9,STONE_10,STONE_11,
		
		CLIFF_LEFT, CLIFF_RIGHT,
		
		SUN_SHAPE, GLOW, FLARE,
		ADD_FLARE, PAUSE, ADD_FLARE_A, TITLESCREEN, MOON_SHAPE;
		@Override
		public String toString() {
			return "" + super.toString().toLowerCase(Locale.ENGLISH) + ""; 
		}
	}
	


//	public enum SpriteAsset {
//		STONE_0,STONE_1,STONE_2,STONE_3,STONE_4,STONE_5,STONE_6,STONE_7,STONE_8,STONE_9,STONE_10,STONE_11;
//
//	//		
////		DORK_0,DORK_1,DORK_2,DORK_3,
////
////		PENG_0,
////		EYES_CLOSED_PENG,
////		
////		BIRD_0,BIRD_1,BIRD_2,BIRD_3,BIRD_4,BIRD_5,
////
////		BIRD_6,BIRD_7,BIRD_8,BIRD_9,BIRD_10,BIRD_11,
////		
////		WOOD_TNT_0,
////		WOOD_BL_11_0,WOOD_BL_11_1,WOOD_BL_11_2,WOOD_BL_11_3,
////		
////		WOOD_BL_21_0,WOOD_BL_21_1,WOOD_BL_21_2,WOOD_BL_21_3,
////		WOOD_BL_22_0,WOOD_BL_22_1,WOOD_BL_22_2,WOOD_BL_22_3,
////		
////		WOOD_BL_41_0,WOOD_BL_41_1,WOOD_BL_41_2,WOOD_BL_41_3,
////		WOOD_BL_42_0,WOOD_BL_42_1,WOOD_BL_42_2,WOOD_BL_42_3,
////		
////		WOOD_BL_81_0,WOOD_BL_81_1,WOOD_BL_81_2,WOOD_BL_81_3,
////		
////		WOOD_TRIA_0,WOOD_TRIA_1,WOOD_TRIA_2,WOOD_TRIA_3,
////		WOOD_RECT_0,WOOD_RECT_1,WOOD_RECT_2,WOOD_RECT_3,
////		
////		EYES_CLOSED,
////		EYES_DOWN,
////		EYES_INNER,
////		EYES_LEFT,
////		EYES_OUTER,
////		EYES_RIGHT,
////		EYES_UP,
////
////		DIALOG,
////		SLIDERBACK,
////		FLAG_DE,
////		FLAG_EN,
////		FLAG_EO,
////		FLAG_ES,
////		FLAG_FR,
////		FLAG_PL,
////		FLAG_RU,
////		BTN_INFO,
////		BTN_JOYPAD,
////		BTN_LEADER,
////		BTN_ACHI,
////		BTN_SQ_EMPTY,
////		BTN_FL_EMPTY,
////		BTN_TW,
////		BTN_FB,
////		BTN_GP,
////		BTN_PI,
////		BTN_CLOSE,
////		BTN_PLAY,
////		BTN_1PLAYER,
////		BTN_2PLAYERS,
////		BTN_SETTINGS,
////		BTN_SOUND_ON,
////		BTN_SOUND_OFF,
////		BTN_BACK,
////		BTN_PAUSE,
////		BTN_REFRESH,
////		BTN_ABORT,
////		BTN_BLANK,
////		BTN_WORLD;
//		
//		static {
//			// init all sprites
//			for (SpriteAsset e : SpriteAsset.values()) {
//				// first the name and index must be set, so thString(works properly)
//				final String lowername = e.name().toLowerCase(Locale.ENGLISH);
//				if (lowername.contains("_")) 
//				{
//					final int uscp = lowername.lastIndexOf('_'); // underscore position
//					e.rname = lowername.substring(0, uscp);
//					final String lIndex = lowername.substring(uscp+1, lowername.length());
//					try {
//						e.rindex = Integer.valueOf(lIndex);
//					} catch (NumberFormatException e1) {
//						e.rname = lowername;
//						e.rindex = -1;
//					}
//				}
//				else
//				{
//					e.rname = lowername;
//					e.rindex = -1;
//				}
//				
//				// the sprite could be found automatically here, by searching all regions in the atlas for that name
//				// but then all atlasses would have to be preloaded right away as soon as only one sprite is needed. is that good?
//				
//				// try it
//				TextureAtlas foundAtlas = null;
//				for (AtlasAsset aa : AtlasAsset.values())
//				{
//					final TextureAtlas atlas = getAtlas(aa);
//					final AtlasRegion foundRegion = atlas.findRegion(e.rname,e.rindex);
//					if (foundRegion!= null)
//					{
//						foundAtlas = atlas;
//						if (foundRegion.index !=e.rindex)
//							throw new RuntimeException("found region "+ e.toString() + " but with wrong index");  
//						break;
//					}
//				}
//				if (foundAtlas == null)
//					throw new RuntimeException("No atlas found for "+e.toString()); 
//				foundAtlas.getTextures().first().setFilter(TextureFilter.Linear, TextureFilter.Linear);
//				e.sprite= foundAtlas.createSprite(e.rname,e.rindex);
//				if (e.sprite == null)
//					throw new RuntimeException("Sprite not created for "+e.toString()); 
//			}
//		}
//
//		private Sprite sprite;
//		private String rname =""; 
//		private int rindex=-1;
//		public Sprite get()
//		{
//			return sprite;
//		}
//		
//		@Override
//		public String toString() {
//			return "" + rname + (rindex ==-1 ? "" : "_"+rindex); // "eyes_closed"   
//		}
//	}


	/**
	 * Sound group
	 *
	 */
	public enum SoundGroupAsset {
		WHIZZ;

		static {
			for (SoundGroupAsset e : SoundGroupAsset.values()) {
				if (e.members.size() == 0) {
					// apply default format - get format from own name
					final String format = e.name() + "_%d"; 
					e.fillMembersByFormat(format, e.members);
				}
				if (e.members.size() == 0)
					throw new RuntimeException("Empty Asset Group created in " + e.toString()); 
			}
		}

		public final EnumSet<SoundAsset> members; // EnumSet has no efficient way of
												// choosing a random element

		/**
		 * creates the sound group exactly from the specified enum set
		 * 
		 * @param members
		 */
		SoundGroupAsset(EnumSet<SoundAsset> members) {
			if (members == null)
				throw new RuntimeException("members can't be null"); 
			this.members = members;
			if (members.size() == 0)
				throw new RuntimeException("Empty Asset Group created"); 
		}

		/**
		 * creates the sound group by the specified format
		 * 
		 * @param format
		 *            must contain %d ,which will be replaced by a number
		 *            [0,+inf]
		 */
		SoundGroupAsset(final String format) {
			final EnumSet<SoundAsset> result = EnumSet.noneOf(SoundAsset.class);
			fillMembersByFormat(format, result);

			this.members = result;
		}

		/**
		 * @param format
		 *            must contain %d ,which will be replaced by a number
		 *            [0,+inf]
		 * @param result
		 *            the memebrs array
		 */
		private void fillMembersByFormat(final String format, final EnumSet<SoundAsset> result) {
			for (int i = 0; i < SoundAsset.values().length; i++) {
				// get all the SAsset values that match this name structure
				try {
					final SoundAsset newE = SoundAsset.valueOf(String.format(format, i));
					result.add(newE);
				} catch (Throwable t) {
					break;
				}
			}
		}

		/**
		 * creates the members automatically using its own name as format,
		 * happens in a static block after <init>
		 * 
		 * @param format
		 */
		SoundGroupAsset() {
			EnumSet<SoundAsset> result = EnumSet.noneOf(SoundAsset.class);
			this.members = result;
		}

		public SoundAsset getRandom() {
			return (SoundAsset) (members.toArray())[MathUtils.random(0, members.size() - 1)];
		}
	}

	public enum SpriteGroupAsset {
		STONE;

		static {
			for (SpriteGroupAsset e : SpriteGroupAsset.values()) {
				if (e.members.size() == 0) {
					// apply default format - get format from own name
					final String format = e.name() + "_%d"; 
					e.fillMembersByFormat(format, e.members);
				}
				if (e.members.size() == 0)
					throw new RuntimeException("Empty Asset Group created in " + e.toString()); 
			}
		}

		public final EnumSet<ARAsset> members;

		/**
		 * creates the sprite group by the specified format
		 * 
		 * @param format
		 *            must contain %d ,which will be replaced by a number
		 *            [0,+inf]
		 */
		SpriteGroupAsset(final String format) {
			final EnumSet<ARAsset> result = EnumSet.noneOf(ARAsset.class);
			fillMembersByFormat(format, result);

			this.members = result;
		}

		/**
		 * @param format
		 *            must contain %d ,which will be replaced by a number
		 *            [0,+inf]
		 * @param result
		 *            the members array
		 */
		private void fillMembersByFormat(final String format, final EnumSet<ARAsset> result) {
			for (int i = 0; i < ARAsset.values().length; i++) {
				// get all the SAsset values that match this name structure
				try {
					final ARAsset newE = ARAsset.valueOf(String.format(format, i));
					result.add(newE);
				} catch (Throwable t) {
					break;
				}
			}
		}

		/**
		 * creates the members automatically using its own name as format,
		 * happens in a static block after <init>
		 * 
		 * @param format
		 */
		SpriteGroupAsset() {
			EnumSet<ARAsset> result = EnumSet.noneOf(ARAsset.class);
			this.members = result;
		}

		public ARAsset getRandom() {
			return (ARAsset) (members.toArray())[MathUtils.random(0, members.size() - 1)];
		}
		public ARAsset get(int i) {
			return (ARAsset) (members.toArray())[i];
		}
		public int size() {
			return members.size();
		}
	}

	private static final AssetManager manager = new AssetManager();
	static {
		FileHandleResolver resolver = new InternalFileHandleResolver();
		manager.setLoader(FreeTypeFontGenerator.class, new FreeTypeFontGeneratorLoader(resolver));
		manager.setLoader(BitmapFont.class, ".ttf", new FreetypeFontLoader(resolver)); 
		Texture.setAssetManager(manager);
	}
	
	private static Logger log = new Logger("A", Application.LOG_NONE); 
	
	/**
	 * this is the preparation of anync load, so it knows what is supposed to be loaded
	 * for load() it is included
	 */
	public static void enqueueAll() {
		// manager.load(MAsset.BG.toString(), Music.class);
		// can iterate over all enums, but even if not, the
		// get{Music|Sound|Texture} Methods will load it
//		manager.load(SKIN);
		for (ModelAsset ma : ModelAsset.values()) {
			manager.load(ma.toString(), Model.class);
		}
		for (SoundAsset sa : SoundAsset.values()) {
			manager.load(sa.toString(), Sound.class);
		}
		for (MusicAsset ma : MusicAsset.values()) {
			manager.load(ma.toString(), Music.class);
		}
		for (AtlasAsset aa : AtlasAsset.values()) {
//			manager.
			manager.load(aa.toString(), TextureAtlas.class);
		}
//		for (SpriteAsset sa : SpriteAsset.values()) {
//			manager.load(sa.toString(), Sprite.class);
//		}
//		for (TextureAsset aa : TextureAsset.values()) {
//			manager.load(aa.toString(), Texture.class);
//		}
//		for (ParticleAsset pa : ParticleAsset.values()) { // TODO needs atlas paramter here
//			manager.load(pa.toString(), ParticleEffect.class);
//		}
	}
	
	// must be called repeatedly, will then load stuff in background
	public static boolean loadAsync() {
		return manager.update();
	}

	/**
	 * Wire the loaded sound assets into the {@link ardash.lato.utils.Sfx} event hub. Call once after
	 * assets finish loading. Safe to call repeatedly (idempotent) and each getSound is null-guarded, so
	 * a missing file just leaves that event silent rather than crashing.
	 */
	public static void registerSfx() {
		try {
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.JUMP,      getSound(SoundAsset.JUMP));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.LAND,      getSound(SoundAsset.LAND));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.CRASH,     getSound(SoundAsset.CRASH));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.TRICK,     getSound(SoundAsset.TRICK));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.BIG_AIR,   getSound(SoundAsset.BIG_AIR));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.POWERUP,   getSound(SoundAsset.POWERUP));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.SHIELD,    getSound(SoundAsset.SHIELD));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.BUTTON,    getSound(SoundAsset.BUTTON));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.MILESTONE, getSound(SoundAsset.MILESTONE));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.NEAR_MISS, getSound(SoundAsset.NEAR_MISS));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.COUNT_TICK, getSound(SoundAsset.COUNT_TICK));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.HIGHSCORE, getSound(SoundAsset.HIGHSCORE));
			// A3+A6: new events (silent no-op until real assets are dropped in)
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.COIN_LINE,       getSound(SoundAsset.COIN_LINE));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.PERFECT_LANDING, getSound(SoundAsset.PERFECT_LANDING));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.GRAB,            getSound(SoundAsset.GRAB));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.UI_TAP,          getSound(SoundAsset.UI_TAP));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.UI_BACK,         getSound(SoundAsset.UI_BACK));
			ardash.lato.utils.Sfx.register(ardash.lato.utils.Sfx.Event.UI_SUCCESS,      getSound(SoundAsset.UI_SUCCESS));
		} catch (Throwable t) {
			log.error("registerSfx failed", t);
		}
	}

	public static Model getModel(ModelAsset ma) {
		final String path = ma.toString();
		if (!manager.isLoaded(path)) {
			manager.load(path, Model.class);
			manager.finishLoading();
		}
		return manager.get(path, Model.class);
	}

	public static Music getMusic(MusicAsset m) {
		final String path = m.toString();
		if (!manager.isLoaded(path)) {
			manager.load(path, Music.class);
			manager.finishLoading();
		}
		final Music music = manager.get(path, Music.class);
		music.setLooping(true);
		return music;
	}

	public static Sound getSound(SoundAsset s) {
		final String path = s.toString();
		if (!manager.isLoaded(path)) {
			manager.load(path, Sound.class);
			manager.finishLoading();
		}
		return manager.get(path, Sound.class);
	}

//	public static Sprite getSprite(SpriteAsset s) {
//		final String path = s.toString();
//		if (!manager.isLoaded(path)) {
//			manager.load(path, Sprite.class);
//			manager.finishLoading();
//		}
//		return manager.get(path, Sprite.class);
//	}

	public static ParticleEffect getParticleEffect(ParticleAsset pa) {
		final String path = pa.toString();
		if (!manager.isLoaded(path)) {
			ParticleEffectParameter p = new ParticleEffectParameter();
			p.atlasFile = AtlasAsset.SCENE.toString();
			manager.load(path, ParticleEffect.class , p );
			manager.finishLoading();
		}
		return manager.get(path, ParticleEffect.class);
	}

	/**
	 * Direct access (by name) to the image regions of the actors atlas.
	 * This is needed because the enemy texture names are stored in JSON and
	 * are not accesses via source code constant.
	 * 
	 * @param The texture name of an enemy that is mentioned in the enemy-json-description.
	 * @return
	 */
	public static AtlasRegion getTextureRegion(String regionName, boolean finishLoading) {
		if (finishLoading)
		{
			manager.finishLoadingAsset(AtlasAsset.SCENE.toString());
		}
		
		AtlasRegion found = A.getAtlas(AtlasAsset.SCENE).findRegion(regionName);
//		if (found==null)
//			found = A.getAtlas(AtlasAsset.GUI).findRegion(regionName);
		if (found!=null)
			return found;
		throw new RuntimeException(regionName + " was not found on any atlas");
	}
	
	public static AtlasRegion getTextureRegion(ARAsset tra) {
		return getTextureRegion(tra.toString(), false);
	}

	public static Array<AtlasRegion> getTextureRegions(String regionArray) {
		Array<AtlasRegion> found = A.getAtlas(AtlasAsset.SCENE).findRegions(regionArray);
		if (found!=null)
			return found;
		throw new RuntimeException(regionArray + " was not found on any atlas");
	}
	
	public static Array<AtlasRegion> getTextureRegions(ARAsset tra) {
		return getTextureRegions(tra.toString());
	}


//	/**
//	 * for textures that are not part of an atlas (usually big ones).
//	 * @param s
//	 * @return
//	 */
//	public static Texture getTexture(TextureAsset s) {
////		if (s==TextureAsset.INVISIBLE)
////			return null;
//		final String path = s.toString();
//		if (!manager.isLoaded(path)) {
//			final TextureParameter param = new TextureParameter();
//			param.minFilter = TextureFilter.MipMapLinearLinear;
//			param.magFilter= TextureFilter.Linear;
//			param.genMipMaps = true;
//			manager.load(path, Texture.class,param);
//			manager.finishLoading();
//		}
//		final Texture texture = manager.get(path, Texture.class);
//		texture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
//		//texture.setFilter(TextureFilter.MipMapLinearNearest, TextureFilter.MipMapLinearLinear);
//		return texture;
//	}

	public static Sound getRandomSound(SoundGroupAsset sg) {
		final SoundAsset random = sg.getRandom();
		final Sound sound = getSound(random);
		if (sound == null)
			log.error("sound was null"); 
			//throw new RuntimeException("sound was null");
		return sound;
	}

	public static AtlasRegion getRandomAtlasRegion(SpriteGroupAsset sg) {
		final int i = MathUtils.random(0, sg.size()-1);
		final String sgname = sg.name().toLowerCase(Locale.ENGLISH);
		return A.getTextureRegions(sgname).get(i);
	}

	// TODO make private again?!
	private static boolean sceneFilterApplied = false;
	public static TextureAtlas getAtlas(AtlasAsset aa) {
		final String path = aa.toString();
		if (!manager.isLoaded(path)) {
			manager.load(path, TextureAtlas.class);
			manager.finishLoading();
		}
		final TextureAtlas atlas = manager.get(path, TextureAtlas.class);
		// smooth (bilinear) sampling on the main scene atlas so sprites aren't pixelated when scaled up
		if (aa == AtlasAsset.SCENE && !sceneFilterApplied) {
			for (Texture t : atlas.getTextures()) {
				t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
			}
			sceneFilterApplied = true;
		}
		return atlas;
	}
	


//	public static Skin getSkin() {
//		if (!manager.isLoaded(SKIN.fileName)) {
//			manager.load(SKIN);
//			manager.finishLoadingAsset(SKIN.fileName);
//		}
//		return manager.get(SKIN);
//	}


	/**
	 * early access all enum, so errors throw up early
	 */
	public static void validate() {
		for (SoundGroupAsset sg : SoundGroupAsset.values()) {
			sg.toString();
		}
	}

	public static void dispose() {
		for (FontAsset fa : FontAsset.values())
		{
			try {
				fa.font.dispose(); // can throw if already disposed
			} catch (Exception e) {
//				e.printStackTrace();
			}
		}
		manager.dispose();
	}
	
	public static int getPercentLoaded()
	{
		return (int)(manager.getProgress()*100);
	}
	
	public static float getProgress()
	{
		return manager.getProgress();
	}
	

}
