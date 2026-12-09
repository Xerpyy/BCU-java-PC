package page.story;

import common.CommonStatic;
import common.pack.PackData.UserPack;
import common.pack.Source;
import common.pack.Source.Workspace;
import common.pack.story.StoryBackgrounds;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 *this class is for StoryAsset loading. The location is currently
 * inside the BCU folder itself. Makes it easier to develop.
 * Move later to actual assets.
 * This is super jank probably but it works. :D
 */
final class StoryAssets {


	private static final Map<String, BufferedImage> SMALL = new HashMap<>();
	private static final Map<String, Long> SMALL_MOD = new HashMap<>();

	private static File bgFile;
	private static long bgMod;
	private static BufferedImage bgImg;

	private static Font base;
	private static boolean fontTried;

	private StoryAssets() {
	}

	static File file(String rel) {
		return CommonStatic.ctx.getAuxFile(StorySettings.ASSET_FOLDER + rel);
	}

	private static BufferedImage read(File f) {
		try {
			return ImageIO.read(f);
		} catch (Exception e) {
			System.out.println("Failed to read story asset " + f + " : " + e);
			return null;
		}
	}

	private static BufferedImage small(String rel) {
		File f = file(rel);
		if (!f.isFile())
			return null;
		long mod = f.lastModified();
		Long old = SMALL_MOD.get(rel);
		if (old == null || old.longValue() != mod) {
			SMALL.put(rel, read(f));
			SMALL_MOD.put(rel, mod);
		}
		return SMALL.get(rel);
	}


	//stage marker
	static BufferedImage marker() {
		return ui(StorySettings.MARKER_FILE);
	}
	//stage connector
	static BufferedImage connector() {
		return ui(StorySettings.CONNECTOR_FILE);
	}
	//current player position
	static BufferedImage cat() {
		return ui(StorySettings.CAT_FILE);
	}

	/**
	 * image of story menus (chapter box, arrows, stage box, buttons), may be null if
	 * the file is missing
	 * can probably remove all the missing asset handling later.
	 * @param fileName name of the file in tempStoryAssets/mapassets
	 */
	static BufferedImage ui(String fileName) {
		return small(StorySettings.UI_FOLDER + fileName);
	}

	//@return a medal, complete or info image from tempStoryAssets/medals, null if missing. name without .png
	static BufferedImage medal(String name) {
		return small(StorySettings.MEDAL_FOLDER + name + ".png");
	}

	//@return file names of all background images
	static String[] backgrounds() {
		File[] fs = file(StorySettings.BACKGROUND_FOLDER).listFiles((d, n) -> {
			String l = n.toLowerCase();
			return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg");
		});
		if (fs == null)
			return new String[0];
		String[] ans = new String[fs.length];
		for (int i = 0; i < fs.length; i++)
			ans[i] = fs[i].getName();
		Arrays.sort(ans, String.CASE_INSENSITIVE_ORDER);
		return ans;
	}

	private static final Map<String, BufferedImage> CUSTOM = new HashMap<>();
	private static final Map<String, Long> CUSTOM_MOD = new HashMap<>();
	//@return an image the pack author imported, null if the pack does not have it.
	private static BufferedImage custom(UserPack pac, String name) {
		if (pac == null || !StoryBackgrounds.validName(name))
			return null;
		Source src = pac.source;
		String key = pac.getSID() + "/" + name;
		long mod = src instanceof Workspace ? StoryBackgrounds.file((Workspace) src, name).lastModified() : 0;
		Long old = CUSTOM_MOD.get(key);
		if (old != null && old.longValue() == mod)
			return CUSTOM.get(key);
		BufferedImage img = null;
		try (InputStream is = StoryBackgrounds.open(src, name)) {
			if (is != null)
				img = ImageIO.read(is);
		} catch (Exception e) {
			System.out.println("Failed to read story background " + key + " : " + e);
		}
		CUSTOM.put(key, img);
		CUSTOM_MOD.put(key, mod);
		return img;
	}
	//@return the background image in raw size. Images imported into the pack come first
	static BufferedImage background(UserPack pac, String name) {
		BufferedImage c = custom(pac, name);
		return c != null ? c : tempBackground(name);
	}
	private static BufferedImage tempBackground(String name) {
		if (name == null || name.isEmpty() || name.contains("/") || name.contains("\\") || name.contains(".."))
			return null;
		File f = file(StorySettings.BACKGROUND_FOLDER + name);
		if (!f.isFile())
			return null;
		long mod = f.lastModified();
		if (f.equals(bgFile) && mod == bgMod)
			return bgImg;
		bgFile = f;
		bgMod = mod;
		bgImg = read(f);
		return bgImg;
	}

	//the font used for stage names, the same file as the one used in battle
	static Font font(float size) {
		if (!fontTried) {
			fontTried = true;
			try {
				File f = CommonStatic.ctx.getAssetFile(StorySettings.STAGE_FONT_FILE);
				if (f.exists())
					base = Font.createFont(Font.TRUETYPE_FONT, f);
			} catch (Exception e) {
				System.out.println("Failed to load stage font : " + e);
			}
		}
		return base != null ? base.deriveFont(size) : new Font(Font.SANS_SERIF, Font.BOLD, Math.round(size));
	}

	private static GlyphVector glyphs(Graphics2D g, String str, float size) {
		Font f = font(size);
		if (f.canDisplayUpTo(str) != -1)
			f = new Font(Font.SANS_SERIF, Font.BOLD, Math.round(size));
		return f.createGlyphVector(g.getFontRenderContext(), str);
	}

	//visual bounds of the text relative to its baseline origin
	static Rectangle2D bounds(Graphics2D g, String str, float size) {
		return glyphs(g, str, size).getVisualBounds();
	}

	//draw outlined text, horizontally centered on cx, with the baseline at the given y
	static void drawText(Graphics2D g, String str, float cx, float baseline, float size, Color fill) {
		if (str == null || str.isEmpty())
			return;
		GlyphVector gv = glyphs(g, str, size);
		Rectangle2D b = gv.getVisualBounds();
		Shape sh = gv.getOutline((float) (cx - (b.getX() + b.getWidth() / 2)), baseline);
		Stroke old = g.getStroke();
		g.setStroke(new BasicStroke(Math.max(2f, size / 6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(Color.BLACK);
		g.draw(sh);
		g.setStroke(old);
		g.setColor(fill);
		g.fill(sh);
	}
}
