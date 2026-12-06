package page.story;

import common.battle.BasisLU;
import common.pack.story.StoryBattleStats;
import common.util.stage.Stage;
import page.Page;
import page.battle.BattleInfoPage;

/**
 * battle started from story mode. The constructor of BattleInfoPage is protected, this
 * only makes it reachable.
 * do i really need another class for this. do i care? it works
 */
class StoryBattlePage extends BattleInfoPage {

	private static final long serialVersionUID = 1L;

	//tracking data for medal requirements
	final StoryBattleStats stats;
	//star difficulty of this battle, counted from 0
	final int star;
	/**
	 * @param star  the star difficulty, counted from 0
	 * @param flags bit 1 turns the rich cat on, bit 2 the sniper cat
	 */
	StoryBattlePage(Page p, Stage st, BasisLU lu, int star, int flags) {
		super(p, st, star, lu, new int[]{flags});
		this.star = star;
		stats = new StoryBattleStats();
		stats.startOf(getStageBasis(), flags);
		getStageBasis().storyStats = stats;
	}
}
// small