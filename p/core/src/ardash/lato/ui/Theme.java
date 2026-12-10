/*******************************************************************************
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 ******************************************************************************/
package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;

/**
 * (U3) The one design system for the whole game — the palette, the text sizes, the button sizes and the
 * motion timings every screen and card shares, so nothing drifts its own way. Colours map to the brand
 * roles in the design plan (§4.1); sizes are fractions of the screen height (§4.2, §4.3); durations are
 * seconds (§4.5). These {@link Color}s are shared constants: read them, never mutate them — copy with
 * {@code tmp.set(Theme.GOLD)} before changing alpha, exactly as the panels already do.
 */
public final class Theme {

	// --- §4.1 palette (brand roles) ---
	/** Night blue — the base of every panel, capsule and card. */
	public static final Color NIGHT = new Color(0.05f, 0.09f, 0.18f, 1f);       // #0E1730
	/** A step up from NIGHT for the top of a panel gradient / raised card. */
	public static final Color CARD = new Color(0.106f, 0.165f, 0.322f, 1f);     // #1B2A52
	/** Deeper than NIGHT, for a drop shadow or the foot of a gradient. */
	public static final Color NIGHT_DEEP = new Color(0.03f, 0.05f, 0.12f, 1f);
	/** Snow white — real text. */
	public static final Color WHITE = new Color(1f, 1f, 1f, 1f);
	/** Muted blue-grey — captions, units, secondary text. */
	public static final Color MUTED = new Color(0.68f, 0.76f, 0.88f, 1f);
	/** Reward gold — coins and the one primary button (Play, Revive, Claim). Top of the gold gradient. */
	public static final Color GOLD = new Color(1f, 0.82f, 0.28f, 1f);           // #FFD25A
	/** Foot of the gold gradient. */
	public static final Color GOLD_DEEP = new Color(1f, 0.62f, 0.17f, 1f);      // #FF9E2C
	/** Ice blue — information: tabs, progress, speed. */
	public static final Color ICE = new Color(0.45f, 0.86f, 1f, 1f);            // #6FD6FF
	/** Aurora green — success: complete, in use, perfect. */
	public static final Color GREEN = new Color(0.36f, 0.88f, 0.56f, 1f);       // #5BE7A9
	/** A brighter green for a gem / high-value accent. */
	public static final Color GEM = new Color(0.31f, 0.94f, 0.75f, 1f);
	/** Violet-pink — rare: aurora coin, gems, legend. */
	public static final Color VIOLET = new Color(0.71f, 0.55f, 1f, 1f);         // #B58CFF
	/** Soft star blue — stars and faint accents. */
	public static final Color STAR = new Color(0.62f, 0.80f, 1f, 1f);
	/** Scarf red — warning, the brand line, "new". */
	public static final Color RED = new Color(1f, 0.29f, 0.29f, 1f);            // #FF4A4A

	// --- §4.2 text sizes (fraction of screen height) ---
	public static final float TEXT_DISPLAY = 0.09f;  // the hero number, the fallen distance
	public static final float TEXT_TITLE = 0.055f;   // a screen's name, SECOND CHANCE
	public static final float TEXT_BODY = 0.032f;    // card names, button labels
	public static final float TEXT_CAPTION = 0.024f; // notes, units — nothing smaller

	// --- §4.3 primary-button heights (fraction of screen height) ---
	public static final float BTN_L = 0.09f;
	public static final float BTN_M = 0.07f;
	public static final float BTN_S = 0.055f;

	// --- §4.5 motion durations (seconds) ---
	public static final float PRESS = 0.08f;      // a button squashing on press
	public static final float POP = 0.16f;        // a capsule / badge / +50 appearing
	public static final float SCREEN_IN = 0.35f;  // a panel arriving (rises 6%)
	public static final float SCREEN_OUT = 0.22f; // a panel leaving
	public static final float REWARD = 0.5f;      // a chest / level-up flourish
	public static final float IDLE = 1.3f;        // the breathing idle loop

	private Theme() {
	}
}
