package page.story;

import common.pack.PackData.UserPack;
import common.pack.story.Story;
import common.pack.story.StoryIO;
import common.pack.story.StoryPack;
import page.JBTN;
import page.JL;
import page.Page;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Vector;

//Story mode entry: list of the stories of a pack. Choosing one opens its map page.
public class StoryPlayPage extends Page {

	private static final long serialVersionUID = 1L;

	private final JBTN back = new JBTN(0, "back");
	private final JL title = new JL("Select a story");
	private final JL info = new JL("");
	private final JList<Story> jls = new JList<>();
	private final JScrollPane jsp = new JScrollPane(jls);
	private final JBTN play = new JBTN("Play");

	private final UserPack pac;

	public StoryPlayPage(Page p, UserPack pack) {
		super(p);
		pac = pack;
		title.setHorizontalAlignment(SwingConstants.CENTER);
		info.setHorizontalAlignment(SwingConstants.CENTER);

		StoryPack sp = null;
		String msg = "";
		try {
			sp = StoryIO.read(pac.source);
		} catch (Exception e) {
			e.printStackTrace();
			msg = "Storypack.json could not be read";
		}
		if (sp != null)
			jls.setListData(new Vector<>(sp.stories));
		if (msg.isEmpty() && (sp == null || sp.isEmpty()))
			msg = "This pack has no stories yet. Create one in the Story Mode Editor.";
		info.setText(msg);

		jls.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		jls.setCellRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> l, Object o, int ind, boolean s, boolean f) {
				JLabel jl = (JLabel) super.getListCellRendererComponent(l, o, ind, s, f);
				if (o instanceof Story) {
					Story st = (Story) o;
					jl.setText(st + " (" + st.chapters.size() + (st.chapters.size() == 1 ? " chapter)" : " chapters)"));
				}
				return jl;
			}
		});
		add(back);
		add(title);
		add(info);
		add(jsp);
		add(play);
		back.setLnr(x -> changePanel(getFront()));
		play.setLnr(x -> open());
		jls.addListSelectionListener(e -> updateButtons());
		jls.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2 && jls.locationToIndex(e.getPoint()) >= 0)
					open();
			}
		});
		updateButtons();
	}

	private void updateButtons() {
		Story s = jls.getSelectedValue();
		play.setEnabled(s != null && !s.chapters.isEmpty());
	}

	private void open() {
		Story s = jls.getSelectedValue();
		if (s == null || s.chapters.isEmpty())
			return;
		changePanel(new StoryMapPage(getThis(), pac, s));
	}

	@Override
	protected JButton getBackButton() {
		return back;
	}

	@Override
	protected void resized(int x, int y) {
		setBounds(0, 0, x, y);
		set(back, x, y, 0, 0, 200, 50);
		set(title, x, y, 750, 100, 800, 60);
		set(info, x, y, 650, 180, 1000, 50);
		set(jsp, x, y, 750, 250, 800, 700);
		set(play, x, y, 1000, 1000, 300, 70);
	}
}
