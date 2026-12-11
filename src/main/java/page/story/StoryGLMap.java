package page.story;

import com.jogamp.opengl.GL2;
import com.jogamp.opengl.GLAutoDrawable;
import com.jogamp.opengl.GLEventListener;
import com.jogamp.opengl.awt.GLJPanel;
import common.system.fake.FakeGraphics;
import jogl.GLStatic;
import jogl.util.GLGraphics;
import jogl.util.ResManager;


// The map layer of the player map when JOGL is on.
final class StoryGLMap extends GLJPanel implements GLEventListener {

	private static final long serialVersionUID = 1L;

	interface Painter {
		//draws the map, the origin is the top left corner
		void paintMap(FakeGraphics g, StoryGLImages images, int w, int h);
	}

	private final Painter painter;
	private final StoryGLImages images = new StoryGLImages();

	StoryGLMap(Painter painter) {
		super(GLStatic.GLC);
		this.painter = painter;
		addGLEventListener(this);
		setFocusable(false);
	}

	@Override
	public void display(GLAutoDrawable drawable) {
		GL2 gl = drawable.getGL().getGL2();
		GLGraphics g = new GLGraphics(gl, getWidth(), getHeight());
		try {
			painter.paintMap(g, images, getWidth(), getHeight());
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			g.dispose();
			gl.glFlush();
		}
	}
	@Override
	public void dispose(GLAutoDrawable drawable) {
		ResManager.get(drawable.getGL().getGL2()).dispose();
	}
	@Override
	public void init(GLAutoDrawable drawable) {
	}
	@Override
	public void reshape(GLAutoDrawable drawable, int x, int y, int width, int height) {
	}
}
