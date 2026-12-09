package page.story;

import common.CommonStatic;
import common.pack.Context.ErrType;
import common.pack.PackData.UserPack;
import common.pack.Source.Workspace;
import common.pack.story.Story;
import common.pack.story.StoryBackgrounds;
import common.pack.story.StoryChapter;
import common.pack.story.StoryIO;
import common.pack.story.StoryPack;
import common.pack.story.StoryStage;
import common.util.stage.Stage;
import common.util.stage.StageMap;
import main.Opts;
import common.util.unit.Form;
import page.JBTN;
import page.JL;
import page.JTF;
import page.Page;
import page.info.filter.UnitFindPage;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.Vector;

/**
 * Editor of Storypack.json of a pack. every change is saved right away.
 * Stories contain chapters (each made from a map of the pack), chapters contain stages (from
 * the map of that chapter). A map and a stage can only be used once per story.
 */
public class StoryEditPage extends Page {

	private static final long serialVersionUID = 1L;

	private static final String NONE = "(none)";

	private final JBTN back = new JBTN(0, "back");
	private final JBTN medal = new JBTN("Medal editor");
	private final JBTN decor = new JBTN("Decorations");
	private final JBTN icon = new JBTN("Player icon");
	private final JBTN clearIcon = new JBTN("Clear icon");
	private UnitFindPage ufp;

	private final JL lbs = new JL("Stories");
	private final JList<Story> jls = new JList<>();
	private final JScrollPane jsps = new JScrollPane(jls);
	private final JBTN adds = new JBTN("Add");
	private final JBTN rems = new JBTN("Remove");
	private final JTF jtfs = new JTF();

	private final JL lbc = new JL("Chapters");
	private final JList<StoryChapter> jlc = new JList<>();
	private final JScrollPane jspc = new JScrollPane(jlc);
	private final JBTN upc = new JBTN("Up");
	private final JBTN dnc = new JBTN("Down");
	private final JBTN remc = new JBTN("Remove");
	private final JTF jtfc = new JTF();
	private final JL lbb = new JL("Background");
	private final JComboBox<String> cbb = new JComboBox<>();
	private final JTF colorField = new JTF();
	private final JBTN bgImport = new JBTN("Import background");
	private final JBTN bgDelete = new JBTN("Delete background");
	private static File lastBgDir;

	private final JL lbt = new JL("Stages in chapter");
	private final JList<StoryStage> jlt = new JList<>();
	private final JScrollPane jspt = new JScrollPane(jlt);
	private final JBTN upt = new JBTN("Up");
	private final JBTN dnt = new JBTN("Down");
	private final JBTN remt = new JBTN("Remove");
	private final JL lbxy = new JL("Position X / Y");
	private final JTF jtfx = new JTF();
	private final JTF jtfy = new JTF();

	private final JL lbm = new JL("Available maps");
	private final JList<StageMap> jlm = new JList<>();
	private final JScrollPane jspm = new JScrollPane(jlm);
	private final JBTN mkc = new JBTN("Make chapter");
	private final JL lba = new JL("Available stages");
	private final JList<Stage> jla = new JList<>();
	private final JScrollPane jspa = new JScrollPane(jla);
	private final JBTN addt = new JBTN("Add to chapter");

	private final StoryMapView mapView = new StoryMapView();
	private final JScrollPane jspv = new JScrollPane(mapView);
	private final JL warn = new JL("");

	private final UserPack pac;
	private StoryPack sp;
	private String warning = "";
	private boolean canSave = true;

	public StoryEditPage(Page p, UserPack pack) {
		super(p);
		pac = pack;
		load();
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
		set(medal, x, y, 250, 0, 250, 50);
		set(icon, x, y, 550, 0, 500, 50);
		set(clearIcon, x, y, 1060, 0, 200, 50);
		set(decor, x, y, 1310, 0, 250, 50);
		int w = 50;
		set(lbs, x, y, w, 100, 300, 50);
		set(jsps, x, y, w, 150, 300, 200);
		set(adds, x, y, w, 350, 150, 50);
		set(rems, x, y, w + 150, 350, 150, 50);
		set(jtfs, x, y, w, 400, 300, 50);
		set(lbc, x, y, w, 470, 300, 50);
		set(jspc, x, y, w, 520, 300, 250);
		set(upc, x, y, w, 770, 100, 50);
		set(dnc, x, y, w + 100, 770, 100, 50);
		set(remc, x, y, w + 200, 770, 100, 50);
		set(jtfc, x, y, w, 820, 300, 50);
		set(lbb, x, y, w, 880, 300, 50);
		set(cbb, x, y, w, 930, 300, 50);
		set(colorField, x, y, w, 990, 300, 50);
		set(bgImport, x, y, w, 1050, 300, 50);
		set(bgDelete, x, y, w, 1110, 300, 50);
		w += 320;
		set(lbt, x, y, w, 100, 300, 50);
		set(jspt, x, y, w, 150, 300, 450);
		set(upt, x, y, w, 600, 100, 50);
		set(dnt, x, y, w + 100, 600, 100, 50);
		set(remt, x, y, w + 200, 600, 100, 50);
		set(lbxy, x, y, w, 670, 300, 50);
		set(jtfx, x, y, w, 720, 145, 50);
		set(jtfy, x, y, w + 155, 720, 145, 50);
		w += 320;
		set(lbm, x, y, w, 100, 300, 50);
		set(jspm, x, y, w, 150, 300, 400);
		set(mkc, x, y, w, 550, 300, 50);
		set(lba, x, y, w, 620, 300, 50);
		set(jspa, x, y, w, 670, 300, 430);
		set(addt, x, y, w, 1100, 300, 50);
		w += 320;
		set(jspv, x, y, w, 100, 2250 - w, 1050);
		set(warn, x, y, 50, 1200, 2200, 50);
	}

	private void load() {
		sp = null;
		if (!(pac.source instanceof Workspace)) {
			sp = new StoryPack();
			canSave = false;
			warning = "This pack cannot be edited. ";
			return;
		}
		File f = StoryIO.file((Workspace) pac.source);
		try {
			sp = StoryIO.read(pac.source);
		} catch (Exception e) {
			e.printStackTrace();
			File bak = new File(f.getPath() + ".broken");
			try {
				Files.copy(f.toPath(), bak.toPath(), StandardCopyOption.REPLACE_EXISTING);
				warning = "Storypack.json could not be read, a copy was kept as " + bak.getName() + ". ";
			} catch (IOException ex) {
				canSave = false;
				warning = "Storypack.json could not be read, changes will not be saved. ";
			}
		}
		if (sp == null)
			sp = new StoryPack();
	}

	private void save() {
		if (!canSave || !(pac.source instanceof Workspace))
			return;
		Workspace ws = (Workspace) pac.source;
		if (sp.isEmpty() && !StoryIO.file(ws).exists())
			return;
		CommonStatic.ctx.noticeErr(() -> StoryIO.write(sp, ws), ErrType.WARN, "failed to save Storypack.json");
	}

	//back from the unit list: take the unit that was selected
	@Override
	protected void renew() {
		if (ufp != null) {
			Form f = ufp.getForm();
			Story s = story();
			ufp = null;
			if (f != null && s != null && canSave) {
				s.setIcon(f);
				save();
			}
		}
		updateIcon();
		// decorations may have changed
		mapView.repaint();
	}
	private void updateIcon() {
		Story s = story();
		icon.setEnabled(s != null && canSave);
		clearIcon.setEnabled(s != null && canSave && s.iconUnit != null);
		Form f = s == null ? null : s.getIcon();
		icon.setText(s == null ? "Player icon" : f == null ? "Player icon: lineup unit" : "Player icon: " + f.names.toString());
	}

	private Story story() {
		return jls.getSelectedValue();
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
		jtfs.setText(s == null ? "" : s.name);
		setList(jlc, s == null ? new ArrayList<StoryChapter>() : s.chapters, null);
		selectChapter();
		refreshMaps();
		updateIcon();
	}

	private void selectChapter() {
		StoryChapter c = chapter();
		jtfc.setText(c == null ? "" : c.name);
		setList(jlt, c == null ? new ArrayList<StoryStage>() : c.stages, null);
		refreshBackgrounds();
		mapView.setChapter(pac, c);
		selectStage();
		refreshAvailStages();
	}

	private void selectStage() {
		StoryStage s = stage();
		updatePosFields(s);
		mapView.setSelected(s);
		updateButtons();
		updateWarn();
	}

	private void updatePosFields(StoryStage s) {
		jtfx.setText(s == null ? "" : "" + s.x);
		jtfy.setText(s == null ? "" : "" + s.y);
	}

	private void refreshMaps() {
		Story s = story();
		StageMap sel = jlm.getSelectedValue();
		List<StageMap> av = new ArrayList<>();
		if (s != null)
			for (StageMap sm : pac.mc.maps.getList())
				if (sm != null && !s.isMapUsed(sm.getID()))
					av.add(sm);
		setList(jlm, av, sel);
		updateButtons();
	}

	private void refreshAvailStages() {
		Story s = story();
		StoryChapter c = chapter();
		Stage sel = jla.getSelectedValue();
		StageMap sm = c == null ? null : StoryUtil.resolveMap(pac, c.map);
		List<Stage> av = new ArrayList<>();
		if (s != null && sm != null)
			for (Stage st : sm.list.getList())
				if (st != null && !s.isStageUsed(st.getID()))
					av.add(st);
		setList(jla, av, sel);
		updateButtons();
	}

	private void refreshBackgrounds() {
		StoryChapter c = chapter();
		change(true);
		cbb.removeAllItems();
		cbb.addItem(NONE);
		for (String n : allBackgrounds())
			cbb.addItem(n);
		if (c != null && !c.background.isEmpty()) {
			boolean found = false;
			for (int i = 0; i < cbb.getItemCount(); i++)
				if (cbb.getItemAt(i).equals(c.background))
					found = true;
			if (!found)
				cbb.addItem(c.background);
			cbb.setSelectedItem(c.background);
		} else
			cbb.setSelectedIndex(0);
		cbb.setEnabled(c != null);
		change(false);
		updateColorField();
		updateBgButtons();
	}

	//backgrounds
	private List<String> allBackgrounds() {
		Set<String> ans = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		for (String n : StoryAssets.backgrounds())
			ans.add(n);
		ans.addAll(sp.backgrounds);
		return new ArrayList<>(ans);
	}

	private void updateBgButtons() {
		boolean ws = canSave && pac.source instanceof Workspace;
		Object sel = cbb.getSelectedItem();
		bgImport.setEnabled(ws);
		bgDelete.setEnabled(ws && sel != null && sp.backgrounds.contains(sel));
	}

	private void importBackground() {
		if (!canSave || !(pac.source instanceof Workspace))
			return;
		JFileChooser fc = new JFileChooser(lastBgDir);
		fc.setDialogTitle("Import map background");
		fc.setFileFilter(new FileNameExtensionFilter("PNG images", "png"));
		if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
			return;
		lastBgDir = fc.getCurrentDirectory();
		File f = fc.getSelectedFile();
		try {
			if (!StoryBackgrounds.isImage(f.getName()) || ImageIO.read(f) == null) {
				Opts.pop("This file is not a png image that can be read.", "Import background");
				return;
			}
			Set<String> taken = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
			taken.addAll(allBackgrounds());
			String name = StoryBackgrounds.importFile((Workspace) pac.source, f, taken);
			sp.backgrounds.add(name);
			StoryChapter c = chapter();
			if (c != null)
				c.background = name;
			save();
			refreshBackgrounds();
			mapView.setChapter(pac, c);
			updateWarn();
		} catch (Exception e) {
			e.printStackTrace();
			Opts.pop("Import failed: " + e.getMessage(), "Import background");
		}
	}

	private void deleteBackground() {
		Object sel = cbb.getSelectedItem();
		if (!canSave || !(pac.source instanceof Workspace) || sel == null || !sp.backgrounds.contains(sel))
			return;
		String name = (String) sel;
		int uses = sp.countBackgroundUse(name);
		if (!Opts.conf("Delete the background " + name + "?" + (uses == 0 ? "" : " " + uses + " chapter(s) will have no background afterwards, their color stays.")))
			return;
		sp.removeBackground(name);
		if (!StoryBackgrounds.delete((Workspace) pac.source, name))
			Opts.pop("The file " + name + " could not be deleted from the maps folder.", "Delete background");
		save();
		refreshBackgrounds();
		mapView.setChapter(pac, chapter());
		updateWarn();
	}

	private void updateColorField() {
		StoryChapter c = chapter();
		colorField.setEnabled(c != null && canSave);
		change(true);
		colorField.setText(c == null ? "" : ((c.color >> 16) & 255) + ", " + ((c.color >> 8) & 255) + ", " + (c.color & 255));
		change(false);
	}

	//background color stuff
	private void applyColor() {
		StoryChapter c = chapter();
		if (c == null || !canSave)
			return;
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+").matcher(colorField.getText());
		List<Integer> v = new ArrayList<>();
		while (m.find()) {
			try {
				v.add(Math.max(0, Math.min(255, Integer.parseInt(m.group()))));
			} catch (NumberFormatException e) {
				v.add(-1);
			}
		}
		if (v.size() == 3 && !v.contains(-1)) {
			int rgb = (v.get(0) << 16) | (v.get(1) << 8) | v.get(2);
			if (rgb != c.color) {
				c.color = rgb;
				save();
				mapView.setChapter(pac, c);
			}
		}
		updateColorField();
	}

	private void updateButtons() {
		Story s = story();
		StoryChapter c = chapter();
		StoryStage st = stage();
		adds.setEnabled(canSave);
		rems.setEnabled(s != null);
		jtfs.setEnabled(s != null);
		int ci = s == null ? -1 : s.chapters.indexOf(c);
		upc.setEnabled(ci > 0);
		dnc.setEnabled(ci >= 0 && ci < s.chapters.size() - 1);
		remc.setEnabled(c != null);
		jtfc.setEnabled(c != null);
		mkc.setEnabled(s != null && jlm.getSelectedValue() != null);
		int si = c == null ? -1 : c.stages.indexOf(st);
		upt.setEnabled(si > 0);
		dnt.setEnabled(si >= 0 && si < c.stages.size() - 1);
		remt.setEnabled(st != null);
		jtfx.setEnabled(st != null);
		jtfy.setEnabled(st != null);
		addt.setEnabled(c != null && jla.getSelectedValue() != null);
	}

	private void updateWarn() {
		StringBuilder sb = new StringBuilder(warning);
		Story s = story();
		StoryChapter c = chapter();
		if (s != null) {
			int miss = 0;
			for (StoryChapter ch : s.chapters) {
				if (StoryUtil.resolveMap(pac, ch.map) == null)
					miss++;
				for (StoryStage st : ch.stages)
					if (StoryUtil.resolveStage(pac, st.stage) == null)
						miss++;
			}
			if (miss > 0)
				sb.append(miss).append(" entries refer to maps or stages that no longer exist. ");
			List<String> v = s.validate();
			if (!v.isEmpty())
				sb.append(v.get(0)).append(". ");
		}
		if (c != null && !c.background.isEmpty() && !mapView.hasBackground())
			sb.append("Background file not found. ");
		warn.setText(sb.toString());
	}

	private String describe(Object o, int ind) {
		if (o instanceof StoryChapter) {
			StoryChapter c = (StoryChapter) o;
			String miss = StoryUtil.resolveMap(pac, c.map) == null ? " [missing map]" : "";
			return (ind + 1) + ". " + StoryUtil.chapterName(pac, c) + miss;
		}
		if (o instanceof StoryStage) {
			StoryStage s = (StoryStage) o;
			String miss = StoryUtil.resolveStage(pac, s.stage) == null ? " [missing stage]" : "";
			return (ind + 1) + ". " + StoryUtil.stageName(pac, s) + miss;
		}
		if (o instanceof StageMap)
			return ((StageMap) o).names.toString();
		if (o instanceof Stage)
			return ((Stage) o).names.toString();
		return String.valueOf(o);
	}

	private void moveChapter(int d) {
		Story s = story();
		StoryChapter c = chapter();
		if (s == null || c == null || !s.moveChapter(c, d))
			return;
		save();
		setList(jlc, s.chapters, c);
		updateButtons();
	}

	private void moveStage(int d) {
		StoryChapter c = chapter();
		StoryStage st = stage();
		if (c == null || st == null || !c.moveStage(st, d))
			return;
		save();
		setList(jlt, c.stages, st);
		mapView.repaint();
		updateButtons();
	}

	private void applyPos() {
		StoryStage s = stage();
		if (s == null)
			return;
		try {
			s.x = Math.max(0, Integer.parseInt(jtfx.getText().trim()));
		} catch (NumberFormatException e) {
			// keep old value
		}
		try {
			s.y = Math.max(0, Integer.parseInt(jtfy.getText().trim()));
		} catch (NumberFormatException e) {
			// keep old value
		}
		mapView.clamp(s);
		updatePosFields(s);
		save();
		mapView.repaint();
	}

	private void ini() {
		add(back);
		add(medal);
		add(icon);
		add(clearIcon);
		add(decor);
		add(lbs);
		add(jsps);
		add(adds);
		add(rems);
		add(jtfs);
		add(lbc);
		add(jspc);
		add(upc);
		add(dnc);
		add(remc);
		add(jtfc);
		add(lbb);
		add(cbb);
		add(colorField);
		add(bgImport);
		add(bgDelete);
		colorField.setHint("Background color: R, G, B");
		add(lbt);
		add(jspt);
		add(upt);
		add(dnt);
		add(remt);
		add(lbxy);
		add(jtfx);
		add(jtfy);
		add(lbm);
		add(jspm);
		add(mkc);
		add(lba);
		add(jspa);
		add(addt);
		add(jspv);
		add(warn);

		ListCellRenderer<Object> lcr = new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> l, Object o, int ind, boolean s, boolean f) {
				JLabel jl = (JLabel) super.getListCellRendererComponent(l, o, ind, s, f);
				jl.setText(describe(o, ind));
				return jl;
			}
		};
		jls.setCellRenderer(lcr);
		jlc.setCellRenderer(lcr);
		jlt.setCellRenderer(lcr);
		jlm.setCellRenderer(lcr);
		jla.setCellRenderer(lcr);

		jls.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jlc.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jlt.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jlm.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jspv.getVerticalScrollBar().setUnitIncrement(32);
		jspv.getHorizontalScrollBar().setUnitIncrement(32);

		addListeners();

		setList(jls, sp.stories, sp.stories.isEmpty() ? null : sp.stories.get(0));
		selectStory();
		updateButtons();
		updateWarn();
	}

	private void addListeners() {
		back.setLnr(x -> changePanel(getFront()));
		medal.setLnr(x -> changePanel(new StoryMedalEditPage(getThis(), pac, sp, canSave, this::save)));
		decor.setLnr(x -> changePanel(new StoryDecorEditPage(getThis(), pac, sp, canSave, this::save)));
		icon.setLnr(x -> changePanel(ufp = new UnitFindPage(getThis())));
		clearIcon.setLnr(x -> {
			Story s = story();
			if (s == null)
				return;
			s.setIcon(null);
			save();
			updateIcon();
		});

		// stories
		jls.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			selectStory();
		});

		adds.setLnr(x -> {
			Story s = sp.addStory("New story");
			save();
			setList(jls, sp.stories, s);
			selectStory();
		});

		rems.setLnr(x -> {
			Story s = story();
			if (s == null || !Opts.conf("Remove story " + s + " with all its chapters? The pack's maps and stages are not deleted."))
				return;
			sp.stories.remove(s);
			save();
			setList(jls, sp.stories, null);
			selectStory();
		});

		jtfs.setLnr(e -> {
			Story s = story();
			if (s == null)
				return;
			String t = jtfs.getText().trim();
			if (t.equals(s.name))
				return;
			s.name = t;
			save();
			jls.repaint();
		});

		// chapters
		jlc.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			selectChapter();
		});

		mkc.setLnr(x -> {
			Story s = story();
			StageMap sm = jlm.getSelectedValue();
			if (s == null || sm == null)
				return;
			StoryChapter c = s.addChapter(sm.getID(), sm.names.toString());
			if (c == null)
				return;
			save();
			setList(jlc, s.chapters, c);
			selectChapter();
			refreshMaps();
		});

		remc.setLnr(x -> {
			Story s = story();
			StoryChapter c = chapter();
			if (s == null || c == null || !Opts.conf("Remove chapter " + StoryUtil.chapterName(pac, c) + " and its stages from this story? The map and stages themselves are not deleted."))
				return;
			s.chapters.remove(c);
			s.normalize();
			save();
			setList(jlc, s.chapters, null);
			selectChapter();
			refreshMaps();
		});

		upc.setLnr(x -> moveChapter(-1));
		dnc.setLnr(x -> moveChapter(1));

		jtfc.setLnr(e -> {
			StoryChapter c = chapter();
			if (c == null)
				return;
			String t = jtfc.getText().trim();
			if (t.equals(c.name))
				return;
			c.name = t;
			save();
			jlc.repaint();
		});

		cbb.addActionListener(e -> {
			if (isAdj())
				return;
			StoryChapter c = chapter();
			Object v = cbb.getSelectedItem();
			if (c == null || v == null)
				return;
			c.background = NONE.equals(v) ? "" : (String) v;
			save();
			mapView.setChapter(pac, c);
			updateWarn();
			updateBgButtons();
		});
		bgImport.setLnr(x -> importBackground());
		bgDelete.setLnr(x -> deleteBackground());

		colorField.setLnr(e -> applyColor());
		colorField.addActionListener(e -> applyColor());

		// stages of the chapter
		jlt.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			selectStage();
		});

		upt.setLnr(x -> moveStage(-1));
		dnt.setLnr(x -> moveStage(1));

		remt.setLnr(x -> {
			StoryChapter c = chapter();
			StoryStage st = stage();
			if (c == null || st == null)
				return;
			c.stages.remove(st);
			c.normalize();
			save();
			setList(jlt, c.stages, null);
			selectStage();
			refreshAvailStages();
		});

		jtfx.setLnr(e -> applyPos());
		jtfy.setLnr(e -> applyPos());

		// available data
		jlm.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			updateButtons();
		});

		jla.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			updateButtons();
		});

		addt.setLnr(x -> {
			Story s = story();
			StoryChapter c = chapter();
			Stage st = jla.getSelectedValue();
			if (s == null || c == null || st == null)
				return;
			StoryStage ss = s.addStage(c, st.getID());
			if (ss == null)
				return;
			if (c.stages.size() > 1) {
				StoryStage prev = c.stages.get(c.stages.size() - 2);
				ss.x = prev.x + 100;
				ss.y = prev.y;
			} else {
				ss.x = 100;
				ss.y = 100;
			}
			mapView.clamp(ss);
			save();
			setList(jlt, c.stages, ss);
			selectStage();
			refreshAvailStages();
		});

		// map view
		mapView.setCallbacks(s -> {
			change(true);
			jlt.setSelectedValue(s, true);
			change(false);
			selectStage();
		}, () -> {
			updatePosFields(stage());
			save();
		});
	}
}
