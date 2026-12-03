package page.story;

import common.util.stage.Stage;
import page.Page;
import page.info.StagePage;

/**
 * Info on a stage (enemies, limits, ...), reached from the story map. Its start button is
 * switched off: battles of story mode are started on the story map, so that the progress
 * is kept.
 */
class StoryStageDataPage extends StagePage {

	private static final long serialVersionUID = 1L;

	//@param star the star difficulty to show, counted from 0
	StoryStageDataPage(Page p, Stage st, int star) {
		super(p);
		setData(st, star);
		strt.setEnabled(false);
	}
}
