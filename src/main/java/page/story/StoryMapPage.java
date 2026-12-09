package page.story;

import common.CommonStatic;
import common.battle.BasisSet;
import common.pack.Context.ErrType;
import common.pack.PackData.UserPack;
import common.pack.story.Story;
import common.pack.story.StoryMedalIO;
import common.pack.story.StoryMedalSlot;
import common.pack.story.StoryMedalSave;
import common.pack.story.StoryChapter;
import common.pack.story.StoryProgress;
import common.pack.story.StorySave;
import common.pack.story.StorySaveIO;
import common.pack.story.StoryStage;
import common.pack.Identifier;
import common.util.stage.Limit;
import common.util.unit.AbEnemy;
import common.util.stage.SCDef;
import common.util.stage.Stage;
import main.Opts;
import page.JBTN;
import page.Page;
import page.basis.BasisPage;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Chapter and Stage selection.
 * Progress is kept in user/savedata/story.
 */
public class StoryMapPage extends Page {

	private static final long serialVersionUID = 1L;
	private final JBTN back = new JBTN(0, "back");
	private final UserPack pac;
	private final StorySave save;
	private final StoryProgress progress;
	private final StoryMedalSave medals;
	private final StoryPlayView view;
	private final Story story;
	private boolean started = false;
	//debug: keys that are down, and whether A + O already did its job for this press
	private final Set<Integer> held = new HashSet<>();
	private boolean debugDone;
	private StoryBattlePage battle;
	private StoryChapter fightChapter;
	private StoryStage fightStage;

	public StoryMapPage(Page p, UserPack pack, Story story) {
		super(p);
		pac = pack;
		this.story = story;
		save = StorySaveIO.load(pack.getSID(), story.id);
		medals = StoryMedalIO.load(pack.getSID(), story.id);
		progress = new StoryProgress(story, save);
		progress.unlockAll = StorySettings.UNLOCK_ALL;
		view = new StoryPlayView(pac, story, progress, new StoryPlayView.Host() {
			@Override
			public void attack(StoryChapter c, StoryStage s) {
				startBattle(c, s);
			}

			@Override
			public void lineup() {
				changePanel(new BasisPage(getThis()));
			}

			@Override
			public void stageData(StoryChapter c, StoryStage s) {
				showStageData(c, s);
			}

			@Override
			public boolean isPowerupOn(boolean rich) {
				return rich ? save.richCat : save.sniperCat;
			}

			@Override
			public boolean isPowerupAllowed(StoryChapter c, StoryStage s, boolean rich) {
				return powerupAllowed(c, s, rich);
			}

			@Override
			public int starCount(StoryChapter c, StoryStage s) {
				return StoryMapPage.this.starCount(s);
			}

			@Override
			public int getStar(StoryChapter c, StoryStage s) {
				return starOf(c, s);
			}

			@Override
			public void setStar(StoryChapter c, StoryStage s, int star) {
				save.setStar(c.id, s.id, Math.max(0, Math.min(star, StoryMapPage.this.starCount(s) - 1)));
				saveProgress();
			}

			@Override
			public void togglePowerup(boolean rich) {
				if (rich)
					save.richCat = !save.richCat;
				else
					save.sniperCat = !save.sniperCat;
				saveProgress();
			}

			@Override
			public void selected(StoryChapter c, StoryStage s) {
				selectionChanged(c, s);
			}

			@Override
			public List<StoryMedalSave.Item> medalItems(StoryChapter c, StoryStage s) {
				return medals.display(c.id, s, StoryMapPage.this.starCount(s));
			}

			@Override
			public int stageCompletion(StoryChapter c, StoryStage s) {
				if (medals.isComplete2(c.id, s, StoryMapPage.this.starCount(s)))
					return 2;
				return medals.isComplete1(c.id, s) ? 1 : 0;
			}

			@Override
			public int chapterCompletion(StoryChapter c) {
				if (medals.isChapterComplete2(c, StoryMapPage.this::starCount))
					return 2;
				return medals.isChapterComplete1(c) ? 1 : 0;
			}

			@Override
			public void showMedalInfo(StoryChapter c, StoryStage s) {
				medalInfo(c, s);
			}

			@Override
			public List<AbEnemy> enemies(StoryChapter c, StoryStage s) {
				return enemiesOf(s);
			}
		});
		add(back);
		add(view);
		// fix the back button and background from fighting
		setComponentZOrder(back, 0);
		back.setLnr(x -> changePanel(getFront()));
		view.start(save.lastChapter, save.lastStage);
		started = true;
	}

	//@return every enemy that appears in the stage once, in the order of the stage data
	private List<AbEnemy> enemiesOf(StoryStage s) {
		List<AbEnemy> ans = new ArrayList<>();
		Stage st = StoryUtil.resolveStage(pac, s.stage);
		if (st == null || st.data == null || st.data.getSimple() == null)
			return ans;
		for (SCDef.Line line : st.data.getSimple()) {
			AbEnemy e = line == null || line.enemy == null ? null : Identifier.get(line.enemy);
			if (e != null && !ans.contains(e))
				ans.add(e);
		}
		return ans;
	}

	//conditions of the medals of a stage and what was earned so far
	private void medalInfo(StoryChapter c, StoryStage s) {
		StringBuilder sb = new StringBuilder("Medals of " + StoryUtil.stageName(pac, s) + ":\n\n");
		List<StoryMedalSlot> slots = s.getMedals();
		for (StoryMedalSlot m : slots) {
			int star = medals.getMedal(c.id, s.id, m.type);
			sb.append("- ").append(StoryMedalText.describe(m)).append(star < 0 ? "  (not earned yet)" : "  (earned on star " + (star + 1) + ")").append("\n");
		}
		if (slots.isEmpty())
			sb.append("This stage has no medals.\n");
		int time = medals.getTime(c.id, s.id);
		sb.append("\nFastest clear: ").append(time < 0 ? "none yet" : time + " frames (" + String.format("%.2f", time / 30.0) + " seconds)").append("\n");
		sb.append("\nA medal earned on a higher star difficulty also counts for the lower ones. ");
		sb.append("The highest star difficulty of a stage gives the best version of a medal. ");
		sb.append("Earning both medals on the same star difficulty gives the mastery medal.");
		Opts.pop(sb.toString(), "Medals");
	}

	private void saveMedals() {
		CommonStatic.ctx.noticeErr(() -> StoryMedalIO.write(medals), ErrType.WARN, "failed to save story medals");
	}

	private void saveProgress() {
		CommonStatic.ctx.noticeErr(() -> StorySaveIO.write(save), ErrType.WARN, "failed to save story progress");
	}

	private void selectionChanged(StoryChapter c, StoryStage s) {
		String ch = c == null ? "" : c.id;
		String st = s == null ? "" : s.id;
		if (ch.equals(save.lastChapter) && st.equals(save.lastStage))
			return;
		save.lastChapter = ch;
		save.lastStage = st;
		if (started)
			saveProgress();
	}

	private void showStageData(StoryChapter c, StoryStage s) {
		Stage st = StoryUtil.resolveStage(pac, s.stage);
		if (st == null) {
			Opts.pop("This stage no longer exists in the pack.", "Story Mode");
			return;
		}
		changePanel(new StoryStageDataPage(getThis(), st, starOf(c, s)));
	}

	//@return star difficulties the stage has, at least 1
	private int starCount(StoryStage s) {
		Stage st = StoryUtil.resolveStage(pac, s.stage);
		return st == null ? 1 : Math.max(1, st.getCont().stars.length);
	}

	//@return the chosen star difficulty of the stage, counted from 0.
	private int starOf(StoryChapter c, StoryStage s) {
		return Math.min(save.getStar(c.id, s.id), starCount(s) - 1);
	}

	//@return whether the stage allows sniper and rich cat
	private boolean powerupAllowed(StoryChapter c, StoryStage s, boolean rich) {
		Stage st = StoryUtil.resolveStage(pac, s.stage);
		if (st == null)
			return true;
		Limit lim = st.getLim(starOf(c, s));
		return (rich ? lim.rich : lim.sniper) == 0;
	}

	private void startBattle(StoryChapter c, StoryStage s) {
		Stage st = StoryUtil.resolveStage(pac, s.stage);
		if (st == null) {
			Opts.pop("This stage no longer exists in the pack.", "Story Mode");
			return;
		}
		fightChapter = c;
		fightStage = s;
		// the switches of the save data decide, as far as the stage allows them
		int flags = 0;
		if (save.richCat && powerupAllowed(c, s, true))
			flags |= 1;
		if (save.sniperCat && powerupAllowed(c, s, false))
			flags |= 2;
		battle = new StoryBattlePage(getThis(), st, BasisSet.current().sele, starOf(c, s), flags);
		changePanel(battle);
	}

	//debug: A + O together mark the selected stage as cleared in the progress save, might keep this for final release
	@Override
	protected void keyPressed(KeyEvent e) {
		held.add(e.getKeyCode());
		if (!debugDone && held.contains(KeyEvent.VK_A) && held.contains(KeyEvent.VK_O)) {
			debugDone = true;
			debugClearSelected();
		}
	}

	@Override
	protected void keyReleased(KeyEvent e) {
		held.remove(e.getKeyCode());
		if (!held.contains(KeyEvent.VK_A) || !held.contains(KeyEvent.VK_O))
			debugDone = false;
	}

	private void debugClearSelected() {
		StoryChapter c = null;
		StoryStage s = null;
		for (StoryChapter ch : story.chapters)
			if (ch.id.equals(save.lastChapter)) {
				c = ch;
				for (StoryStage st : ch.stages)
					if (st.id.equals(save.lastStage))
						s = st;
			}
		if (c == null || s == null || !progress.markCleared(c, s))
			return;
		saveProgress();
		view.stageCleared(c, s);
	}

	//called when this page is shown again, including when coming back from a battle
	@Override
	protected void renew() {
		// key releases are not seen while another page is shown
		held.clear();
		debugDone = false;
		// the lineup may have been edited
		view.refreshUnit();
		if (battle == null)
			return;
		StoryBattlePage b = battle;
		battle = null;
		if (b.isVictory() && fightChapter != null && fightStage != null) {
			// medals count on every win, not only the first
			if (medals.award(fightChapter.id, fightStage, b.star, b.stats))
				saveMedals();
			if (progress.markCleared(fightChapter, fightStage)) {
				saveProgress();
				view.stageCleared(fightChapter, fightStage);
			}
		}
		view.repaint();
	}

	@Override
	public synchronized void onTimer(int t) {
		super.onTimer(t);
		view.tick();
	}
	/**
	 * the map covers the whole page, including the back button. With optimized drawing on,
	 * Swing assumes that components do not overlap and repaints the map alone, which wipes
	 * out the back button every time the map changes.
	 */
	@Override
	public boolean isOptimizedDrawingEnabled() {
		return false;
	}

	@Override
	protected JButton getBackButton() {
		return back;
	}

	@Override
	protected void resized(int x, int y) {
		setBounds(0, 0, x, y);
		set(back, x, y, 0, 0, 200, 50);
		view.setBounds(0, 0, x, y);
	}
}
