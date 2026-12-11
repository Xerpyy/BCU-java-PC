package page.story;

import common.pack.PackData.UserPack;
import common.pack.story.StoryChapter;
import common.pack.story.StoryDecoration;
import common.pack.story.StoryStage;

import javax.swing.*;
import common.util.anim.EAnimU;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static page.story.StorySettings.*;

/**
 * Shows the background of a chapter in raw size, with its stages as markers joined by
 * connector dots. Meant to be put into a JScrollPane.
 */
class StoryMapView extends JPanel {

	private static final long serialVersionUID = 1L;

	private UserPack pac;
	private StoryChapter chapter;
	private StoryStage selected;
	private BufferedImage bg;

	private Consumer<StoryStage> onSelect = s -> {
	};
	private Runnable onMoved = () -> {
	};

	private boolean dragging, moved;
	//decorations: they can be drawn and, in decor mode, selected and moved instead of the stages
	private final StoryDecor.Anims anims = new StoryDecor.Anims();
	private boolean decorMode;
	private StoryDecoration selectedDecor;
	//where the decoration was grabbed, so it does not jump when dragged
	private int grabDx, grabDy;
	private Consumer<StoryDecoration> onSelectDecor = d -> {
	};
	private Point panStart, viewStart;

	StoryMapView() {
		setBackground(new Color(45, 45, 45));
		MouseAdapter ma = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				if (SwingUtilities.isRightMouseButton(e)) {
					startPan(e);
					return;
				}
				if (!SwingUtilities.isLeftMouseButton(e) || chapter == null)
					return;
				moved = false;
				if (decorMode) {
					StoryDecoration dh = hitDecor(e.getX(), e.getY());
					if (dh != null) {
						selectedDecor = dh;
						grabDx = dh.x - e.getX();
						grabDy = dh.y - e.getY();
						onSelectDecor.accept(dh);
						dragging = true;
						repaint();
					} else if (selectedDecor != null && chapter.decorations.contains(selectedDecor)) {
						grabDx = 0;
						grabDy = 0;
						moveDecor(e.getX(), e.getY());
						dragging = true;
					}
					return;
				}
				StoryStage hit = hit(e.getX(), e.getY());
				if (hit != null) {
					selected = hit;
					onSelect.accept(hit);
					dragging = true;
					repaint();
				} else if (selected != null && chapter.stages.contains(selected)) {
					moveSelected(e.getX(), e.getY());
					dragging = true;
				}
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (panStart != null)
					pan(e);
				else if (dragging && decorMode)
					moveDecor(e.getX(), e.getY());
				else if (dragging)
					moveSelected(e.getX(), e.getY());
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (panStart != null) {
					panStart = null;
					return;
				}
				if (dragging) {
					dragging = false;
					if (moved)
						onMoved.run();
					moved = false;
				}
			}
		};
		addMouseListener(ma);
		addMouseMotionListener(ma);
	}

	/**
	 * @param sel called when the user selects a stage by clicking it
	 * @param mv  called after the user moved a stage
	 */
	void setCallbacks(Consumer<StoryStage> sel, Runnable mv) {
		onSelect = sel;
		onMoved = mv;
	}

	//called when the user selects a decoration by clicking it
	void setDecorCallback(Consumer<StoryDecoration> sel) {
		onSelectDecor = sel;
	}
	//true: clicking and dragging works on the decorations, false: on the stages
	void setDecorMode(boolean on) {
		decorMode = on;
		dragging = false;
		repaint();
	}
	void setSelectedDecor(StoryDecoration d) {
		selectedDecor = d;
		repaint();
	}
	//a decoration got another unit or enemy
	void decorChanged(StoryDecoration d) {
		anims.forget(d);
		repaint();
	}
	void clamp(StoryDecoration d) {
		d.x = Math.max(0, bg == null ? d.x : Math.min(bg.getWidth() - 1, d.x));
		d.y = Math.max(0, bg == null ? d.y : Math.min(bg.getHeight() - 1, d.y));
	}
	private StoryDecoration hitDecor(int px, int py) {
		List<StoryDecoration> list = chapter.decorations;
		for (int i = list.size() - 1; i >= 0; i--)
			if (StoryDecor.hitBox(list.get(i)).contains(px, py))
				return list.get(i);
		return null;
	}

	private void moveDecor(int px, int py) {
		int ox = selectedDecor.x, oy = selectedDecor.y;
		selectedDecor.x = px + grabDx;
		selectedDecor.y = py + grabDy;
		clamp(selectedDecor);
		if (ox != selectedDecor.x || oy != selectedDecor.y) {
			moved = true;
			repaint();
		}
	}

	//show a chapter, null to show nothing. Also reloads the background image
	void setChapter(UserPack p, StoryChapter c) {
		if (c != chapter)
			anims.clear();
		pac = p;
		chapter = c;
		bg = c == null ? null : StoryAssets.background(p, c.background);
		setBackground(new Color(c == null ? StoryChapter.DEFAULT_COLOR : c.color));
		setPreferredSize(bg != null ? new Dimension(bg.getWidth(), bg.getHeight()) : new Dimension(DEF_W, DEF_H));
		revalidate();
		repaint();
	}

	void setSelected(StoryStage s) {
		selected = s;
		repaint();
	}

	boolean hasBackground() {
		return bg != null;
	}

	void clamp(StoryStage s) {
		s.x = Math.max(0, bg == null ? s.x : Math.min(bg.getWidth() - 1, s.x));
		s.y = Math.max(0, bg == null ? s.y : Math.min(bg.getHeight() - 1, s.y));
	}

	//@return longer side of the image when drawn, given the size setting (0 = raw size)
	private static int drawnSide(BufferedImage img, int setting) {
		return setting > 0 ? setting : Math.max(img.getWidth(), img.getHeight());
	}

	static int radius() {
		BufferedImage m = StoryAssets.marker();
		if (m == null)
			return MARKER_SIZE > 0 ? MARKER_SIZE / 2 : DEF_RADIUS;
		return drawnSide(m, MARKER_SIZE) / 2;
	}

	static void drawCentered(Graphics2D g, BufferedImage img, int cx, int cy, int setting) {
		double scale = (double) drawnSide(img, setting) / Math.max(img.getWidth(), img.getHeight());
		int w = Math.max(1, (int) Math.round(img.getWidth() * scale));
		int h = Math.max(1, (int) Math.round(img.getHeight() * scale));
		g.drawImage(img, cx - w / 2, cy - h / 2, w, h, null);
	}

	//draw the marker of a stage centered on its position
	static void drawMarker(Graphics2D g, StoryStage s) {
		BufferedImage mark = StoryAssets.marker();
		if (mark != null) {
			drawCentered(g, mark, s.x, s.y, MARKER_SIZE);
			return;
		}
		int r = radius();
		g.setColor(Color.RED);
		g.fillOval(s.x - r, s.y - r, r * 2, r * 2);
		g.setColor(Color.WHITE);
		g.drawOval(s.x - r, s.y - r, r * 2, r * 2);
	}

	private StoryStage hit(int px, int py) {
		int r = radius();
		List<StoryStage> list = chapter.stages;
		for (int i = list.size() - 1; i >= 0; i--) {
			StoryStage s = list.get(i);
			if (Math.hypot(s.x - px, s.y - py) <= r)
				return s;
		}
		return null;
	}

	private void moveSelected(int px, int py) {
		int ox = selected.x, oy = selected.y;
		selected.x = px;
		selected.y = py;
		clamp(selected);
		if (ox != selected.x || oy != selected.y) {
			moved = true;
			repaint();
		}
	}

	private JViewport viewport() {
		return (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
	}

	private void startPan(MouseEvent e) {
		JViewport vp = viewport();
		if (vp == null)
			return;
		panStart = e.getLocationOnScreen();
		viewStart = vp.getViewPosition();
	}

	private void pan(MouseEvent e) {
		JViewport vp = viewport();
		if (vp == null)
			return;
		Point now = e.getLocationOnScreen();
		Dimension view = vp.getViewSize(), ext = vp.getExtentSize();
		int nx = viewStart.x - (now.x - panStart.x);
		int ny = viewStart.y - (now.y - panStart.y);
		nx = Math.max(0, Math.min(Math.max(0, view.width - ext.width), nx));
		ny = Math.max(0, Math.min(Math.max(0, view.height - ext.height), ny));
		vp.setViewPosition(new Point(nx, ny));
	}

	@Override
	protected void paintComponent(Graphics g0) {
		super.paintComponent(g0);
		Graphics2D g = (Graphics2D) g0.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			paintMap(g);
		} finally {
			g.dispose();
		}
	}
	private void paintMap(Graphics2D g) {
		if (bg != null)
			g.drawImage(bg, 0, 0, null);
		else {
			g.setColor(Color.LIGHT_GRAY);
			g.drawString(chapter == null ? "No chapter selected" : "No background image", 20, 130);
		}
		if (chapter == null)
			return;

		List<StoryStage> list = chapter.stages;
		BufferedImage conn = StoryAssets.connector();
		BufferedImage mark = StoryAssets.marker();
		int r = radius();

		for (int i = 0; i + 1 < list.size(); i++)
			drawConnector(g, list.get(i), list.get(i + 1), conn, r);

		for (StoryStage s : list) {
			if (mark != null)
				drawCentered(g, mark, s.x, s.y, MARKER_SIZE);
			else {
				g.setColor(Color.RED);
				g.fillOval(s.x - r, s.y - r, r * 2, r * 2);
				g.setColor(Color.WHITE);
				g.drawOval(s.x - r, s.y - r, r * 2, r * 2);
			}
		}

		// decorations are above the connectors and stage markers, below the names. The editor shows the first frame
		for (StoryDecoration d : chapter.decorations) {
			EAnimU ua = anims.get(d);
			if (ua != null)
				StoryDecor.draw(g, d, ua);
			else {
				Rectangle hb = StoryDecor.hitBox(d);
				g.setColor(Color.LIGHT_GRAY);
				g.drawRect(hb.x, hb.y, hb.width, hb.height);
				g.drawString("?", d.x - 3, d.y - hb.height / 2);
			}
		}
		if (decorMode && selectedDecor != null && chapter.decorations.contains(selectedDecor)) {
			Rectangle hb = StoryDecor.hitBox(selectedDecor);
			g.setColor(SELECT_COLOR);
			g.setStroke(new BasicStroke(3f));
			g.drawRect(hb.x, hb.y, hb.width, hb.height);
		}

		for (StoryStage s : list)
			StoryAssets.drawText(g, StoryUtil.stageName(pac, s), s.x, s.y - r - NAME_OFFSET, NAME_SIZE, s == selected ? SELECT_COLOR : Color.WHITE);

		if (selected != null && list.contains(selected)) {
			g.setColor(SELECT_COLOR);
			g.setStroke(new BasicStroke(3f));
			g.drawOval(selected.x - r - 4, selected.y - r - 4, r * 2 + 8, r * 2 + 8);
		}
	}

	//@return the size of one connector dot when drawn
	static int connectorDot(BufferedImage conn) {
		return conn != null ? drawnSide(conn, CONNECTOR_SIZE) : Math.max(CONNECTOR_SIZE, 1);
	}

	//@return the centers of the connector dots between two stages, each as {x, y}
	static List<int[]> connectorDots(StoryStage a, StoryStage b, BufferedImage conn, int r) {
		List<int[]> dots = new ArrayList<>();
		double dx = b.x - a.x, dy = b.y - a.y;
		double dist = Math.hypot(dx, dy);
		int dot = connectorDot(conn);
		double spacing = Math.max(1, CONNECTOR_SPACING);
		// distance from a stage center to the center of the nearest dot
		double gap = r + CONNECTOR_GAP + dot / 2.0;
		double usable = dist - 2 * gap;
		if (usable < 0)
			return dots;
		int n = (int) Math.floor(usable / spacing) + 1;
		double start = gap + (usable - (n - 1) * spacing) / 2;
		double ux = dx / dist, uy = dy / dist;
		for (int i = 0; i < n; i++) {
			double t = start + i * spacing;
			dots.add(new int[] { (int) Math.round(a.x + ux * t), (int) Math.round(a.y + uy * t) });
		}
		return dots;
	}

	//draws connector dots
	static void drawConnector(Graphics2D g, StoryStage a, StoryStage b, BufferedImage conn, int r) {
		int dot = connectorDot(conn);
		for (int[] p : connectorDots(a, b, conn, r)) {
			if (conn != null)
				drawCentered(g, conn, p[0], p[1], CONNECTOR_SIZE);
			else {
				g.setColor(Color.WHITE);
				g.fillOval(p[0] - dot / 2, p[1] - dot / 2, dot, dot);
			}
		}
	}
}
