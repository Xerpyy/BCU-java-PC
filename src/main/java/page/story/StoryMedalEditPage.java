package page.story;

import common.pack.PackData.UserPack;
import common.pack.story.Story;
import common.pack.story.StoryChapter;
import common.pack.story.StoryMedal;
import common.pack.story.StoryMedalSlot;
import common.pack.story.StoryPack;
import common.pack.story.StoryStage;
import page.JBTN;
import page.JL;
import page.JTF;
import page.Page;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;


	//Assigns up to 2 medals to each stage of a story. Works on the story data of StoryEditPage,

public class StoryMedalEditPage extends Page {

	private static final long serialVersionUID = 1L;

	private static final String NONE = "(none)";

	private final JBTN back = new JBTN(0, "back");

	private final JL lbs = new JL("Story");
	private final JComboBox<Story> cbs = new JComboBox<>();

	private final JL lbc = new JL("Chapters");
	private final JList<StoryChapter> jlc = new JList<>();
	private final JScrollPane jspc = new JScrollPane(jlc);

	private final JL lbt = new JL("Stages");
	private final JList<StoryStage> jlt = new JList<>();
	private final JScrollPane jspt = new JScrollPane(jlt);

	private final JL lbm = new JL("Medals of the selected stage");
	private final JL[] lbn = {new JL("Medal 1"), new JL("Medal 2")};
	private final JComboBox<String>[] cbm = new JComboBox[2];
	private final JTF[] jtv = {new JTF(), new JTF()};
	private final JL[] lbd = {new JL(""), new JL("")};
	private final JBTN reset = new JBTN("Use default medals");
	private final JL note = new JL("");
	private final JL warn = new JL("");

	private final UserPack pac;
	private final StoryPack sp;
	private final boolean canSave;
	private final Runnable saver;
	//the stage and the medal types that the fields show, so a value that was typed goes to the right stage
	private StoryStage shownS;
	private final String[] shownT = new String[2];

	public StoryMedalEditPage(Page p, UserPack pack, StoryPack story, boolean canSave, Runnable save) {
		super(p);
		pac = pack;
		sp = story;
		this.canSave = canSave;
		saver = save;
		for (int i = 0; i < 2; i++)
			cbm[i] = new JComboBox<>();
		ini();
	}

	@Override
	protected JButton getBackButton() {
		return back;
	}

	@Override
	protected void resized(int x, int y) {
		setBounds(0, 0, x, y);
		set(back, x, y, 0, 0, 200, 50);
		set(lbs, x, y, 250, 0, 100, 50);
		set(cbs, x, y, 350, 0, 500, 50);
		set(lbc, x, y, 50, 100, 400, 50);
		set(jspc, x, y, 50, 150, 400, 1000);
		set(lbt, x, y, 480, 100, 700, 50);
		set(jspt, x, y, 480, 150, 700, 1000);
		int w = 1230;
		set(lbm, x, y, w, 100, 700, 50);
		for (int i = 0; i < 2; i++) {
			int h = 150 + i * 200;
			set(lbn[i], x, y, w, h, 400, 50);
			set(cbm[i], x, y, w, h + 50, 400, 50);
			set(jtv[i], x, y, w + 420, h + 50, 200, 50);
			set(lbd[i], x, y, w, h + 105, 900, 50);
		}
		set(reset, x, y, w, 570, 400, 50);
		set(note, x, y, w, 630, 900, 50);
		set(warn, x, y, 50, 1200, 2200, 50);
	}

	private Story story() {
		return (Story) cbs.getSelectedItem();
	}

	private StoryChapter chapter() {
		return jlc.getSelectedValue();
	}

	private StoryStage stage() {
		return jlt.getSelectedValue();
	}

	private <T> void setList(JList<T> jl, List<T> data, T sel) {
		change(true);
		jl.setListData(new Vector<>(data));
		if (sel != null && data.contains(sel))
			jl.setSelectedValue(sel, true);
		else
			jl.clearSelection();
		change(false);
	}

	private void selectStory() {
		Story s = story();
		setList(jlc, s == null ? new ArrayList<StoryChapter>() : s.chapters, null);
		if (s != null && !s.chapters.isEmpty()) {
			change(true);
			jlc.setSelectedIndex(0);
			change(false);
		}
		selectChapter();
	}

	private void selectChapter() {
		StoryChapter c = chapter();
		setList(jlt, c == null ? new ArrayList<StoryStage>() : c.stages, null);
		if (c != null && !c.stages.isEmpty()) {
			change(true);
			jlt.setSelectedIndex(0);
			change(false);
		}
		selectStage();
	}

	//@return the medals as text for the stage list
	private String medalText(StoryStage s) {
		StringBuilder sb = new StringBuilder();
		for (StoryMedalSlot m : s.getMedals()) {
			if (sb.length() > 0)
				sb.append(", ");
			sb.append(StoryMedalText.shortName(m));
		}
		if (s.medals.isEmpty())
			sb.append(" (default)");
		return sb.toString();
	}

	private void selectStage() {
		flush();
		StoryStage s = stage();
		change(true);
		List<StoryMedalSlot> ms = s == null ? new ArrayList<StoryMedalSlot>() : s.getMedals();
		for (int i = 0; i < 2; i++) {
			StoryMedalSlot m = i < ms.size() ? ms.get(i) : null;
			cbm[i].setSelectedItem(m == null ? NONE : m.type);
			jtv[i].setText(m == null || !StoryMedal.hasValue(m.type) ? "" : "" + m.value);
			lbd[i].setText(m == null ? "" : StoryMedalText.describe(m));
		}
		shownS = s;
		for (int i = 0; i < 2; i++)
			shownT[i] = i < ms.size() ? ms.get(i).type : null;
		note.setText(s == null ? "" : s.medals.isEmpty() ? "No medals set, this stage uses nouber and nopowerup" : "");
		change(false);
		updateButtons();
	}

	private void updateButtons() {
		StoryStage s = stage();
		boolean en = s != null && canSave;
		for (int i = 0; i < 2; i++) {
			cbm[i].setEnabled(en);
			Object t = cbm[i].getSelectedItem();
			jtv[i].setEnabled(en && t != null && StoryMedal.hasValue((String) t));
		}
		reset.setEnabled(en && !s.medals.isEmpty());
	}

	//puts the typed X values into the stage they were typed for, before the fields show something else
	private void flush() {
		for (int i = 0; i < 2; i++)
			applyValue(shownS, shownT[i], jtv[i].getText(), false);
	}

	private void applyValue(StoryStage s, String type, String text, boolean refresh) {
		if (s == null || type == null || !canSave || !StoryMedal.hasValue(type))
			return;
		int v;
		try {
			v = Math.max(0, Integer.parseInt(text.trim()));
		} catch (NumberFormatException e) {
			if (refresh)
				selectStage();
			return;
		}
		for (StoryMedalSlot m : s.medals)
			if (m.type.equals(type) && m.value != v) {
				m.value = v;
				saver.run();
			}
		if (refresh && s == stage())
			selectStage();
		jlt.repaint();
	}

	//editor fields
	private void apply() {
		StoryStage s = stage();
		if (s == null || !canSave)
			return;
		List<StoryMedalSlot> old = s.getMedals();
		ArrayList<StoryMedalSlot> now = new ArrayList<>();
		String err = "";
		for (int i = 0; i < 2; i++) {
			String t = (String) cbm[i].getSelectedItem();
			if (t == null || NONE.equals(t))
				continue;
			boolean dup = false;
			for (StoryMedalSlot m : now)
				dup |= m.type.equals(t);
			if (dup) {
				err = "A medal can only be used once per stage. ";
				continue;
			}
			int v = 0;
			if (StoryMedal.hasValue(t)) {
				v = StoryMedal.defaultValue(t);
				for (StoryMedalSlot m : old)
					if (m.type.equals(t))
						v = m.value;
				try {
					v = Math.max(0, Integer.parseInt(jtv[i].getText().trim()));
				} catch (NumberFormatException e) {
					// keep old value
				}
			}
			now.add(new StoryMedalSlot(t, v));
		}
		//an empty list means default medals, so a stage without any medals gets an unnamed placeholder
		if (now.isEmpty())
			now.add(new StoryMedalSlot("", 0));
		s.medals = now;
		saver.run();
		selectStage();
		jlt.repaint();
		warn.setText(err);
	}

	private void ini() {
		add(back);
		add(lbs);
		add(cbs);
		add(lbc);
		add(jspc);
		add(lbt);
		add(jspt);
		add(lbm);
		for (int i = 0; i < 2; i++) {
			add(lbn[i]);
			add(cbm[i]);
			add(jtv[i]);
			add(lbd[i]);
		}
		add(reset);
		add(note);
		add(warn);

		for (int i = 0; i < 2; i++) {
			cbm[i].addItem(NONE);
			for (String t : StoryMedal.TYPES)
				cbm[i].addItem(t);
		}
		for (Story s : sp.stories)
			cbs.addItem(s);

		ListCellRenderer<Object> lcr = new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> l, Object o, int ind, boolean s, boolean f) {
				JLabel jl = (JLabel) super.getListCellRendererComponent(l, o, ind, s, f);
				if (o instanceof StoryChapter)
					jl.setText((ind + 1) + ". " + StoryUtil.chapterName(pac, (StoryChapter) o));
				else if (o instanceof StoryStage)
					jl.setText((ind + 1) + ". " + StoryUtil.stageName(pac, (StoryStage) o) + "  -  " + medalText((StoryStage) o));
				return jl;
			}
		};
		jlc.setCellRenderer(lcr);
		jlt.setCellRenderer(lcr);
		jlc.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jlt.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

		if (!canSave)
			warn.setText("This pack cannot be edited, medals are read only.");

		back.setLnr(x -> changePanel(getFront()));
		cbs.addActionListener(e -> {
			if (isAdj())
				return;
			selectStory();
		});
		jlc.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			selectChapter();
		});
		jlt.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			selectStage();
		});
		for (int i = 0; i < 2; i++) {
			final int ind = i;
			cbm[i].addActionListener(e -> {
				if (isAdj())
					return;
				//a new medal type starts with its default X
				String t = (String) cbm[ind].getSelectedItem();
				if (t != null && StoryMedal.hasValue(t) && stage() != null) {
					boolean had = false;
					for (StoryMedalSlot m : stage().getMedals())
						had |= m.type.equals(t);
					if (!had)
						jtv[ind].setText("" + StoryMedal.defaultValue(t));
				}
				apply();
			});
			jtv[i].setLnr(e -> applyValue(shownS, shownT[ind], jtv[ind].getText(), true));
			jtv[i].addActionListener(e -> applyValue(shownS, shownT[ind], jtv[ind].getText(), true));
		}
		reset.setLnr(x -> {
			StoryStage s = stage();
			if (s == null || !canSave)
				return;
			s.medals = new ArrayList<>();
			saver.run();
			selectStage();
			jlt.repaint();
		});

		selectStory();
	}
}
