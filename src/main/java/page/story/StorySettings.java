package page.story;

import common.util.anim.AnimU;

import java.awt.Color;

/**
 * All values of story mode that are meant to be tuned by hand, in one place for ease of access
 * Sizes of things on the map are in background pixels, sizes of menus are in screen pixels.
 * alot of these should be self explenatory so not everything has comments to explain what is what
 * i got lazy ok?
 */
final class StorySettings {

	private StorySettings() {
	}
	// ======================================================================
	// Asset locations. The assets are temporarily in tempStoryAssets inside
	// the BCU folder
	// ======================================================================

	//folder of all story assets, inside the BCU folder
	static final String ASSET_FOLDER = "./tempStoryAssets/";

	//folder of the map and menu images, inside ASSET_FOLDER
	static final String UI_FOLDER = "mapassets/";

	//folder of the chapter background images, inside ASSET_FOLDER
	static final String BACKGROUND_FOLDER = "maps/";

	//font of the stage names, inside the BCU assets folder, the same as in battle
	static final String STAGE_FONT_FILE = "/fonts/stage_font.otf";

	//file names of the images in UI_FOLDER
	static final String MARKER_FILE = "stagemarker.png", CONNECTOR_FILE = "stageconnector.png", CAT_FILE = "cat.png";
	static final String CHAPTER_BOX_FILE = "chapterbox.png", STAGE_BOX_FILE = "stagebox.png", LINEUP_FILE = "Lineup.png";
	static final String ATTACK_FILE = "attack.png", STAGE_DATA_FILE = "Stagedata.png";
	static final String RICH_ON_FILE = "p_money_on.png", RICH_OFF_FILE = "p_money_off.png";
	static final String SNIPER_ON_FILE = "p_sniper_on.png", SNIPER_OFF_FILE = "p_sniper_off.png";
	static final String STAR_ON_FILE = "star_on.png", STAR_OFF_FILE = "star_off.png";
	static final String ARROW_LEFT_FILE = "arrowleft.png", ARROW_RIGHT_FILE = "arrowright.png";
	static final String ARROW_LEFT_GRAY_FILE = "arrowleft_g.png", ARROW_RIGHT_GRAY_FILE = "arrowright_g.png";

	// ======================================================================
	// Stages and connectors on the map, in the editor and in story mode
	// ======================================================================

	static final int MARKER_SIZE = 25;
	static final int CONNECTOR_SIZE = 10;
	static final int CONNECTOR_SPACING = 14;

	//free space between the edge of a stage marker and the nearest connector dot
	static final int CONNECTOR_GAP = 4;

	//color of the selected stage
	static final Color SELECT_COLOR = new Color(255, 215, 0);

	// ======================================================================
	// Story editor
	// ======================================================================

	//stage name size
	static final float NAME_SIZE = 40f;

	//distance between the top of a marker and the stage name above it
	static final int NAME_OFFSET = 8;

	//fallback values if no background and missing stage marker asset
	static final int DEF_W = 1200, DEF_H = 800, DEF_RADIUS = 25;

	// ======================================================================
	// Story mode: map and camera
	// ======================================================================

	//debug unlock all
	static final boolean UNLOCK_ALL = false;
	static final double MAP_ZOOM = 1.8;
	static final double CAMERA_FOCUS_Y = 0.55;
	static final double CAT_SPEED = 500;

	// ======================================================================
	// Story mode: the figure that shows the current position
	// ======================================================================

	static final boolean USE_LINEUP_UNIT = true;
	static final float UNIT_SCALE = 0.5f;
	static final int UNIT_OFFSET_Y = 25;

	//animation of a unit while it moves or idles
	static final AnimU.UType UNIT_MOVE_ANIM = AnimU.UType.WALK, UNIT_IDLE_ANIM = AnimU.UType.IDLE;
	static final boolean UNIT_FACES_LEFT = true;
	static final int ANIM_FPS = 30;
	static final int CAT_SIZE = 70;
	static final int CAT_OFFSET_Y = 0;

	// ======================================================================
	// Story mode: menus
	// ======================================================================

	//widths of the menu images. 0 = raw size
	static final int CHAPTER_BOX_WIDTH = 400, ARROW_WIDTH = 60, STAGE_BOX_WIDTH = 240;
	/**
	 * spaces: from the screen edge, between the chapter box and the arrows, between the
	 * chapter box and the stage row, between two stage boxes
	 */
	static final int UI_MARGIN = 20, ARROW_GAP = 10, STAGE_ROW_GAP = 14, STAGE_BOX_SPACING = 15;

	//font sizes
	static final float CHAPTER_NAME_SIZE = 55f, STAGE_NAME_SIZE = 38f;

	//space left on both sides of a name inside its box. Longer names are made smaller
	static final int TEXT_PADDING = 30;

	//how fast the stage row scrolls to the selected stage, higher is faster
	static final double ROW_SCROLL_SPEED = 10;
	static final float UNSELECTED_ALPHA = 0.6f, LOCKED_ALPHA = 0.35f;

	// ======================================================================
	// Story mode: buttons
	// ======================================================================

	//corners of the screen a button can be placed from
	enum Corner {
		TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
	}

	//the corner of the screen each button is placed from
	static final Corner ATTACK_CORNER = Corner.BOTTOM_LEFT, LINEUP_CORNER = Corner.BOTTOM_RIGHT, STAGE_DATA_CORNER = Corner.BOTTOM_RIGHT;

	/**
	 * distance of each button from its corner. X is measured inwards from the left or right
	 * edge of the screen, Y inwards from the top or bottom edge. The button is placed with
	 * its own near corner at that point
	 */
	static final int ATTACK_X = 20, ATTACK_Y = 20;
	static final int LINEUP_X = 20, LINEUP_Y = 20;
	static final int STAGE_DATA_X = 350, STAGE_DATA_Y = 20;

	//widths of the buttons. 0 = raw size
	static final int ATTACK_WIDTH = 320, LINEUP_WIDTH = 320, STAGE_DATA_WIDTH = 320;

	// ======================================================================
	// Story mode: rich cat and sniper cat switches
	// ======================================================================
	/**
	 * the corner the two switches are placed from, and the distance of the first one (rich
	 * cat) from it, measured like the buttons above. POWERUP_Y = -1 puts both directly above
	 * the lineup button, with POWERUP_GAP_Y space in between. The sniper switch is placed
	 * next to the rich cat switch, further away from the corner
	 */
	static final Corner POWERUP_CORNER = Corner.BOTTOM_RIGHT;
	static final int POWERUP_X = 60, POWERUP_Y = -1, POWERUP_GAP_Y = 10;
	static final int POWERUP_WIDTH = 70;
	static final int POWERUP_SPACING = 10;
	static final float POWERUP_BANNED_ALPHA = 0.6f;

	// ======================================================================
	// Story mode: star difficulty buttons
	// ======================================================================
	/**
	 * one button per star difficulty of the selected stage. The first star is placed from
	 * this corner, measured like the buttons above, the others next to it, further away from
	 * the corner. STAR_Y = -1 puts the stars directly above the attack button, with STAR_GAP_Y
	 * space in between
	 */
	static final Corner STAR_CORNER = Corner.BOTTOM_LEFT;
	static final int STAR_X = 20, STAR_Y = -1, STAR_GAP_Y = 10;
	static final int STAR_WIDTH = 60;
	static final int STAR_SPACING = 10;

	// ======================================================================
	// Story mode: info on the selected stage, on the left
	// ======================================================================

	/**
	 * left edge of the info panel, and its top edge. INFO_Y = -1 puts it below the stage
	 * row, with INFO_GAP_Y space in between, so it never covers the stage boxes
	 */
	static final int INFO_X = 20, INFO_Y = -1, INFO_GAP_Y = 20;
	static final int INFO_WIDTH = 360, INFO_NAME_HEIGHT = 90;
	static final float INFO_NAME_SIZE = 66f;
	static final Color INFO_COLOR = new Color(0, 0, 0, 150);
	static final int INFO_ARC = 24;

	// ======================================================================
	// Story mode: medals. Images are in ASSET_FOLDER + MEDAL_FOLDER, named
	// <medal><1-4>.png, mastery<1-4>.png, complete1.png, complete2.png, info.png
	// ======================================================================

	static final String MEDAL_FOLDER = "medals/";
	static final String MEDAL_INFO_NAME = "info", MEDAL_COMPLETE_NAME = "complete";

	//medal position
	static final int MEDAL_WIDTH = 70, MEDAL_SPACING = 8, MEDAL_GAP_X = 12;
	//info button
	static final int MEDAL_INFO_WIDTH = 40, MEDAL_INFO_X = 0, MEDAL_INFO_GAP_Y = 5;

	// "complete" medal
	static final int COMPLETE_STAGE_WIDTH = 44, COMPLETE_STAGE_X = -10, COMPLETE_STAGE_Y = -10;
	static final int COMPLETE_INFO_WIDTH = 50, COMPLETE_INFO_X = -15, COMPLETE_INFO_Y = -15;
	static final int COMPLETE_CHAPTER_WIDTH = 60, COMPLETE_CHAPTER_X = -17, COMPLETE_CHAPTER_Y = -15;

	// ======================================================================
	// Story mode: list of incoming enemies, in the info section, below the info button.
	// It scrolls with the mouse wheel or by dragging, the icons keep their size.
	// ======================================================================

	static final String ENEMY_TITLE = "Incoming enemies";
	static final float ENEMY_TITLE_SIZE = 28f;
	static final int ENEMY_TITLE_HEIGHT = 44;

	/**
	 * the panel: width, and height. ENEMY_PANEL_HEIGHT = -1 fills the space down to the buttons
	 * ENEMY_GAP_Y is the space to the info button
	 * not drawn if there is not enough room for one row of icons
	 */
	static final int ENEMY_PANEL_WIDTH = 220, ENEMY_PANEL_HEIGHT = -1, ENEMY_GAP_Y = 15;

	//size of one icon (the enemy icons of BCU are 85 x 32), the space between icons, the space to the panel border
	static final int ENEMY_ICON_WIDTH = 170, ENEMY_ICON_HEIGHT = 64, ENEMY_ICON_SPACING = 1, ENEMY_PADDING = 5;

	//pixels scrolled by one step of the mouse wheel, width of the scroll bar
	static final int ENEMY_SCROLL_STEP = 40, ENEMY_SCROLLBAR_WIDTH = 6;
	static final Color ENEMY_BAR_COLOR = new Color(255, 255, 255, 120);
	static final Color ENEMY_ICON_BACK_COLOR = new Color(60, 60, 60, 200);

	// ======================================================================
	// Story mode: decorations (unit and enemy animations put on the map)
	// ======================================================================

	static final float DECOR_BASE_SCALE = 1f;
	static final AnimU.UType DECOR_ANIM = AnimU.UType.IDLE;

	//the box in which a decoration can be clicked in the editor
	static final int DECOR_HIT_WIDTH = 100, DECOR_HIT_HEIGHT = 120;
}
