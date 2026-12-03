package page.story;

import common.pack.Identifier;
import common.pack.PackData.UserPack;
import common.pack.story.StoryChapter;
import common.pack.story.StoryStage;
import common.util.stage.Stage;
import common.util.stage.StageMap;

/**
 * Resolves story references to the data of a pack. identifiers store the raw index, so
 * getRaw is used, not get (which follows the display order).
 */
final class StoryUtil {

	private StoryUtil() {
	}

	//@return null if the map does not exist in this pack
	static StageMap resolveMap(UserPack pac, Identifier<StageMap> id) {
		if (pac == null || id == null || id.pack == null || !id.pack.equals(pac.getSID()))
			return null;
		return pac.mc.maps.getRaw(id.id);
	}

	//@return null if the stage does not exist in this pack
	static Stage resolveStage(UserPack pac, Identifier<Stage> id) {
		if (pac == null || id == null || id.pack == null)
			return null;
		int slash = id.pack.lastIndexOf('/');
		if (slash < 0 || !id.pack.substring(0, slash).equals(pac.getSID()))
			return null;
		int mapInd;
		try {
			mapInd = Integer.parseInt(id.pack.substring(slash + 1));
		} catch (NumberFormatException e) {
			return null;
		}
		StageMap sm = pac.mc.maps.getRaw(mapInd);
		return sm == null ? null : sm.list.getRaw(id.id);
	}

	static String chapterName(UserPack pac, StoryChapter c) {
		if (!c.name.isEmpty())
			return c.name;
		StageMap sm = resolveMap(pac, c.map);
		return sm == null ? c.id : sm.names.toString();
	}

	static String stageName(UserPack pac, StoryStage s) {
		if (!s.name.isEmpty())
			return s.name;
		Stage st = resolveStage(pac, s.stage);
		return st == null ? "(missing stage)" : st.names.toString();
	}
}
