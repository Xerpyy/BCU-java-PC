package page.story;

import common.system.fake.FakeGraphics;
import common.system.fake.FakeImage;
import common.system.fake.ImageBuilder;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Images of the story map in the form BCU draws them with when JOGL is on. Each image is
 * made once and kept as long as its BufferedImage lives.
 */
final class StoryGLImages {

	/**
	 * An image that can be drawn by FakeGraphics. BCU makes the texture a multiple of 4 in both
	 * sizes, so the picture is padded here to keep its drawn size exact.
	 */
	static final class Img {

		private final FakeImage img;
		//size of the picture, and of the texture with the transparent padding
		final int w, h, padW, padH;

		private Img(FakeImage img, int w, int h, int padW, int padH) {
			this.img = img;
			this.w = w;
			this.h = h;
			this.padW = padW;
			this.padH = padH;
		}

		//draws the picture with its top left corner at x, y, in the given size
		void draw(FakeGraphics g, float x, float y, float dw, float dh) {
			g.drawImage(img, x, y, dw * padW / w, dh * padH / h);
		}

		//draws the picture in the given size, the longer side being setting (0 = raw size), centered on cx, cy
		void drawCentered(FakeGraphics g, int cx, int cy, int setting) {
			double scale = (double) (setting > 0 ? setting : Math.max(w, h)) / Math.max(w, h);
			int dw = Math.max(1, (int) Math.round(w * scale));
			int dh = Math.max(1, (int) Math.round(h * scale));
			draw(g, cx - dw / 2, cy - dh / 2, dw, dh);
		}
	}

	private final Map<BufferedImage, Img> map = new WeakHashMap<>();

	//@return the image, null if there is none
	Img get(BufferedImage b) {
		if (b == null || b.getWidth() <= 0 || b.getHeight() <= 0)
			return null;
		Img i = map.get(b);
		if (i == null) {
			i = make(b);
			if (i != null)
				map.put(b, i);
		}
		return i;
	}

	@SuppressWarnings("unchecked")
	private static Img make(BufferedImage b) {
		int w = b.getWidth(), h = b.getHeight();
		int pw = (w + 3) & ~3, ph = (h + 3) & ~3;
		// BCU loads its textures as premultiplied
		BufferedImage pre = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB_PRE);
		Graphics2D g = pre.createGraphics();
		try {
			g.setComposite(AlphaComposite.Src);
			g.drawImage(b, 0, 0, null);
		} finally {
			g.dispose();
		}
		FakeImage fi = ((ImageBuilder<BufferedImage>) ImageBuilder.builder).build(pre);
		return fi == null ? null : new Img(fi, w, h, pw, ph);
	}
}
