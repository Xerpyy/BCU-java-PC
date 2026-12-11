package page.story;

import common.battle.BasisSet;
import common.pack.PackData.UserPack;
import common.pack.story.Story;
import common.pack.story.StoryChapter;
import common.pack.story.StoryDecoration;
import common.pack.story.StoryMedalSave;
import common.pack.story.StoryProgress;
import common.pack.story.StoryStage;
import common.system.P;
import common.system.VImg;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeImage;
import common.system.fake.FakeTransform;
import common.util.anim.AnimU;
import common.util.anim.EAnimU;
import common.util.unit.AbEnemy;
import common.util.unit.Form;
import main.MainBCU;
import utilpc.awt.FG2D;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static page.story.StorySettings.*;

/**
 * The map of a story chapter. The chapter background is drawn in raw size (times
 * MAP_ZOOM) with the stages as markers connected in order
 * On top are the chapter select bar, the stage select row
 * Click a stage (on the map or in the stage row) to select it, the cat walks there. Drag the
 * map to look around. The attack button starts the selected stage.
 */
class StoryPlayView extends JPanel {

	private static final long serialVersionUID = 1L;

	interface Host {

		//the attack button was pressed with this stage selected
		void attack(StoryChapter c, StoryStage s);

		void lineup();

		//the stage data button was pressed with this stage selected
		void stageData(StoryChapter c, StoryStage s);

		/**
		 * @param rich true for the rich cat switch, false for the sniper cat switch
		 * @return whether the switch is on
		 */
		boolean isPowerupOn(boolean rich);
		/**
		 * @return whether the stage allows the switch. A switch that is not allowed is shown off
		 *         and dimmed and cannot be changed while that stage is selected
		 */
		boolean isPowerupAllowed(StoryChapter c, StoryStage s, boolean rich);
		//@return how many star difficulties the stage has
		int starCount(StoryChapter c, StoryStage s);
		//@return the chosen star difficulty of the stage, counted from 0
		int getStar(StoryChapter c, StoryStage s);
		//the user chose a star difficulty for the stage, counted from 0
		void setStar(StoryChapter c, StoryStage s, int star);
		void togglePowerup(boolean rich);
		//the selected chapter or stage changed, s is null if the chapter has no stages
		void selected(StoryChapter c, StoryStage s);
		//@return the medals to show next to the stage name, best first
		List<StoryMedalSave.Item> medalItems(StoryChapter c, StoryStage s);
		//@return 0 for a stage that is not complete, 1 for complete1, 2 for complete2
		int stageCompletion(StoryChapter c, StoryStage s);
		//@return 0 for a chapter that is not complete, 1 for complete1, 2 for complete2
		int chapterCompletion(StoryChapter c);
		//the info button was pressed, show what the medals of the stage need
		void showMedalInfo(StoryChapter c, StoryStage s);
		//@return the enemies that appear in the stage, each once
		List<AbEnemy> enemies(StoryChapter c, StoryStage s);
	}

	private final UserPack pac;
	private final Story story;
	private final StoryProgress progress;
	private final Host host;
	private int chapterIdx = -1, stageIdx = -1;
	private BufferedImage bg;
	private boolean[] unlocked = new boolean[0];
	private int unlockedChapters;

	/**
	 * position of the cat along the stages of the chapter: 2.5 is half way between stage 2
	 * and stage 3
	 */
	private double catT;
	private int catTarget;
	//the first unit of the lineup, shown instead of the cat
	private Form unitForm;
	private EAnimU unitAnim;
	//decorations of the shown chapter, and the time left over of their animations
	private final StoryDecor.Anims decorAnims = new StoryDecor.Anims();
	private double decorAcc;
	private AnimU.UType unitType;
	private double animAcc;
	private boolean faceRight;
	private double camX, camY, rowScroll;
	private boolean following = true;
	private long lastTick;
	private Rectangle chapterRect = new Rectangle(), leftArrow = new Rectangle(), rightArrow = new Rectangle();
	private Rectangle attackBtn = new Rectangle(), lineupBtn = new Rectangle(), stageDataBtn = new Rectangle();
	private Rectangle infoRect = new Rectangle(), medalInfoBtn = new Rectangle();
	private Rectangle richBtn = new Rectangle(), sniperBtn = new Rectangle();
	//incoming enemies: the panel, the visible part of the icons, what is shown, and the scroll position in pixels
	private Rectangle enemyRect = new Rectangle(), enemyView = new Rectangle();
	private StoryChapter enemyChapter;
	private int enemyStage = -2, enemyScroll, enemyContent, pressScroll;
	private List<BufferedImage> enemyImgs = new ArrayList<>();
	private boolean pressOnEnemy;
	private Rectangle[] starRects = new Rectangle[0];
	private Rectangle[] stageRects = new Rectangle[0];
	//the map layer when JOGL is on, null if the map is drawn by Swing
	private StoryGLMap glMap;
	private UiLayer uiLayer;
	private boolean pressed, pressOnUi, dragged;
	private int pressX, pressY;
	private double pressCamX, pressCamY;

	StoryPlayView(UserPack pac, Story story, StoryProgress progress, Host host) {
		this.pac = pac;
		this.story = story;
		this.progress = progress;
		this.host = host;
		setBackground(new Color(30, 30, 30));
		MouseAdapter ma = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				if (!SwingUtilities.isLeftMouseButton(e))
					return;
				pressed = true;
				dragged = false;
				pressX = e.getX();
				pressY = e.getY();
				pressCamX = camX;
				pressCamY = camY;
				pressOnUi = isUi(e.getX(), e.getY());
				pressOnEnemy = enemyRect.contains(e.getX(), e.getY());
				pressScroll = enemyScroll;
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (pressed && pressOnEnemy) {
					// dragging the list scrolls it
					int dy = e.getY() - pressY;
					if (dragged || Math.abs(dy) >= 6) {
						dragged = true;
						setEnemyScroll(pressScroll - dy);
					}
					return;
				}
				if (!pressed || pressOnUi)
					return;
				int dx = e.getX() - pressX, dy = e.getY() - pressY;
				if (!dragged && Math.hypot(dx, dy) < 6)
					return;
				dragged = true;
				following = false;
				camX = pressCamX - dx;
				camY = pressCamY - dy;
				clampCamera(getWidth(), getHeight());
				repaint();
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (!pressed || !SwingUtilities.isLeftMouseButton(e))
					return;
				pressed = false;
				if (!dragged)
					click(e.getX(), e.getY());
			}
		};
		addMouseListener(ma);
		addMouseMotionListener(ma);
		addMouseWheelListener(e -> {
			if (enemyRect.contains(e.getPoint()))
				setEnemyScroll(enemyScroll + (int) Math.round(e.getPreciseWheelRotation() * ENEMY_SCROLL_STEP));
		});
		if (MainBCU.USE_JOGL)
			initGL();
	}

	//JOGL stuff
	private void initGL() {
		try {
			StoryGLMap m = new StoryGLMap(this::paintMapGL);
			uiLayer = new UiLayer();
			for (JComponent layer : new JComponent[] { uiLayer, m }) {
				MouseAdapter fw = new MouseAdapter() {
					@Override
					public void mousePressed(MouseEvent e) {
						forward(layer, e);
					}

					@Override
					public void mouseDragged(MouseEvent e) {
						forward(layer, e);
					}

					@Override
					public void mouseReleased(MouseEvent e) {
						forward(layer, e);
					}

					@Override
					public void mouseWheelMoved(MouseWheelEvent e) {
						forward(layer, e);
					}
				};
				layer.addMouseListener(fw);
				layer.addMouseMotionListener(fw);
				layer.addMouseWheelListener(fw);
			}
			setLayout(null);
			// the first one added is on top
			add(uiLayer);
			add(m);
			glMap = m;
		} catch (Throwable t) {
			t.printStackTrace();
			glMap = null;
			uiLayer = null;
			removeAll();
			setLayout(new FlowLayout());
		}
	}

	private void forward(Component from, MouseEvent e) {
		dispatchEvent(SwingUtilities.convertMouseEvent(from, e, this));
	}

	//the layers fill this view
	@Override
	public void doLayout() {
		if (glMap == null) {
			super.doLayout();
			return;
		}
		glMap.setBounds(0, 0, getWidth(), getHeight());
		uiLayer.setBounds(0, 0, getWidth(), getHeight());
	}

	//the layers overlap
	@Override
	public boolean isOptimizedDrawingEnabled() {
		return glMap == null;
	}

	//the ui of the GL mode, painted over the map layer
	private final class UiLayer extends JComponent {

		private static final long serialVersionUID = 1L;

		UiLayer() {
			setOpaque(false);
			setFocusable(false);
		}

		@Override
		protected void paintComponent(Graphics g0) {
			Graphics2D g = (Graphics2D) g0.create();
			try {
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				int w = getWidth(), h = getHeight();
				prepareView(w, h);
				if (bg == null && chapter() != null) {
					g.setColor(Color.LIGHT_GRAY);
					g.drawString("No background image", 20, h / 2);
				}
				paintUi(g, w, h);
			} finally {
				g.dispose();
			}
		}
	}

	//the layout of the ui and the camera, only depends on the size and the state, so it can be done again any time
	private void prepareView(int w, int h) {
		layoutUi(w, h);
		StoryChapter c = chapter();
		if (c != null) {
			if (following)
				updateCamera(c, w, h);
			else
				clampCamera(w, h);
		}
	}

	//incoming enemies
	private void setEnemyScroll(int v) {
		enemyScroll = Math.max(0, Math.min(v, Math.max(0, enemyContent - enemyView.height)));
		repaint();
	}

	//@return the icon of the enemy, null if it has none
	private static BufferedImage iconOf(AbEnemy e) {
		VImg v = e == null ? null : e.getIcon();
		FakeImage fi = v == null ? null : v.getImg();
		Object b = fi == null ? null : fi.bimg();
		return b instanceof BufferedImage ? (BufferedImage) b : null;
	}

	private int enemyColumns() {
		int inner = ENEMY_PANEL_WIDTH - 2 * ENEMY_PADDING - ENEMY_SCROLLBAR_WIDTH - ENEMY_ICON_SPACING;
		return Math.max(1, (inner + ENEMY_ICON_SPACING) / (ENEMY_ICON_WIDTH + ENEMY_ICON_SPACING));
	}

	//places the panel
	private void layoutEnemies(int h) {
		StoryChapter c = chapter();
		if (c != enemyChapter || stageIdx != enemyStage) {
			enemyChapter = c;
			enemyStage = stageIdx;
			enemyScroll = 0;
			enemyImgs = new ArrayList<>();
			if (c != null && stageIdx >= 0)
				for (AbEnemy e : host.enemies(c, c.stages.get(stageIdx)))
					enemyImgs.add(iconOf(e));
		}
		int x = infoRect.x, y = medalInfoBtn.y + medalInfoBtn.height + ENEMY_GAP_Y;
		int bottom = h - UI_MARGIN;
		if (ENEMY_PANEL_HEIGHT >= 0)
			bottom = y + ENEMY_PANEL_HEIGHT;
		else {
			// stop above the buttons that are below the panel
			List<Rectangle> below = new ArrayList<>();
			below.add(attackBtn);
			below.add(lineupBtn);
			below.add(stageDataBtn);
			below.add(richBtn);
			below.add(sniperBtn);
			for (Rectangle r : starRects)
				below.add(r);
			for (Rectangle r : below)
				if (r.x < x + ENEMY_PANEL_WIDTH && r.x + r.width > x && r.y >= y)
					bottom = Math.min(bottom, r.y - ENEMY_GAP_Y);
		}
		int viewH = bottom - y - ENEMY_TITLE_HEIGHT - ENEMY_PADDING;
		if (enemyChapter == null || stageIdx < 0 || viewH < ENEMY_ICON_HEIGHT) {
			enemyRect = new Rectangle();
			enemyView = new Rectangle();
			return;
		}
		enemyRect = new Rectangle(x, y, ENEMY_PANEL_WIDTH, bottom - y);
		enemyView = new Rectangle(x + ENEMY_PADDING, y + ENEMY_TITLE_HEIGHT, ENEMY_PANEL_WIDTH - 2 * ENEMY_PADDING, viewH);
		int rows = (enemyImgs.size() + enemyColumns() - 1) / enemyColumns();
		enemyContent = rows == 0 ? 0 : rows * (ENEMY_ICON_HEIGHT + ENEMY_ICON_SPACING) - ENEMY_ICON_SPACING;
		enemyScroll = Math.max(0, Math.min(enemyScroll, Math.max(0, enemyContent - enemyView.height)));
	}

	private void paintEnemies(Graphics2D g) {
		if (enemyRect.isEmpty())
			return;
		g.setColor(INFO_COLOR);
		g.fillRoundRect(enemyRect.x, enemyRect.y, enemyRect.width, enemyRect.height, INFO_ARC, INFO_ARC);
		Rectangle title = new Rectangle(enemyRect.x, enemyRect.y, enemyRect.width, ENEMY_TITLE_HEIGHT);
		drawFit(g, ENEMY_TITLE, title, ENEMY_TITLE_SIZE, Color.WHITE);
		Shape oldClip = g.getClip();
		g.clipRect(enemyView.x, enemyView.y, enemyView.width, enemyView.height);
		int cols = enemyColumns();
		for (int i = 0; i < enemyImgs.size(); i++) {
			int ix = enemyView.x + (i % cols) * (ENEMY_ICON_WIDTH + ENEMY_ICON_SPACING);
			int iy = enemyView.y + (i / cols) * (ENEMY_ICON_HEIGHT + ENEMY_ICON_SPACING) - enemyScroll;
			if (iy + ENEMY_ICON_HEIGHT < enemyView.y || iy > enemyView.y + enemyView.height)
				continue;
			BufferedImage img = enemyImgs.get(i);
			if (img == null) {
				g.setColor(ENEMY_ICON_BACK_COLOR);
				g.fillRoundRect(ix, iy, ENEMY_ICON_WIDTH, ENEMY_ICON_HEIGHT, 8, 8);
				g.setColor(Color.WHITE);
				g.drawString("?", ix + ENEMY_ICON_WIDTH / 2 - 3, iy + ENEMY_ICON_HEIGHT / 2 + 5);
				continue;
			}
			double sc = Math.min(ENEMY_ICON_WIDTH / (double) img.getWidth(), ENEMY_ICON_HEIGHT / (double) img.getHeight());
			int dw = (int) Math.round(img.getWidth() * sc), dh = (int) Math.round(img.getHeight() * sc);
			g.drawImage(img, ix + (ENEMY_ICON_WIDTH - dw) / 2, iy + (ENEMY_ICON_HEIGHT - dh) / 2, dw, dh, null);
		}
		g.setClip(oldClip);
		if (enemyContent > enemyView.height) {
			// scroll bar
			int bh = Math.max(20, (int) Math.round(enemyView.height * (double) enemyView.height / enemyContent));
			int by = enemyView.y + (int) Math.round((enemyView.height - bh) * (enemyScroll / (double) (enemyContent - enemyView.height)));
			g.setColor(ENEMY_BAR_COLOR);
			g.fillRoundRect(enemyRect.x + enemyRect.width - ENEMY_PADDING / 2 - ENEMY_SCROLLBAR_WIDTH, by, ENEMY_SCROLLBAR_WIDTH, bh, ENEMY_SCROLLBAR_WIDTH, ENEMY_SCROLLBAR_WIDTH);
		}
	}

	// ---- state ----

	private StoryChapter chapter() {
		return chapterIdx >= 0 && chapterIdx < story.chapters.size() ? story.chapters.get(chapterIdx) : null;
	}
	/**
	 * show the last selected chapter and stage, the first chapter and stage if they are not
	 * known or not unlocked
	 */
	void start(String chapterId, String stageId) {
		refreshUnit();
		int ci = 0;
		for (int i = 0; i < story.chapters.size(); i++)
			if (story.chapters.get(i).id.equals(chapterId) && progress.isChapterUnlocked(i))
				ci = i;
		showChapter(ci, stageId);
	}
	private void refreshUnlocks() {
		unlockedChapters = progress.unlockedChapterCount();
		StoryChapter c = chapter();
		unlocked = new boolean[c == null ? 0 : c.stages.size()];
		for (int i = 0; i < unlocked.length; i++)
			unlocked[i] = progress.isStageUnlocked(c, i);
	}

	private void showChapter(int ci, String stageId) {
		chapterIdx = ci;
		StoryChapter c = chapter();
		bg = c == null ? null : StoryAssets.background(pac, c.background);
		decorAnims.clear();
		if (c != null)
			setBackground(new Color(c.color));
		refreshUnlocks();
		int si = -1;
		if (c != null && !c.stages.isEmpty()) {
			si = 0;
			for (int i = 0; i < c.stages.size(); i++)
				if (c.stages.get(i).id.equals(stageId) && unlocked[i])
					si = i;
		}
		stageIdx = si;
		catT = catTarget = Math.max(0, si);
		rowScroll = targetScroll();
		following = true;
		notifySelected();
		repaint();
	}

	private void notifySelected() {
		StoryChapter c = chapter();
		host.selected(c, c != null && stageIdx >= 0 ? c.stages.get(stageIdx) : null);
	}

	private void changeChapter(int d) {
		int ni = chapterIdx + d;
		if (ni < 0 || ni >= unlockedChapters)
			return;
		showChapter(ni, "");
	}

	//@return false if the stage is locked or does not exist
	boolean selectStage(int si) {
		StoryChapter c = chapter();
		if (c == null || si < 0 || si >= c.stages.size() || !unlocked[si])
			return false;
		if (si != stageIdx) {
			stageIdx = si;
			catTarget = si;
			following = true;
			notifySelected();
		}
		repaint();
		return true;
	}
	/**
	 * a stage was cleared for the first time: update what is unlocked, and walk on to the
	 * next stage if the cleared stage is the selected one
	 */
	void stageCleared(StoryChapter c, StoryStage s) {
		refreshUnlocks();
		StoryChapter cur = chapter();
		if (cur == c) {
			int i = cur.stages.indexOf(s);
			if (i >= 0 && i == stageIdx && i + 1 < cur.stages.size())
				selectStage(i + 1);
		}
		repaint();
	}

	int selectedStage() {
		return stageIdx;
	}

	int selectedChapter() {
		return chapterIdx;
	}

	// ---- animation ----

	void tick() {
		long now = System.nanoTime();
		double dt = lastTick == 0 ? 0 : Math.min(0.1, (now - lastTick) / 1e9);
		lastTick = now;
		advance(dt);
	}


	//move the cat and the stage row on by some seconds
	void advance(double dt) {
		boolean moving = false;
		StoryChapter c = chapter();
		if (c != null && !c.stages.isEmpty() && catT != catTarget) {
			moveCat(c, dt);
			moving = true;
		}
		EAnimU ua = unitAnim(catT != catTarget);
		if (ua != null) {
			animAcc += dt * ANIM_FPS;
			while (animAcc >= 1) {
				ua.update(true);
				animAcc -= 1;
			}
			moving = true;
		}
		StoryChapter dc = chapter();
		if (dc != null && !dc.decorations.isEmpty()) {
			// make the animations of the decorations, then keep them playing
			for (StoryDecoration d : dc.decorations)
				decorAnims.get(d);
			decorAcc += dt * ANIM_FPS;
			while (decorAcc >= 1) {
				decorAnims.update();
				decorAcc -= 1;
			}
			moving = true;
		}
		double ts = targetScroll();
		if (Math.abs(ts - rowScroll) > 0.5) {
			rowScroll += (ts - rowScroll) * Math.min(1, dt * ROW_SCROLL_SPEED);
			moving = true;
		} else
			rowScroll = ts;
		if (moving)
			repaint();
	}


	//walk along the lines between the stages
	private void moveCat(StoryChapter c, double dt) {
		int n = c.stages.size();
		double left = dt;
		while (left > 0 && catT != catTarget) {
			int dir = catTarget > catT ? 1 : -1;
			int seg = dir > 0 ? (int) Math.floor(catT) : (int) Math.ceil(catT) - 1;
			if (seg < 0 || seg + 1 >= n) {
				catT = catTarget;
				break;
			}
			int w = dir > 0 ? seg + 1 : seg;
			StoryStage a = c.stages.get(seg), b = c.stages.get(seg + 1);
			double len = Math.max(1, Math.hypot(b.x - a.x, b.y - a.y));
			double dx = dir > 0 ? b.x - a.x : a.x - b.x;
			if (dx > 0)
				faceRight = true;
			else if (dx < 0)
				faceRight = false;
			double need = Math.abs(w - catT) * len / CAT_SPEED;
			if (need <= left) {
				catT = w;
				left -= need;
			} else {
				catT += dir * left * CAT_SPEED / len;
				left = 0;
			}
		}
	}

	//@return where the cat is, in background pixels
	private double[] catPos(StoryChapter c) {
		int n = c.stages.size();
		if (n == 0)
			return null;
		if (n == 1)
			return new double[]{c.stages.get(0).x, c.stages.get(0).y};
		int i = Math.max(0, Math.min((int) Math.floor(catT), n - 2));
		double f = catT - i;
		StoryStage a = c.stages.get(i), b = c.stages.get(i + 1);
		return new double[]{a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f};
	}

	private void updateCamera(StoryChapter c, int w, int h) {
		double[] cp = catPos(c);
		if (cp != null) {
			camX = cp[0] * MAP_ZOOM - w / 2.0;
			camY = cp[1] * MAP_ZOOM - h * CAMERA_FOCUS_Y;
		}
		clampCamera(w, h);
	}

	//background camera stuff
	private void clampCamera(int w, int h) {
		if (bg == null)
			return;
		double mw = bg.getWidth() * MAP_ZOOM, mh = bg.getHeight() * MAP_ZOOM;
		camX = mw <= w ? -(w - mw) / 2 : Math.max(0, Math.min(mw - w, camX));
		camY = mh <= h ? -(h - mh) / 2 : Math.max(0, Math.min(mh - h, camY));
	}

	// ---- unit of the lineup ----

	//pick the first unit of the current lineup again, call when the lineup may have changed
	void refreshUnit() {
		// the unit chosen in the editor comes first
		Form f = story.getIcon();
		if (f == null && USE_LINEUP_UNIT) {
			try {
				Form[][] fs = BasisSet.current().sele.lu.fs;
				for (int i = 0; i < fs.length && f == null; i++)
					for (int j = 0; j < fs[i].length && f == null; j++)
						f = fs[i][j];
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		if (f == unitForm && (f == null || unitAnim != null))
			return;
		unitForm = f;
		unitAnim = null;
		unitType = null;
		repaint();
	}

	/**
	 * @return the animation of the unit for walking or standing, null if there is no unit or
	 *         its animation cannot be loaded
	 */
	private EAnimU unitAnim(boolean walking) {
		if (unitForm == null)
			return null;
		AnimU.UType want = walking ? UNIT_MOVE_ANIM : UNIT_IDLE_ANIM;
		if (unitAnim == null || want != unitType) {
			try {
				unitAnim = unitForm.getEAnim(want);
				unitType = want;
				animAcc = 0;
			} catch (Exception e) {
				e.printStackTrace();
				unitForm = null;
				unitAnim = null;
				return null;
			}
		}
		return unitAnim;
	}

	private boolean drawUnit(Graphics2D mg, int cx, int cy) {
		EAnimU ua = unitAnim(catT != catTarget);
		if (ua == null)
			return false;
		Graphics2D ug = (Graphics2D) mg.create();
		try {
			ug.translate(cx, cy + UNIT_OFFSET_Y);
			if (faceRight == UNIT_FACES_LEFT)
				ug.scale(-1, 1);
			ua.draw(new FG2D(ug), new P(0, 0), UNIT_SCALE);
			return true;
		} catch (Exception e) {
			e.printStackTrace();
			unitForm = null;
			unitAnim = null;
			return false;
		} finally {
			ug.dispose();
		}
	}

	// ---- layout ----

	private static Dimension scaled(BufferedImage img, int setting, double fallbackRatio) {
		if (img == null) {
			int w = setting > 0 ? setting : 100;
			return new Dimension(w, (int) Math.round(w * fallbackRatio));
		}
		if (setting <= 0)
			return new Dimension(img.getWidth(), img.getHeight());
		return new Dimension(setting, Math.max(1, (int) Math.round(img.getHeight() * (double) setting / img.getWidth())));
	}

	private double targetScroll() {
		if (stageIdx < 0)
			return 0;
		Dimension sd = scaled(StoryAssets.ui(STAGE_BOX_FILE), STAGE_BOX_WIDTH, 0.3);
		return stageIdx * (double) (sd.width + STAGE_BOX_SPACING);
	}

	private void layoutUi(int w, int h) {
		Dimension cd = scaled(StoryAssets.ui(CHAPTER_BOX_FILE), CHAPTER_BOX_WIDTH, 0.18);
		chapterRect = new Rectangle((w - cd.width) / 2, UI_MARGIN, cd.width, cd.height);

		Dimension ld = scaled(StoryAssets.ui(ARROW_LEFT_FILE), ARROW_WIDTH, 1);
		Dimension rd = scaled(StoryAssets.ui(ARROW_RIGHT_FILE), ARROW_WIDTH, 1);
		leftArrow = new Rectangle(chapterRect.x - ARROW_GAP - ld.width, chapterRect.y + (cd.height - ld.height) / 2, ld.width, ld.height);
		rightArrow = new Rectangle(chapterRect.x + cd.width + ARROW_GAP, chapterRect.y + (cd.height - rd.height) / 2, rd.width, rd.height);

		Dimension sd = scaled(StoryAssets.ui(STAGE_BOX_FILE), STAGE_BOX_WIDTH, 0.3);
		int rowY = chapterRect.y + cd.height + STAGE_ROW_GAP;
		StoryChapter c = chapter();
		int n = c == null ? 0 : c.stages.size();
		stageRects = new Rectangle[n];
		for (int i = 0; i < n; i++) {
			int x = (int) Math.round(w / 2.0 - sd.width / 2.0 + i * (double) (sd.width + STAGE_BOX_SPACING) - rowScroll);
			stageRects[i] = new Rectangle(x, rowY, sd.width, sd.height);
		}

		attackBtn = place(ATTACK_CORNER, ATTACK_X, ATTACK_Y, scaled(StoryAssets.ui(ATTACK_FILE), ATTACK_WIDTH, 0.5), w, h);
		lineupBtn = place(LINEUP_CORNER, LINEUP_X, LINEUP_Y, scaled(StoryAssets.ui(LINEUP_FILE), LINEUP_WIDTH, 0.5), w, h);
		stageDataBtn = place(STAGE_DATA_CORNER, STAGE_DATA_X, STAGE_DATA_Y, scaled(StoryAssets.ui(STAGE_DATA_FILE), STAGE_DATA_WIDTH, 0.5), w, h);

		// rich cat and sniper cat switches, the first one next to the corner
		Dimension rd2 = scaled(StoryAssets.ui(RICH_ON_FILE), POWERUP_WIDTH, 1);
		Dimension sd2 = scaled(StoryAssets.ui(SNIPER_ON_FILE), POWERUP_WIDTH, 1);
		richBtn = place(POWERUP_CORNER, POWERUP_X, POWERUP_Y >= 0 ? POWERUP_Y : 0, rd2, w, h);
		sniperBtn = place(POWERUP_CORNER, POWERUP_X + rd2.width + POWERUP_SPACING, POWERUP_Y >= 0 ? POWERUP_Y : 0, sd2, w, h);
		if (POWERUP_Y < 0) {
			richBtn.y = lineupBtn.y - POWERUP_GAP_Y - rd2.height;
			sniperBtn.y = lineupBtn.y - POWERUP_GAP_Y - sd2.height;
		}

		// one star per difficulty of the selected stage, the first one next to the corner
		StoryChapter cur = chapter();
		int starN = cur != null && stageIdx >= 0 ? Math.max(1, host.starCount(cur, cur.stages.get(stageIdx))) : 0;
		starRects = new Rectangle[starN];
		Dimension std = scaled(StoryAssets.ui(STAR_ON_FILE), STAR_WIDTH, 1);
		for (int i = 0; i < starN; i++) {
			Rectangle sr = place(STAR_CORNER, STAR_X + i * (std.width + STAR_SPACING), STAR_Y >= 0 ? STAR_Y : 0, std, w, h);
			if (STAR_Y < 0)
				sr.y = attackBtn.y - STAR_GAP_Y - std.height;
			starRects[i] = sr;
		}

		int rowBottom = rowY + sd.height;
		infoRect = new Rectangle(INFO_X, INFO_Y >= 0 ? INFO_Y : rowBottom + INFO_GAP_Y, INFO_WIDTH, INFO_NAME_HEIGHT);
		Dimension imd = scaled(StoryAssets.medal(MEDAL_INFO_NAME), MEDAL_INFO_WIDTH, 1);
		medalInfoBtn = new Rectangle(infoRect.x + MEDAL_INFO_X, infoRect.y + infoRect.height + MEDAL_INFO_GAP_Y, imd.width, imd.height);
		layoutEnemies(h);
	}

	static Rectangle place(Corner corner, int x, int y, Dimension d, int w, int h) {
		boolean left = corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT;
		boolean top = corner == Corner.TOP_LEFT || corner == Corner.TOP_RIGHT;
		return new Rectangle(left ? x : w - x - d.width, top ? y : h - y - d.height, d.width, d.height);
	}

	//@return whether the selected stage allows the switch, true if no stage is selected
	private boolean powerupAllowed(boolean rich) {
		StoryChapter c = chapter();
		return c == null || stageIdx < 0 || host.isPowerupAllowed(c, c.stages.get(stageIdx), rich);
	}

	private boolean leftActive() {
		return chapterIdx > 0;
	}

	private boolean rightActive() {
		return chapterIdx + 1 < unlockedChapters;
	}

	//input
	private boolean isUi(int x, int y) {
		if (chapterRect.contains(x, y) || leftArrow.contains(x, y) || rightArrow.contains(x, y) || attackBtn.contains(x, y) || lineupBtn.contains(x, y) || stageDataBtn.contains(x, y) || richBtn.contains(x, y) || sniperBtn.contains(x, y) || medalInfoBtn.contains(x, y) || enemyRect.contains(x, y))
			return true;
		for (Rectangle r : starRects)
			if (r.contains(x, y))
				return true;
		for (Rectangle r : stageRects)
			if (r.contains(x, y))
				return true;
		return false;
	}

	private void click(int x, int y) {
		if (leftArrow.contains(x, y)) {
			if (leftActive())
				changeChapter(-1);
			return;
		}
		if (rightArrow.contains(x, y)) {
			if (rightActive())
				changeChapter(1);
			return;
		}
		for (int i = 0; i < stageRects.length; i++)
			if (stageRects[i].contains(x, y)) {
				selectStage(i);
				return;
			}
		if (attackBtn.contains(x, y)) {
			StoryChapter c = chapter();
			if (c != null && stageIdx >= 0)
				host.attack(c, c.stages.get(stageIdx));
			return;
		}
		if (lineupBtn.contains(x, y)) {
			host.lineup();
			return;
		}
		if (stageDataBtn.contains(x, y)) {
			StoryChapter c = chapter();
			if (c != null && stageIdx >= 0)
				host.stageData(c, c.stages.get(stageIdx));
			return;
		}
		if (medalInfoBtn.contains(x, y)) {
			StoryChapter c = chapter();
			if (c != null && stageIdx >= 0)
				host.showMedalInfo(c, c.stages.get(stageIdx));
			return;
		}
		if (richBtn.contains(x, y)) {
			if (powerupAllowed(true)) {
				host.togglePowerup(true);
				repaint();
			}
			return;
		}
		if (sniperBtn.contains(x, y)) {
			if (powerupAllowed(false)) {
				host.togglePowerup(false);
				repaint();
			}
			return;
		}
		for (int i = 0; i < starRects.length; i++)
			if (starRects[i].contains(x, y)) {
				StoryChapter c = chapter();
				if (c != null && stageIdx >= 0) {
					host.setStar(c, c.stages.get(stageIdx), i);
					repaint();
				}
				return;
			}
		if (chapterRect.contains(x, y) || enemyRect.contains(x, y))
			return;

		StoryChapter c = chapter();
		if (c == null)
			return;
		double wx = (x + Math.round(camX)) / MAP_ZOOM, wy = (y + Math.round(camY)) / MAP_ZOOM;
		int r = StoryMapView.radius();
		for (int i = c.stages.size() - 1; i >= 0; i--) {
			StoryStage s = c.stages.get(i);
			if (Math.hypot(s.x - wx, s.y - wy) <= r) {
				selectStage(i);
				return;
			}
		}
	}

	//painting

	@Override
	protected void paintComponent(Graphics g0) {
		super.paintComponent(g0);
		// JOGL: the map and the ui are in the layers on top of this view
		if (glMap != null)
			return;
		Graphics2D g = (Graphics2D) g0.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			int w = getWidth(), h = getHeight();
			layoutUi(w, h);
			paintMap(g, w, h);
			paintUi(g, w, h);
		} finally {
			g.dispose();
		}
	}

	//The same as paintMap, but to the OpenGL graphics
	void paintMapGL(FakeGraphics g, StoryGLImages images, int w, int h) {
		prepareView(w, h);
		Color back = getBackground();
		g.setColor(back.getRed(), back.getGreen(), back.getBlue());
		g.fillRect(0, 0, w, h);
		StoryChapter c = chapter();
		if (c == null)
			return;
		FakeTransform base = g.getTransform();
		try {
			g.translate(-Math.round(camX), -Math.round(camY));
			g.scale((float) MAP_ZOOM, (float) MAP_ZOOM);
			StoryGLImages.Img bgi = images.get(bg);
			if (bgi != null)
				bgi.draw(g, 0, 0, bgi.w, bgi.h);

			List<StoryStage> list = c.stages;
			StoryGLImages.Img conn = images.get(StoryAssets.connector());
			StoryGLImages.Img mark = images.get(StoryAssets.marker());
			BufferedImage connImg = StoryAssets.connector();
			int r = StoryMapView.radius();
			for (int i = 0; i + 1 < list.size(); i++) {
				setLocked(g, !unlocked[i + 1]);
				int dot = StoryMapView.connectorDot(connImg);
				for (int[] p : StoryMapView.connectorDots(list.get(i), list.get(i + 1), connImg, r)) {
					if (conn != null)
						conn.drawCentered(g, p[0], p[1], CONNECTOR_SIZE);
					else {
						g.setColor(255, 255, 255);
						g.fillOval(p[0] - dot / 2, p[1] - dot / 2, dot, dot);
					}
				}
			}
			for (int i = 0; i < list.size(); i++) {
				setLocked(g, !unlocked[i]);
				StoryStage s = list.get(i);
				if (mark != null)
					mark.drawCentered(g, s.x, s.y, MARKER_SIZE);
				else {
					g.setColor(255, 0, 0);
					g.fillOval(s.x - r, s.y - r, r * 2, r * 2);
					g.setColor(255, 255, 255);
					g.drawOval(s.x - r, s.y - r, r * 2, r * 2);
				}
			}
			g.setComposite(FakeGraphics.DEF, 0, 0);

			// decorations are above the connectors and stage markers, below the player figure
			for (StoryDecoration d : c.decorations) {
				EAnimU da = decorAnims.get(d);
				if (da != null)
					StoryDecor.drawGL(g, d, da);
			}
			g.setComposite(FakeGraphics.DEF, 0, 0);

			double[] cp = catPos(c);
			if (cp != null) {
				int cx = (int) Math.round(cp[0]), cy = (int) Math.round(cp[1]);
				if (!drawUnitGL(g, cx, cy)) {
					cy += CAT_OFFSET_Y;
					StoryGLImages.Img cat = images.get(StoryAssets.cat());
					if (cat != null)
						cat.drawCentered(g, cx, cy, CAT_SIZE);
					else {
						int cr = Math.max(8, CAT_SIZE / 2);
						g.setColor(255, 255, 255);
						g.fillOval(cx - cr, cy - cr, cr * 2, cr * 2);
						g.setColor(0, 0, 0);
						g.drawOval(cx - cr, cy - cr, cr * 2, cr * 2);
					}
				}
			}
		} finally {
			g.setTransform(base);
			g.setComposite(FakeGraphics.DEF, 0, 0);
		}
	}

	//a locked stage and what leads to it is drawn faded
	private static void setLocked(FakeGraphics g, boolean locked) {
		if (locked)
			g.setComposite(FakeGraphics.TRANS, (int) (LOCKED_ALPHA * 256), 0);
		else
			g.setComposite(FakeGraphics.DEF, 0, 0);
	}

	private boolean drawUnitGL(FakeGraphics g, int cx, int cy) {
		EAnimU ua = unitAnim(catT != catTarget);
		if (ua == null)
			return false;
		FakeTransform at = g.getTransform();
		try {
			g.translate(cx, cy + UNIT_OFFSET_Y);
			if (faceRight == UNIT_FACES_LEFT)
				g.scale(-1, 1);
			ua.draw(g, new P(0, 0), UNIT_SCALE);
			return true;
		} catch (Exception e) {
			e.printStackTrace();
			unitForm = null;
			unitAnim = null;
			return false;
		} finally {
			g.setTransform(at);
		}
	}

	private void paintMap(Graphics2D g, int w, int h) {
		StoryChapter c = chapter();
		if (c == null)
			return;
		if (following)
			updateCamera(c, w, h);
		else
			clampCamera(w, h);

		Graphics2D mg = (Graphics2D) g.create();
		try {
			mg.translate(-Math.round(camX), -Math.round(camY));
			mg.scale(MAP_ZOOM, MAP_ZOOM);
			if (bg != null)
				mg.drawImage(bg, 0, 0, null);

			List<StoryStage> list = c.stages;
			BufferedImage conn = StoryAssets.connector();
			int r = StoryMapView.radius();
			for (int i = 0; i + 1 < list.size(); i++) {
				mg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, unlocked[i + 1] ? 1f : LOCKED_ALPHA));
				StoryMapView.drawConnector(mg, list.get(i), list.get(i + 1), conn, r);
			}
			for (int i = 0; i < list.size(); i++) {
				mg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, unlocked[i] ? 1f : LOCKED_ALPHA));
				StoryMapView.drawMarker(mg, list.get(i));
			}
			mg.setComposite(AlphaComposite.SrcOver);

			// decorations are above the connectors and stage markers, below the player figure
			for (StoryDecoration d : c.decorations) {
				EAnimU da = decorAnims.get(d);
				if (da != null)
					StoryDecor.draw(mg, d, da);
			}

			double[] cp = catPos(c);
			if (cp != null) {
				int cx = (int) Math.round(cp[0]), cy = (int) Math.round(cp[1]);
				if (!drawUnit(mg, cx, cy)) {
					cy += CAT_OFFSET_Y;
					BufferedImage cat = StoryAssets.cat();
					if (cat != null)
						StoryMapView.drawCentered(mg, cat, cx, cy, CAT_SIZE);
					else {
						int cr = Math.max(8, CAT_SIZE / 2);
						mg.setColor(Color.WHITE);
						mg.fillOval(cx - cr, cy - cr, cr * 2, cr * 2);
						mg.setColor(Color.BLACK);
						mg.drawOval(cx - cr, cy - cr, cr * 2, cr * 2);
					}
				}
			}
		} finally {
			mg.dispose();
		}
		if (bg == null) {
			g.setColor(Color.LIGHT_GRAY);
			g.drawString("No background image", 20, h / 2);
		}
	}

	//a name centered in a rectangle, made smaller if it does not fit
	private void drawFit(Graphics2D g, String text, Rectangle r, float size, Color fill) {
		float sz = size;
		Rectangle2D b = StoryAssets.bounds(g, text, sz);
		double max = r.width - 2.0 * TEXT_PADDING;
		if (b.getWidth() > max && b.getWidth() > 0) {
			sz = (float) Math.max(10, sz * max / b.getWidth());
		}
		// center on a fixed reference so all names sit on the same line
		Rectangle2D ref = StoryAssets.bounds(g, "Hg", sz);
		float baseline = (float) (r.y + r.height / 2.0 - (ref.getY() + ref.getHeight() / 2));
		StoryAssets.drawText(g, text, (float) (r.x + r.width / 2.0), baseline, sz, fill);
	}

	private void drawBox(Graphics2D g, BufferedImage img, Rectangle r) {
		if (img != null)
			g.drawImage(img, r.x, r.y, r.width, r.height, null);
		else {
			g.setColor(new Color(60, 40, 20));
			g.fillRoundRect(r.x, r.y, r.width, r.height, 20, 20);
			g.setColor(Color.WHITE);
			g.drawRoundRect(r.x, r.y, r.width, r.height, 20, 20);
		}
	}

	//draws a medal image @return the size drawn
	private Dimension drawMedalImage(Graphics2D g, String name, int x, int y, int width) {
		BufferedImage img = StoryAssets.medal(name);
		Dimension d = scaled(img, width, 1);
		if (img != null)
			g.drawImage(img, x, y, d.width, d.height, null);
		else {
			// missing file, show its name
			g.setColor(new Color(60, 40, 20));
			g.fillOval(x, y, d.width, d.height);
			g.setColor(Color.WHITE);
			g.drawOval(x, y, d.width, d.height);
			Font old = g.getFont();
			g.setFont(old.deriveFont(10f));
			g.drawString(name, x + 3, y + d.height / 2 + 4);
			g.setFont(old);
		}
		return d;
	}

	//complete1 or complete2 icon on a box, nothing if the level is 0
	private void drawComplete(Graphics2D g, int level, Rectangle box, int width, int dx, int dy) {
		if (level > 0)
			drawMedalImage(g, MEDAL_COMPLETE_NAME + level, box.x + dx, box.y + dy, width);
	}

	//the medals of the stage, right of the info panel
	private void drawMedals(Graphics2D g, StoryChapter c, StoryStage s) {
		List<StoryMedalSave.Item> items = host.medalItems(c, s);
		int x = infoRect.x + infoRect.width + MEDAL_GAP_X;
		for (StoryMedalSave.Item it : items) {
			Dimension d = scaled(StoryAssets.medal(it.file()), MEDAL_WIDTH, 1);
			drawMedalImage(g, it.file(), x, infoRect.y + (infoRect.height - d.height) / 2, MEDAL_WIDTH);
			x += d.width + MEDAL_SPACING;
		}
	}

	//a button, shown dimmed if it cannot be used. The label is only shown while its image is missing
	private void drawButton(Graphics2D g, BufferedImage img, Rectangle r, String label, boolean dim) {
		Composite old = g.getComposite();
		if (dim)
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
		drawBox(g, img, r);
		if (img == null)
			drawFit(g, label, r, STAGE_NAME_SIZE, Color.WHITE);
		g.setComposite(old);
	}

	//the rich cat or sniper cat switch, off and dimmed if the selected stage does not allow it
	private void drawPowerup(Graphics2D g, Rectangle r, boolean rich) {
		boolean allowed = powerupAllowed(rich);
		boolean on = allowed && host.isPowerupOn(rich);
		String file = rich ? (on ? RICH_ON_FILE : RICH_OFF_FILE) : (on ? SNIPER_ON_FILE : SNIPER_OFF_FILE);
		Composite old = g.getComposite();
		if (!allowed)
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, POWERUP_BANNED_ALPHA));
		BufferedImage img = StoryAssets.ui(file);
		drawBox(g, img, r);
		if (img == null)
			drawFit(g, (rich ? "Rich" : "Sniper") + (on ? " on" : " off"), r, STAGE_NAME_SIZE / 2, on ? SELECT_COLOR : Color.WHITE);
		g.setComposite(old);
	}

	 //a star of the difficulty selection: on for the chosen difficulty and the ones below it
	private void drawStar(Graphics2D g, Rectangle r, boolean on) {
		BufferedImage img = StoryAssets.ui(on ? STAR_ON_FILE : STAR_OFF_FILE);
		if (img != null) {
			g.drawImage(img, r.x, r.y, r.width, r.height, null);
			return;
		}
		// a five pointed star while the image is missing
		double cx = r.x + r.width / 2.0, cy = r.y + r.height / 2.0;
		double outer = Math.min(r.width, r.height) / 2.0, inner = outer * 0.45;
		int[] xs = new int[10], ys = new int[10];
		for (int k = 0; k < 10; k++) {
			double ang = -Math.PI / 2 + k * Math.PI / 5, rad = k % 2 == 0 ? outer : inner;
			xs[k] = (int) Math.round(cx + Math.cos(ang) * rad);
			ys[k] = (int) Math.round(cy + Math.sin(ang) * rad);
		}
		g.setColor(on ? SELECT_COLOR : Color.GRAY);
		g.fillPolygon(xs, ys, 10);
	}

	private void drawArrow(Graphics2D g, Rectangle r, boolean left, boolean active) {
		BufferedImage img = StoryAssets.ui(left ? ARROW_LEFT_FILE : ARROW_RIGHT_FILE);
		BufferedImage gray = StoryAssets.ui(left ? ARROW_LEFT_GRAY_FILE : ARROW_RIGHT_GRAY_FILE);
		Composite old = g.getComposite();
		if (!active) {
			if (gray != null)
				img = gray;
			else
				g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
		}
		if (img != null)
			g.drawImage(img, r.x, r.y, r.width, r.height, null);
		else {
			int[] xs = left ? new int[]{r.x + r.width, r.x, r.x + r.width} : new int[]{r.x, r.x + r.width, r.x};
			int[] ys = new int[]{r.y, r.y + r.height / 2, r.y + r.height};
			g.setColor(active ? new Color(70, 120, 200) : Color.GRAY);
			g.fillPolygon(xs, ys, 3);
		}
		g.setComposite(old);
	}

	private void paintUi(Graphics2D g, int w, int h) {
		StoryChapter c = chapter();

		// chapter select
		drawBox(g, StoryAssets.ui(CHAPTER_BOX_FILE), chapterRect);
		if (c != null)
			drawFit(g, StoryUtil.chapterName(pac, c), chapterRect, CHAPTER_NAME_SIZE, Color.WHITE);
		if (c != null)
			drawComplete(g, host.chapterCompletion(c), chapterRect, COMPLETE_CHAPTER_WIDTH, COMPLETE_CHAPTER_X, COMPLETE_CHAPTER_Y);
		drawArrow(g, leftArrow, true, leftActive());
		drawArrow(g, rightArrow, false, rightActive());

		// stage select
		if (c != null) {
			BufferedImage sb = StoryAssets.ui(STAGE_BOX_FILE);
			Composite old = g.getComposite();
			for (int i = 0; i < stageRects.length; i++) {
				Rectangle r = stageRects[i];
				if (r.x + r.width < 0 || r.x > w)
					continue;
				float a = i == stageIdx ? 1f : unlocked[i] ? UNSELECTED_ALPHA : LOCKED_ALPHA;
				g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
				drawBox(g, sb, r);
				drawFit(g, StoryUtil.stageName(pac, c.stages.get(i)), r, STAGE_NAME_SIZE, Color.WHITE);
				if (i == stageIdx) {
					g.setColor(SELECT_COLOR);
					g.setStroke(new BasicStroke(3f));
					g.drawRoundRect(r.x - 2, r.y - 2, r.width + 4, r.height + 4, 20, 20);
				}
				// after the highlight, so the icon is on top of it
				drawComplete(g, host.stageCompletion(c, c.stages.get(i)), r, COMPLETE_STAGE_WIDTH, COMPLETE_STAGE_X, COMPLETE_STAGE_Y);
			}
			g.setComposite(old);
			if (stageRects.length == 0) {
				g.setColor(Color.WHITE);
				g.drawString("This chapter has no stages", w / 2 - 70, chapterRect.y + chapterRect.height + STAGE_ROW_GAP + 20);
			}
		}

		// info on the selected stage, on the left
		if (c != null && stageIdx >= 0) {
			g.setColor(INFO_COLOR);
			g.fillRoundRect(infoRect.x, infoRect.y, infoRect.width, infoRect.height, INFO_ARC, INFO_ARC);
			drawFit(g, StoryUtil.stageName(pac, c.stages.get(stageIdx)), infoRect, INFO_NAME_SIZE, Color.WHITE);
			StoryStage cur = c.stages.get(stageIdx);
			drawComplete(g, host.stageCompletion(c, cur), infoRect, COMPLETE_INFO_WIDTH, COMPLETE_INFO_X, COMPLETE_INFO_Y);
			drawMedals(g, c, cur);
			drawButton(g, StoryAssets.medal(MEDAL_INFO_NAME), medalInfoBtn, "Info", false);
			paintEnemies(g);
		}

		// buttons
		boolean noStage = c == null || stageIdx < 0;
		drawButton(g, StoryAssets.ui(ATTACK_FILE), attackBtn, "Attack", noStage);
		drawButton(g, StoryAssets.ui(LINEUP_FILE), lineupBtn, "Lineup", false);
		drawButton(g, StoryAssets.ui(STAGE_DATA_FILE), stageDataBtn, "Stage data", noStage);
		drawPowerup(g, richBtn, true);
		drawPowerup(g, sniperBtn, false);
		int chosen = noStage ? 0 : host.getStar(c, c.stages.get(stageIdx));
		for (int i = 0; i < starRects.length; i++)
			drawStar(g, starRects[i], i <= chosen);
	}
}
