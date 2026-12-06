package page.story;

import common.pack.story.StoryMedal;
import common.pack.story.StoryMedalSlot;

/**
 * Texts of the medals, used by the medal editor and the info button.
 * Later we properly implement this into resources
 */
final class StoryMedalText {

	private StoryMedalText() {
	}

	//@return what the player has to do to get the medal
	static String describe(StoryMedalSlot m) {
		switch (m.type) {
			case StoryMedal.MAXCATS:
				return "Never have more than " + m.value + " units on the field at the same time";
			case StoryMedal.MONEYLIMIT:
				return "Never spend more than " + m.value + " money on units and upgrades";
			case StoryMedal.NOCANNON:
				return "Never fire the cat cannon";
			case StoryMedal.NODAMAGE:
				return "Never let your base take damage";
			case StoryMedal.NOPOWERUP:
				return "Use neither Rich Cat nor Sniper the Cat";
			case StoryMedal.NOR:
				return "Do not use Rare cats in your lineup";
			case StoryMedal.NOSR:
				return "Do not use Super Rare cats in your lineup";
			case StoryMedal.NOSPECIAL:
				return "Do not use Special cats in your lineup";
			case StoryMedal.NOUBER:
				return "Do not use Uber Rare or Legend Rare cats in your lineup";
			case StoryMedal.NOWORKER:
				return "Never upgrade your worker cat (wallet)";
			case StoryMedal.TIMELIMIT:
				return "Win within " + m.value + " frames (" + String.format("%.1f", m.value / 30.0) + " seconds)";
			default:
				return "";
		}
	}

	//short text for lists
	static String shortName(StoryMedalSlot m) {
		return StoryMedal.hasValue(m.type) ? m.type + " " + m.value : m.type;
	}
}
