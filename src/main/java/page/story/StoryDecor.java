package page.story;

import common.pack.story.StoryDecoration;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeTransform;
import common.util.anim.EAnimU;
import common.util.unit.Enemy;
import common.util.unit.Form;
import utilpc.awt.FG2D;

import java.awt.*;
import java.util.IdentityHashMap;
import java.util.Map;

import static page.story.StorySettings.*;


//Drawing of decorations, shared by the editor map and the player map.
//The player map draws them with drawGL when JOGL is on
final class StoryDecor {

	private StoryDecor() {
	}

	//@return the idle animation, null if the unit or enemy does not exist
	static EAnimU createAnim(StoryDecoration d) {
		try {
			EAnimU ua = null;
			if (d.isUnit()) {
				Form f = d.getForm();
				if (f != null)
					ua = f.getEAnim(DECOR_ANIM);
			} else {
				Enemy e = d.getEnemy();
				if (e != null)
					ua = e.getEAnim(DECOR_ANIM);
			}
			if (ua != null)
				ua.setTime(0);
			return ua;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}
	//@return the name of the unit or enemy for lists
	static String name(StoryDecoration d) {
		if (d.isUnit()) {
			Form f = d.getForm();
			return f == null ? "[missing unit]" : f.names.toString();
		}
		Enemy e = d.getEnemy();
		return e == null ? "[missing enemy]" : e.names.toString();
	}
	//@return the area in which the decoration is clicked
	static Rectangle hitBox(StoryDecoration d) {
		double s = d.scale / 100.0;
		int w = Math.max(10, (int) Math.round(DECOR_HIT_WIDTH * s)), h = Math.max(10, (int) Math.round(DECOR_HIT_HEIGHT * s));
		return new Rectangle(d.x - w / 2, d.y - h, w, h);
	}
	//draws the animation
	static void draw(Graphics2D g, StoryDecoration d, EAnimU ua) {
		Graphics2D dg = (Graphics2D) g.create();
		try {
			dg.translate(d.x, d.y);
			if (d.flip)
				dg.scale(-1, 1);
			ua.draw(new FG2D(dg), new P(0, 0), DECOR_BASE_SCALE * d.scale / 100f);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			dg.dispose();
		}
	}
	//draws the animation like draw does, to a FakeGraphics (the OpenGL one when JOGL is on)
	static void drawGL(FakeGraphics g, StoryDecoration d, EAnimU ua) {
		FakeTransform at = g.getTransform();
		try {
			g.translate(d.x, d.y);
			if (d.flip)
				g.scale(-1, 1);
			ua.draw(g, new P(0, 0), DECOR_BASE_SCALE * d.scale / 100f);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			g.setTransform(at);
		}
	}
	static final class Anims {

		private static final Object NONE = new Object();
		private final Map<StoryDecoration, Object> map = new IdentityHashMap<>();

		//@return the animation of the decoration
		EAnimU get(StoryDecoration d) {
			Object o = map.get(d);
			if (o == null) {
				EAnimU ua = createAnim(d);
				map.put(d, o = ua == null ? NONE : ua);
			}
			return o == NONE ? null : (EAnimU) o;
		}
		//forget everything, the animations are made again when they are needed
		void clear() {
			map.clear();
		}
		//forget the animation of one decoration, because its unit or enemy changed
		void forget(StoryDecoration d) {
			map.remove(d);
		}
		//one frame forward for all animations that are made
		void update() {
			for (Object o : map.values())
				if (o != NONE)
					((EAnimU) o).update(true);
		}
		boolean isEmpty() {
			return map.isEmpty();
		}
	}
}
