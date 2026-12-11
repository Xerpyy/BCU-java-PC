package page.story;

import common.pack.PackData.UserPack;
import common.pack.story.Story;
import common.pack.story.StoryChapter;
import common.pack.story.StoryDecoration;
import common.pack.story.StoryPack;
import common.util.unit.Enemy;
import common.util.unit.Form;
import page.JBTN;
import page.JL;
import page.JTF;
import page.JTG;
import page.Page;
import page.info.filter.EnemyFindPage;
import page.info.filter.UnitFindPage;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

public class StoryDecorEditPage extends Page {

	private static final long serialVersionUID = 1L;
	private final JBTN back = new JBTN(0, "back");
	private final JComboBox<Story> cbs = new JComboBox<>();
	private final JComboBox<StoryChapter> cbc = new JComboBox<>();
	private final JL lbd = new JL("Decorations");
	private final JList<StoryDecoration> jld = new JList<>();
	private final JScrollPane jspd = new JScrollPane(jld);
	private final JBTN up = new JBTN("Up");
	private final JBTN dn = new JBTN("Down");
	private final JBTN rem = new JBTN("Remove");
	private final JBTN addu = new JBTN("Add unit");
	private final JBTN adde = new JBTN("Add enemy");
	private final JL lbxy = new JL("Position X / Y");
	private final JTF jtfx = new JTF();
	private final JTF jtfy = new JTF();
	private final JL lbsc = new JL("Scale (%) and mirror");
	private final JTF jtfsc = new JTF();
	private final JTG flip = new JTG("Mirror");
	private final JL warn = new JL("");
	private final StoryMapView mapView = new StoryMapView();
	private final JScrollPane jspv = new JScrollPane(mapView);
	private final UserPack pac;
	private final StoryPack sp;
	private final boolean canSave;
	private final Runnable saver;
	//the decoration the fields show, so typed values go to the right one
	private StoryDecoration shown;
	private UnitFindPage ufp;
	private EnemyFindPage efp;

	public StoryDecorEditPage(Page p, UserPack pack, StoryPack story, boolean canSave, Runnable save) {
		super(p);
		pac = pack;
		sp = story;
		this.canSave = canSave;
		saver = save;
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
		set(cbs, x, y, 250, 0, 400, 50);
		set(cbc, x, y, 700, 0, 500, 50);
		int w = 50;
		set(lbd, x, y, w, 100, 350, 50);
		set(jspd, x, y, w, 150, 350, 500);
		set(up, x, y, w, 650, 110, 50);
		set(dn, x, y, w + 120, 650, 110, 50);
		set(rem, x, y, w + 240, 650, 110, 50);
		set(addu, x, y, w, 720, 170, 50);
		set(adde, x, y, w + 180, 720, 170, 50);
		set(lbxy, x, y, w, 790, 350, 50);
		set(jtfx, x, y, w, 840, 170, 50);
		set(jtfy, x, y, w + 180, 840, 170, 50);
		set(lbsc, x, y, w, 910, 350, 50);
		set(jtfsc, x, y, w, 960, 170, 50);
		set(flip, x, y, w + 180, 960, 170, 50);
		set(jspv, x, y, 450, 100, 1750, 1050);
		set(warn, x, y, 50, 1200, 2200, 50);
	}

	private Story story() {
		return (Story) cbs.getSelectedItem();
	}
	private StoryChapter chapter() {
		return (StoryChapter) cbc.getSelectedItem();
	}
	private StoryDecoration selected() {
		return jld.getSelectedValue();
	}
	private void save() {
		saver.run();
	}

	// ---- chapter and list ----
	private void selectStory() {
		flush();
		Story s = story();
		change(true);
		cbc.removeAllItems();
		if (s != null)
			for (StoryChapter c : s.chapters)
				cbc.addItem(c);
		change(false);
		selectChapter();
	}
	private void selectChapter() {
		flush();
		StoryChapter c = chapter();
		mapView.setChapter(pac, c);
		setList(null);
		if (c != null && !c.decorations.isEmpty()) {
			change(true);
			jld.setSelectedIndex(0);
			change(false);
		}
		selectDecor();
	}
	private void setList(StoryDecoration sel) {
		StoryChapter c = chapter();
		List<StoryDecoration> data = c == null ? new ArrayList<StoryDecoration>() : c.decorations;
		change(true);
		jld.setListData(new Vector<>(data));
		if (sel != null && data.contains(sel))
			jld.setSelectedValue(sel, true);
		else
			jld.clearSelection();
		change(false);
	}
	private void selectDecor() {
		flush();
		StoryDecoration d = selected();
		shown = d;
		loadFields();
		mapView.setSelectedDecor(d);
		updateButtons();
	}
	private void loadFields() {
		StoryDecoration d = shown;
		change(true);
		jtfx.setText(d == null ? "" : "" + d.x);
		jtfy.setText(d == null ? "" : "" + d.y);
		jtfsc.setText(d == null ? "" : "" + d.scale);
		flip.setSelected(d != null && d.flip);
		change(false);
	}
	private void updateButtons() {
		StoryChapter c = chapter();
		StoryDecoration d = selected();
		int i = c == null ? -1 : c.decorations.indexOf(d);
		boolean en = canSave && c != null;
		addu.setEnabled(en);
		adde.setEnabled(en);
		rem.setEnabled(en && d != null);
		up.setEnabled(en && i > 0);
		dn.setEnabled(en && d != null && i < c.decorations.size() - 1);
		jtfx.setEnabled(en && d != null);
		jtfy.setEnabled(en && d != null);
		jtfsc.setEnabled(en && d != null);
		flip.setEnabled(en && d != null);
	}

	// ---- editing ----

	//reads the fields into the decoration they show. @return true if something changed
	private boolean applyFields(StoryDecoration d) {
		if (d == null || !canSave)
			return false;
		int ox = d.x, oy = d.y, os = d.scale;
		try {
			d.x = Integer.parseInt(jtfx.getText().trim());
		} catch (NumberFormatException e) {
			// keep old value
		}
		try {
			d.y = Integer.parseInt(jtfy.getText().trim());
		} catch (NumberFormatException e) {
			// keep old value
		}
		try {
			d.scale = StoryDecoration.clampScale(Integer.parseInt(jtfsc.getText().trim()));
		} catch (NumberFormatException e) {
			// keep old value
		}
		mapView.clamp(d);
		return ox != d.x || oy != d.y || os != d.scale;
	}

	//puts typed values into the decoration they were typed for
	private void flush() {
		if (applyFields(shown))
			save();
	}
	private void apply() {
		if (applyFields(shown)) {
			save();
			mapView.repaint();
			jld.repaint();
		}
		loadFields();
	}
	//the middle of what the map view shows, where new decorations appear
	private Point viewCenter() {
		JViewport vp = jspv.getViewport();
		Point p = vp.getViewPosition();
		Dimension e = vp.getExtentSize();
		return new Point(p.x + e.width / 2, p.y + e.height / 2);
	}
	private void addDecor(StoryDecoration d) {
		StoryChapter c = chapter();
		mapView.clamp(d);
		c.decorations.add(d);
		save();
		setList(d);
		selectDecor();
	}
	private void move(int dir) {
		StoryChapter c = chapter();
		StoryDecoration d = selected();
		if (c == null || d == null)
			return;
		int i = c.decorations.indexOf(d), j = i + dir;
		if (j < 0 || j >= c.decorations.size())
			return;
		c.decorations.set(i, c.decorations.get(j));
		c.decorations.set(j, d);
		save();
		mapView.repaint();
		setList(d);
		selectDecor();
	}
	//back from the unit or enemy list: take what was selected
	@Override
	protected void renew() {
		StoryChapter c = chapter();
		Point p = viewCenter();
		if (ufp != null) {
			Form f = ufp.getForm();
			ufp = null;
			if (f != null && c != null && canSave)
				addDecor(new StoryDecoration(f, p.x, p.y));
		}
		if (efp != null) {
			Enemy e = efp.getSelected();
			efp = null;
			if (e != null && c != null && canSave)
				addDecor(new StoryDecoration(e, p.x, p.y));
		}
	}
	private void ini() {
		add(back);
		add(cbs);
		add(cbc);
		add(lbd);
		add(jspd);
		add(up);
		add(dn);
		add(rem);
		add(addu);
		add(adde);
		add(lbxy);
		add(jtfx);
		add(jtfy);
		add(lbsc);
		add(jtfsc);
		add(flip);
		add(jspv);
		add(warn);

		jld.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jld.setCellRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> l, Object o, int ind, boolean s, boolean f) {
				JLabel jl = (JLabel) super.getListCellRendererComponent(l, o, ind, s, f);
				if (o instanceof StoryDecoration) {
					StoryDecoration d = (StoryDecoration) o;
					jl.setText((ind + 1) + ". " + StoryDecor.name(d) + "  (" + d.x + ", " + d.y + ")");
				}
				return jl;
			}
		});
		cbc.setRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> l, Object o, int ind, boolean s, boolean f) {
				JLabel jl = (JLabel) super.getListCellRendererComponent(l, o, ind, s, f);
				if (o instanceof StoryChapter)
					jl.setText(StoryUtil.chapterName(pac, (StoryChapter) o));
				return jl;
			}
		});

		for (Story s : sp.stories)
			cbs.addItem(s);
		if (!canSave)
			warn.setText("This pack cannot be edited, decorations are read only.");

		mapView.setDecorMode(true);
		mapView.setCallbacks(s -> {
		}, () -> {
			// a decoration was dragged
			loadFields();
			jld.repaint();
			save();
		});
		mapView.setDecorCallback(d -> {
			change(true);
			jld.setSelectedValue(d, true);
			change(false);
			selectDecor();
		});

		back.setLnr(x -> {
			flush();
			changePanel(getFront());
		});
		cbs.addActionListener(e -> {
			if (isAdj())
				return;
			selectStory();
		});
		cbc.addActionListener(e -> {
			if (isAdj())
				return;
			selectChapter();
		});
		jld.addListSelectionListener(e -> {
			if (isAdj() || e.getValueIsAdjusting())
				return;
			selectDecor();
		});
		addu.setLnr(x -> {
			if (chapter() != null && canSave)
				// only vanilla and the units of this pack, no dependencies
				changePanel(ufp = new UnitFindPage(getThis(), pac.getSID(), new ArrayList<>()));
		});
		adde.setLnr(x -> {
			if (chapter() != null && canSave)
				// only vanilla and the enemies of this pack, no dependencies
				changePanel(efp = new EnemyFindPage(getThis(), pac.getSID()));
		});
		rem.setLnr(x -> {
			StoryChapter c = chapter();
			StoryDecoration d = selected();
			if (c == null || d == null || !canSave)
				return;
			int i = c.decorations.indexOf(d);
			c.decorations.remove(d);
			save();
			shown = null;
			setList(c.decorations.isEmpty() ? null : c.decorations.get(Math.min(i, c.decorations.size() - 1)));
			mapView.repaint();
			selectDecor();
		});
		up.setLnr(x -> move(-1));
		dn.setLnr(x -> move(1));
		for (JTF t : new JTF[] { jtfx, jtfy, jtfsc }) {
			t.setLnr(e -> apply());
			t.addActionListener(e -> apply());
		}
		flip.addActionListener(e -> {
			StoryDecoration d = shown;
			if (isAdj() || d == null || !canSave)
				return;
			d.flip = flip.isSelected();
			save();
			mapView.repaint();
		});

		selectStory();
	}
}
