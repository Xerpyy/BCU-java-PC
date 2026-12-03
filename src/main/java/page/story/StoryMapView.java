package page.story;

import common.pack.PackData.UserPack;
import common.pack.story.StoryChapter;
import common.pack.story.StoryStage;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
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
				StoryStage hit = hit(e.getX(), e.getY());
				moved = false;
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

	//show a chapter, null to show nothing. Also reloads the background image
	void setChapter(UserPack p, StoryChapter c) {
		pac = p;
		chapter = c;
		bg = c == null ? null : StoryAssets.background(c.background);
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

		for (StoryStage s : list)
			StoryAssets.drawText(g, StoryUtil.stageName(pac, s), s.x, s.y - r - NAME_OFFSET, NAME_SIZE, s == selected ? SELECT_COLOR : Color.WHITE);

		if (selected != null && list.contains(selected)) {
			g.setColor(SELECT_COLOR);
			g.setStroke(new BasicStroke(3f));
			g.drawOval(selected.x - r - 4, selected.y - r - 4, r * 2 + 8, r * 2 + 8);
		}
	}

	//draws connector dots
	static void drawConnector(Graphics2D g, StoryStage a, StoryStage b, BufferedImage conn, int r) {
		double dx = b.x - a.x, dy = b.y - a.y;
		double dist = Math.hypot(dx, dy);
		int dot = conn != null ? drawnSide(conn, CONNECTOR_SIZE) : Math.max(CONNECTOR_SIZE, 1);
		double spacing = Math.max(1, CONNECTOR_SPACING);
		// distance from a stage center to the center of the nearest dot
		double gap = r + CONNECTOR_GAP + dot / 2.0;
		double usable = dist - 2 * gap;
		if (usable < 0)
			return;
		int n = (int) Math.floor(usable / spacing) + 1;
		double start = gap + (usable - (n - 1) * spacing) / 2;
		double ux = dx / dist, uy = dy / dist;
		for (int i = 0; i < n; i++) {
			double t = start + i * spacing;
			int cx = (int) Math.round(a.x + ux * t), cy = (int) Math.round(a.y + uy * t);
			if (conn != null)
				drawCentered(g, conn, cx, cy, CONNECTOR_SIZE);
			else {
				g.setColor(Color.WHITE);
				g.fillOval(cx - dot / 2, cy - dot / 2, dot, dot);
			}
		}
	}
}
