import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;


/**
 * SkillSwapApp — the Java Swing GUI (frontend) of SkillSwap UM.
 *
 * All processing is delegated to the SkillManager backend: this class only
 * builds the five pages (Marketplace, Students & Points, Messages, Swap History,
 * Study Advisor), collects user input, and displays results or errors.
 * Custom-painted components give the app its card/rounded-button look.
 */
public class SkillSwapApp extends JFrame {
    private static final Color PAPER = new Color(0xFCFAFC), INK = new Color(0x252042),
            NAVY = new Color(0x101B61), MUTED = new Color(0x605D76), PURPLE = new Color(0x534BC4),
            SURFACE = new Color(0xF2F0F7), LINE = new Color(0xDAD7E6);
    private static final Color[] LIGHT = {new Color(0xFFDADB), new Color(0xDDE3FF),
            new Color(0xFFEDCD), new Color(0xDAF4E9)};
    private static final Color[] DARK = {new Color(0xFFA79B), new Color(0xA8B6F2),
            new Color(0xFFCF78), new Color(0x98D6B6)};
    private static final String[] TABS = {"Marketplace", "Students & Points", "Messages", "Swap History", "Study Advisor"};
    private final SkillManager manager = new SkillManager();
    private final ChatManager chat = new ChatManager(manager);
    private final CardLayout pages = new CardLayout();
    private final JPanel body = new JPanel(pages);
    private final JButton[] nav = new JButton[TABS.length];
    private final JButton profile = button("", Color.WHITE, INK);
    private final JPanel grid = panel(new GridLayout(0, 2, 12, 12));
    private final JTextField search = new JTextField(22) { // placeholder painted when empty
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D pen = smooth(g);
                pen.setColor(MUTED);
                FontMetrics fm = pen.getFontMetrics();
                pen.drawString("Search skills or students…", getInsets().left,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                pen.dispose();
            }
        }
    };
    private final JLabel partner = label("", 20, true), learn = label("", 15, true), teach = label("", 15, true);
    private final JPanel partnerBadge = rounded(new BorderLayout(), SURFACE, 16);
    private final JButton requestSwap = button("Request swap", PURPLE, Color.WHITE);
    private final JButton removePost = button("Remove my listing", Color.WHITE, INK);
    private final JTextField studentSearch = new JTextField(20);
    private final JComboBox<String> level = new JComboBox<>(new String[]{"All study levels","Undergraduate","Postgraduate"});
    private final JPanel leaderboard = panel(new BorderLayout());
    private final JPanel studentRows = panel(new GridLayout(0,1,0,6));
    private final DefaultListModel<SwapRecord> exchangeModel = new DefaultListModel<>();
    private final JList<SwapRecord> historyList = new JList<>(exchangeModel);
    private final JPanel exchangeDetails = panel(new BorderLayout());
    private final JLabel swapUsage = label("", 15, true);
    private final JProgressBar swapProgress = new JProgressBar();
    private final JPanel quotaBanner = rounded(new BorderLayout(12, 0), LIGHT[2], 14);
    private final JButton[] historyFilters = new JButton[3];
    private int historyFilter = 0;
    private final DefaultListModel<String> partnerModel = new DefaultListModel<>();
    private final JList<String> partnerList = new JList<>(partnerModel);
    private final JPanel chatLog = panel(new GridLayout(0, 1, 0, 6));
    private final JTextField chatInput = new JTextField(28);
    private final JLabel chatPartner = label("", 18, true);
    private int chatPartnerIndex = -1;
    private int active = 0, selected = -1;

    /** Builds the window: header with navigation, the five pages, then
     *  selects the first student and refreshes all views. */
    public SkillSwapApp() {
        super("SkillSwap UM — Peer Knowledge Sharing");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(header(), BorderLayout.NORTH);
        body.add(marketplace(), TABS[0]);
        body.add(studentsPage(), TABS[1]);
        body.add(messagesPage(), TABS[2]);
        body.add(historyPage(), TABS[3]);
        body.add(advisorPage(), TABS[4]);
        add(body);
        selectStudent(0);
        refreshTables();
        showPage(0);
        setMinimumSize(new Dimension(880, 555));
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1180, screen.width), Math.min(675, screen.height));
        setLocationRelativeTo(null);
    }

    private static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private static void pad(JComponent c, int y, int x) {
        c.setBorder(new EmptyBorder(y, x, y, x));
    }

    private static JLabel label(String text, int size, boolean bold) {
        JLabel l = new JLabel(text);
        l.putClientProperty("html.disable", true);
        l.setForeground(INK);
        l.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        return l;
    }

    private static JPanel rounded(LayoutManager layout, Color fill, int radius) {
        JPanel p = new JPanel(layout) {
            protected void paintComponent(Graphics g) {
                Graphics2D pen = smooth(g);
                pen.setColor(getBackground());
                pen.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                pen.dispose();
                super.paintComponent(g);
            }
        };
        p.setBackground(fill);
        p.setOpaque(false);
        return p;
    }

    private static Graphics2D smooth(Graphics g) {
        Graphics2D pen = (Graphics2D) g.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return pen;
    }

    private static JButton button(String text, Color fill, Color ink) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D pen = smooth(g);
                Color bg = isEnabled() ? getBackground() : LINE;
                pen.setColor(getModel().isPressed() ? bg.darker() : bg);
                pen.fillRoundRect(1, 1, getWidth()-2, getHeight()-2, 16, 16);
                pen.setColor(isFocusOwner() ? PURPLE : LINE);
                pen.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 16, 16);
                pen.dispose();
                super.paintComponent(g);
            }
        };
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setBackground(fill);
        b.setForeground(ink);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        pad(b, 9, 12);
        return b;
    }

    /** Top bar: brand, the five nav buttons (showPage), and the student
     *  profile dropdown used to switch the active student or register. */
    private JPanel header() {
        JPanel bar = panel(new BorderLayout(10, 0));
        bar.setOpaque(true);
        bar.setBackground(new Color(0xF5F2F5));
        pad(bar, 11, 14);
        JPanel brand = rounded(new GridBagLayout(), NAVY, 16);
        pad(brand, 4, 12);
        JLabel name = label("SkillSwap UM", 21, true);
        name.setForeground(Color.WHITE);
        brand.add(name);
        bar.add(brand, BorderLayout.WEST);
        Color[] accents = {new Color(0xFFE1E4), new Color(0xDCDEFF), new Color(0xFFE3B3), new Color(0xD7F0E0), new Color(0xCEF1E4)};
        // Keep all five tabs reachable when the frame is too narrow for the icons.
        JPanel links = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0)) {
            private int fullWidth;
            private boolean compact;

            @Override public void doLayout() {
                if (fullWidth == 0) fullWidth = getPreferredSize().width;
                boolean narrow = getWidth() < fullWidth;
                if (compact != narrow) {
                    compact = narrow;
                    for (int i = 0; i < nav.length; i++) {
                        nav[i].setIcon(compact ? null : new NavIcon(i, accents[i]));
                        nav[i].setFont(nav[i].getFont().deriveFont(compact ? 12f : 13f));
                        pad(nav[i], 9, compact ? 5 : 12);
                    }
                }
                super.doLayout();
            }
        };
        links.setOpaque(false);
        for (int i = 0; i < nav.length; i++) {
            final int index = i;
            nav[i] = button(TABS[i], SURFACE, INK);
            nav[i].setIcon(new NavIcon(i, accents[i]));
            nav[i].addActionListener(e -> showPage(index));
            links.add(nav[i]);
        }
        bar.add(links);
        profile.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            for (int i = 0; i < manager.userCount; i++) {
                User u = manager.users[i];
                final int index = i;
                menu.add(u.getName() + " · " + u.getId() + " (" + u.getRole() + ")")
                        .addActionListener(event -> selectStudent(index));
            }
            menu.addSeparator();
            menu.add("Register student…").addActionListener(event -> register());
            menu.show(profile, 0, profile.getHeight());
        });
        profile.setIcon(new NavIcon(1, new Color(0xE6DFFF)));
        bar.add(profile, BorderLayout.EAST);
        return bar;
    }

    /** CardLayout switch to the chosen page; highlights its nav button. */
    private void showPage(int index) {
        pages.show(body, TABS[index]);
        for (int i = 0; i < nav.length; i++)
            nav[i].setBackground(i == index ? new Color(0xFFE5EA) : SURFACE);
    }

    private JPanel page() {
        JPanel p = new JPanel(new BorderLayout(12, 18));
        p.setBackground(PAPER);
        pad(p, 18, 18);
        return p;
    }

    /** Marketplace page: search field, offer-card grid, and a footer with
     *  the selected swap summary plus "Offer a skill"/"Request swap" actions. */
    private JPanel marketplace() {
        JPanel p = page(), heading = panel(new BorderLayout(14, 0));
        JPanel titles = panel(new GridLayout(0, 1));
        titles.add(label("Skill Marketplace", 28, true));
        JLabel subtitle = label("Find a student to swap skills with.", 16, false);
        subtitle.setForeground(MUTED);
        titles.add(subtitle);
        heading.add(titles);
        JPanel finder = rounded(new BorderLayout(), SURFACE, 15);
        pad(finder, 8, 12);
        finder.add(label("⌕  ", 20, false), BorderLayout.WEST);
        search.setOpaque(false);
        search.setBorder(new EmptyBorder(3, 2, 3, 2));
        search.setToolTipText("Search skills or students");
        search.getAccessibleContext().setAccessibleName("Search skills or students");
        finder.add(search);
        JPanel align = panel(new GridBagLayout());
        align.add(finder);
        heading.add(align, BorderLayout.EAST);
        JPanel top = panel(new BorderLayout(0, 8));
        top.add(heading, BorderLayout.NORTH);
        pad(quotaBanner, 6, 12);
        quotaBanner.add(label("Swap limit reached. Terminate an active swap to free a slot.", 14, true));
        JButton manage = button("Manage swaps →", Color.WHITE, INK);
        manage.addActionListener(e -> {
            selectHistoryFilter(1);
            showPage(3);
        });
        quotaBanner.add(manage, BorderLayout.EAST);
        top.add(quotaBanner, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);

        JPanel list = panel(new BorderLayout());
        list.add(grid, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(PAPER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            public void componentResized(ComponentEvent e) { sizeCards(scroll.getViewport().getHeight()); }
        });
        p.add(scroll);

        JPanel footer = rounded(new BorderLayout(10, 0), SURFACE, 18);
        pad(footer, 13, 13);
        JPanel details = panel(new GridLayout(1, 3, 12, 0));
        pad(partnerBadge, 6, 12);
        partner.setForeground(INK);
        partnerBadge.add(partner);
        details.add(partnerBadge);
        details.add(detail("You learn", learn));
        details.add(detail("You teach", teach));
        footer.add(details);
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton offer = button("Offer a skill", Color.WHITE, PURPLE);
        offer.addActionListener(e -> post());
        requestSwap.addActionListener(e -> sendSwapRequest());
        removePost.addActionListener(e -> removeOwnPost());
        actions.add(offer);
        actions.add(requestSwap);
        actions.add(removePost);
        footer.add(actions, BorderLayout.EAST);
        p.add(footer, BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshCards(); }
            public void removeUpdate(DocumentEvent e) { refreshCards(); }
            public void changedUpdate(DocumentEvent e) { refreshCards(); }
        });
        return p;
    }

    private JPanel detail(String title, JLabel value) {
        JPanel p = rounded(new GridLayout(2, 1), Color.WHITE, 14);
        pad(p, 4, 10);
        p.add(label(title, 12, false));
        p.add(value);
        return p;
    }

    /** Switches the active student and pre-selects a listing that teaches
     *  something this student wants (a reciprocal match when possible). */
    private void selectStudent(int index) {
        active = index;
        profile.setText(manager.users[active].getName() + "  ▾");
        profile.setToolTipText("Switch student or register");
        profile.setMaximumSize(new Dimension(150, 40));
        profile.setPreferredSize(new Dimension(124, 38));
        selected = -1;
        // Prefer an offer that teaches something the active student wants.
        for (int i = 0; i < manager.postCount && selected < 0; i++) {
            SkillPost mine = manager.posts[i];
            if (!mine.getOwnerId().equals(userId())) continue;
            for (int j = 0; j < manager.postCount; j++) {
                SkillPost other = manager.posts[j];
                if (!other.getOwnerId().equals(userId()) && other.getTeachSkill().equalsIgnoreCase(mine.getLearnSkill())) {
                    selected = j;
                    break;
                }
            }
        }
        refreshCards();
        selectHistoryFilter(0);
        refreshChatPartners();
        chatPartnerIndex = -1;
        refreshChat();
    }

    private String userId() { return manager.users[active].getId(); }

    /** Rebuilds the offer-card grid from posts[] filtered by the search box,
     *  sorting reciprocal matches first and the student's own offers last. */
    private void refreshCards() {
        grid.removeAll();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        boolean selectionVisible = false;
        int firstOther = -1, first = -1;
        for (int i = 0; i < manager.postCount; i++) {
            SkillPost post = manager.posts[i];
            String searchable = post.getTeachSkill()+" "+post.getLearnSkill()+" "+post.getOwnerName()+" "+post.getOwnerId();
            if (!searchable.toLowerCase(Locale.ROOT).contains(query)) continue;
            if (first < 0) first = i;
            if (firstOther < 0 && !post.getOwnerId().equals(userId())) firstOther = i;
            if (selected == i) selectionVisible = true;
            // Put reciprocal matches first, and the active student's own listings last.
            OfferCard card = new OfferCard(i);
            int position = grid.getComponentCount();
            while (position > 0 && ((OfferCard) grid.getComponent(position-1)).rank > card.rank) position--;
            grid.add(card, position);
        }
        if (!selectionVisible) selected = firstOther >= 0 ? firstOther : first;
        if (first < 0) grid.add(label("No matching offers", 17, true));
        if (grid.getComponentCount() % 2 == 1) grid.add(panel(new FlowLayout()));
        JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, grid);
        if (viewport != null) sizeCards(viewport.getHeight());
        grid.revalidate();
        updateSummary();
    }

    private void sizeCards(int height) {
        int rows = (grid.getComponentCount() + 1) / 2;
        int rowHeight = Math.max(126, Math.min(195, (height - 12) / 2));
        grid.setPreferredSize(new Dimension(0, rows * rowHeight + Math.max(0, rows - 1) * 12));
        grid.revalidate();
    }

    /** Updates the footer summary (partner, "You learn"/"You teach") and
     *  enables the footer actions only for a selected listing: swaps are
     *  requested through chat, and listings can only be removed by their
     *  owner. */
    private void updateSummary() {
        SkillPost p = selected < 0 ? null : manager.posts[selected];
        partnerBadge.setBackground(p == null ? SURFACE : LIGHT[cardColour(p.getTeachSkill())]);
        partner.setText(p == null ? "Select an offer" : "Swap with " + p.getOwnerName());
        partner.setToolTipText(partner.getText());
        learn.setIcon(p == null ? null : new SubjectIcon(subject(p.getTeachSkill()), 21));
        teach.setIcon(p == null ? null : new SubjectIcon(subject(p.getLearnSkill()), 21));
        learn.setText(p == null ? "—" : p.getTeachSkill());
        teach.setText(p == null ? "—" : p.getLearnSkill());
        requestSwap.setEnabled(p != null && !p.getOwnerId().equals(userId()));
        requestSwap.setToolTipText(requestSwap.isEnabled()
                ? "Send " + (p == null ? "" : p.getOwnerName()) + " a swap request in chat"
                : "Select another student's offer");
        removePost.setEnabled(p != null && p.getOwnerId().equals(userId()));
        removePost.setToolTipText(removePost.isEnabled()
                ? "Delete this listing from the marketplace"
                : "You can only remove your own listing");
        grid.repaint();
    }

    private static int subject(String text) {
        String s = text.toLowerCase(Locale.ROOT);
        if (s.contains("calculus")) return 0;
        if (s.contains("python")) return 1;
        if (s.contains("java")) return 2;
        if (s.contains("violin")) return 3;
        return 4;
    }

    /** Sort rank for cards: 0 = reciprocal match with active student,
     *  1 = other students' offers, 2 = active student's own listings. */
    private int offerRank(SkillPost p) {
        if (p.getOwnerId().equals(userId())) return 2;
        for (int i = 0; i < manager.postCount; i++) {
            SkillPost mine = manager.posts[i];
            if (mine.getOwnerId().equals(userId()) && mine.getLearnSkill().equalsIgnoreCase(p.getTeachSkill())
                    && mine.getTeachSkill().equalsIgnoreCase(p.getLearnSkill())) return 0;
        }
        return 1;
    }

    private static int cardColour(String skill) {
        int kind = subject(skill);
        return kind < 4 ? kind : Math.floorMod(skill.hashCode(), LIGHT.length);
    }

    /** Clickable offer card with custom-painted gradient/wave art showing
     *  the taught skill, owner, and wanted skill; selection updates summary. */
    private class OfferCard extends JButton {
        private final int index, kind, colour, rank;
        OfferCard(int index) {
            this.index = index;
            SkillPost p = manager.posts[index];
            rank = offerRank(p);
            kind = subject(p.getTeachSkill());
            colour = cardColour(p.getTeachSkill());
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setLayout(new BorderLayout(12, 0));
            pad(this, 15, 18);
            setPreferredSize(new Dimension(250, 150));
            JPanel art = panel(new GridBagLayout());
            art.setPreferredSize(new Dimension(102, 65));
            art.add(new JLabel(new SubjectIcon(kind)));
            add(art, BorderLayout.WEST);
            JPanel text = panel(new GridLayout(3, 1, 0, 2));
            text.add(label(p.getTeachSkill(), 23, true));
            text.add(label("by " + p.getOwnerName(), 16, false));
            JPanel row = panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            JPanel pill = rounded(new BorderLayout(), new Color(255,255,255,190), 18);
            pad(pill, 3, 9);
            pill.add(label("Wants: " + p.getLearnSkill(), 14, true));
            row.add(pill);
            text.add(row);
            add(text);
            String description = p.getOwnerName()+" teaches "+p.getTeachSkill()+" and wants "+p.getLearnSkill();
            getAccessibleContext().setAccessibleName(description);
            setToolTipText(description);
            addActionListener(e -> { selected = index; updateSummary(); });
        }
        protected void paintComponent(Graphics g) {
            Graphics2D pen = smooth(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D card = new RoundRectangle2D.Double(3, 3, w-6, h-6, 23, 23);
            pen.clip(card);
            pen.setPaint(new GradientPaint(0,0,LIGHT[colour],w,h,LIGHT[colour]));
            pen.fillRect(0,0,w,h);
            pen.setColor(DARK[colour]);
            Path2D wave = new Path2D.Double();
            wave.moveTo(0,0); wave.lineTo(111,0); wave.curveTo(163,h*.36,87,h*.62,100,h);
            wave.lineTo(0,h); wave.closePath();
            pen.fill(wave);
            pen.setColor(new Color(DARK[colour].getRed(), DARK[colour].getGreen(), DARK[colour].getBlue(), 95));
            pen.fillOval(w-74,h-33,145,100);
            pen.dispose();
            if (selected == index || isFocusOwner()) {
                pen = smooth(g);
                pen.setColor(selected == index ? PURPLE : MUTED);
                pen.setStroke(new BasicStroke(3));
                pen.drawRoundRect(2,2,w-5,h-5,24,24);
                pen.dispose();
            }
        }
    }

    private static class NavIcon implements Icon {
        private final int kind;
        private final Color accent;
        NavIcon(int kind, Color accent) { this.kind = kind; this.accent = accent; }
        public int getIconWidth() { return 22; }
        public int getIconHeight() { return 22; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D p = smooth(g);
            p.translate(x,y);
            p.setColor(accent); p.fillOval(0,0,22,22);
            p.setColor(NAVY); p.setStroke(new BasicStroke(1.4f));
            switch (kind) {
                case 0:
                    p.drawPolygon(new int[]{4,6,16,18}, new int[]{10,5,5,10}, 4);
                    p.drawRoundRect(6,10,10,7,2,2);
                    break;
                case 1:
                    p.drawOval(8,4,6,6); p.drawArc(4,12,14,10,0,180);
                    break;
                case 2:
                    p.drawArc(4,5,13,13,35,285);
                    p.drawPolyline(new int[]{14,17,17},new int[]{8,8,4},3);
                    p.drawLine(11,8,11,12); p.drawLine(11,12,14,13);
                    break;
                default:
                    p.drawPolygon(new int[]{3,11,19,11},new int[]{9,5,9,13},4);
                    p.drawArc(6,10,10,6,180,180); p.drawLine(18,10,18,15);
            }
            p.dispose();
        }
    }

    private static class SubjectIcon implements Icon {
        private final int kind;
        private final int size;
        SubjectIcon(int kind) { this(kind, 58); }
        SubjectIcon(int kind, int size) { this.kind = kind; this.size = size; }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size + 2; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D p = smooth(g);
            p.translate(x,y);
            p.scale(size / 58.0, size / 58.0);
            p.setColor(NAVY);
            p.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (kind == 0) {
                p.setFont(new Font(Font.SERIF, Font.PLAIN, 54)); p.drawString("∫", 13, 49);
            } else if (kind == 1) {
                Path2D snake = new Path2D.Double();
                snake.moveTo(28,9); snake.curveTo(14,8,15,11,15,20); snake.lineTo(28,20);
                snake.moveTo(15,20); snake.curveTo(2,19,3,25,3,32);
                snake.quadTo(3,41,15,40); snake.lineTo(15,35); snake.quadTo(15,28,22,28);
                snake.lineTo(32,28); snake.quadTo(40,28,40,20); snake.lineTo(40,15);
                snake.quadTo(40,9,28,9);
                p.draw(snake); p.fillOval(21,12,3,3);
                p.rotate(Math.PI,28,29); p.draw(snake); p.fillOval(21,12,3,3);
            } else if (kind == 2) {
                p.drawPolyline(new int[]{14,3,14},new int[]{19,30,41},3);
                p.drawLine(35,12,23,48);
                p.drawPolyline(new int[]{44,55,44},new int[]{19,30,41},3);
            } else if (kind == 3) {
                p.rotate(.34,28,31);
                Path2D violin = new Path2D.Double();
                violin.moveTo(27,24); violin.curveTo(13,19,12,31,20,34);
                violin.quadTo(20,39,15,39); violin.curveTo(6,56,45,62,41,41);
                violin.quadTo(34,39,35,34); violin.curveTo(44,25,36,20,30,24);
                p.draw(violin); p.drawRoundRect(26,4,4,29,3,3);
                p.drawLine(23,9,33,9); p.drawLine(23,13,33,13);
                p.drawLine(28,30,28,50); p.drawLine(24,40,32,40);
            } else {
                p.drawRoundRect(7,13,43,33,5,5); p.drawLine(28,16,28,45);
                p.drawLine(12,22,23,22); p.drawLine(33,22,45,22);
            }
            p.dispose();
        }
    }

    private JPanel heading(String title, String subtitle, JButton action) {
        JPanel header = panel(new BorderLayout(12, 0));
        JPanel words = panel(new GridLayout(0, 1, 0, 4));
        words.add(label(title, 28, true));
        JLabel caption = label(subtitle, 15, false);
        caption.setForeground(MUTED);
        words.add(caption);
        header.add(words);
        if (action != null) {
            JPanel aligned = panel(new GridBagLayout());
            aligned.add(action);
            header.add(aligned, BorderLayout.EAST);
        }
        return header;
    }

    private JScrollPane scrollPane(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(PAPER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel badge(String text, Color colour) {
        JPanel badge = rounded(new GridBagLayout(), colour, 20);
        pad(badge, 5, 12);
        badge.add(label(text, 15, true));
        JPanel align = panel(new GridBagLayout());
        GridBagConstraints position = new GridBagConstraints();
        position.weightx = 1;
        position.anchor = GridBagConstraints.LINE_START;
        align.add(badge, position);
        return align;
    }

    /** Students & Points page: search/level filters above the student
     *  directory rows (name, role, swap-usage bar, points). */
    private JPanel studentsPage() {
        JPanel p = page();
        JButton add = button("＋  Register student", PURPLE, Color.WHITE);
        add.addActionListener(e -> register());
        JPanel top = panel(new BorderLayout(0, 15));
        top.add(heading(TABS[1], "View student profiles, swap usage and points.", add), BorderLayout.NORTH);
        top.add(leaderboard, BorderLayout.SOUTH);
        JPanel filters = rounded(new BorderLayout(12,0), SURFACE, 16);
        pad(filters, 10, 14);
        JLabel searchLabel = label("Search by name or ID", 14, true);
        searchLabel.setLabelFor(studentSearch);
        filters.add(searchLabel, BorderLayout.WEST);
        filters.add(studentSearch);
        filters.add(level, BorderLayout.EAST);
        top.add(filters);
        p.add(top, BorderLayout.NORTH);
        JPanel directory = panel(new BorderLayout());
        JPanel columns = rounded(new GridLayout(1,4,6,0), LIGHT[1], 14);
        pad(columns, 10, 14);
        for (String title : new String[]{"Student", "Study level", "Swap usage", "Points"})
            columns.add(label(title, 15, true));

        JPanel list = panel(new BorderLayout());
        list.add(studentRows, BorderLayout.NORTH);
        JScrollPane directoryScroll = scrollPane(list);
        directoryScroll.setColumnHeaderView(columns);
        directory.add(directoryScroll);
        p.add(directory);
        level.addActionListener(e -> refreshStudents());
        studentSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshStudents(); }
            public void removeUpdate(DocumentEvent e) { refreshStudents(); }
            public void changedUpdate(DocumentEvent e) { refreshStudents(); }
        });
        return p;
    }

    /** Builds the points leaderboard strip: the top 3 students by points,
     *  each shown as a rounded chip with rank, name and points. */
    private JPanel leaderboardPanel() {
        JPanel strip = rounded(new GridLayout(1, 3, 12, 0), SURFACE, 16);
        pad(strip, 10, 14);
        String[] medals = {"🥇", "🥈", "🥉"};
        int[] order = new int[manager.users.length];
        int size = manager.leaderboard(order);
        for (int i = 0; i < 3; i++) {
            JPanel chip = rounded(new BorderLayout(8, 0), Color.WHITE, 14);
            pad(chip, 8, 12);
            if (i < size) {
                User u = manager.users[order[i]];
                JLabel rank = label(medals[i], 18, false);
                rank.setToolTipText("Rank " + (i + 1) + " by points");
                chip.add(rank, BorderLayout.WEST);
                JPanel words = panel(new GridLayout(2, 1, 0, 2));
                words.add(label(u.getName(), 15, true));
                words.add(label(u.getPoints() + " points · " + u.getRole(), 12, false));
                chip.add(words, BorderLayout.CENTER);
                String desc = "Rank " + (i + 1) + ": " + u.getName() + " with " + u.getPoints() + " points";
                chip.getAccessibleContext().setAccessibleName(desc);
                chip.setToolTipText(desc);
            } else {
                chip.add(label(medals[i] + "  —", 15, false), BorderLayout.WEST);
            }
            strip.add(chip);
        }
        return strip;
    }

    /** Rebuilds the student directory rows from users[] applying the
     *  search text and Undergraduate/Postgraduate level filter. */
    private void refreshStudents() {
        String query = studentSearch.getText().trim().toLowerCase(Locale.ROOT);
        studentRows.removeAll();
        for (int i = 0; i < manager.userCount; i++) {
            User u = manager.users[i];
            String fullRole = u.getRole().equals("UG") ? "Undergraduate" : "Postgraduate";
            if (level.getSelectedIndex() > 0 && !fullRole.equals(level.getSelectedItem())) continue;
            if (!(u.getName()+" "+u.getId()).toLowerCase(Locale.ROOT).contains(query)) continue;
            JPanel row = rounded(new GridLayout(1,4,6,0), Color.WHITE, 14);
            pad(row, 12, 14);
            JPanel identity = panel(new BorderLayout(8,0));
            identity.add(badge(u.getName().substring(0,1), LIGHT[i % LIGHT.length]), BorderLayout.WEST);
            JPanel name = panel(new GridLayout(2,1));
            name.add(label(u.getName(),16,true));
            name.add(label(u.getId(),13,false));
            identity.add(name);
            row.add(identity);
            row.add(badge(fullRole, u.getRole().equals("UG") ? LIGHT[1] : LIGHT[2]));
            JPanel usage = panel(new GridLayout(2,1,0,3));
            int used = manager.activeSwaps(u.getId());
            usage.add(label(used+" of "+u.getMaxSwaps()+" active swaps",14,false));
            JProgressBar progress = new JProgressBar(0,u.getMaxSwaps());
            progress.setValue(used);
            progress.setForeground(PURPLE);
            usage.add(progress);
            row.add(usage);
            row.add(badge(u.getPoints()+" points",LIGHT[3]));
            studentRows.add(row);
        }
        if (studentRows.getComponentCount() == 0) studentRows.add(label("No matching students",16,false));
        studentRows.revalidate();
        studentRows.repaint();
    }

    private String studentName(String id) {
        User u = manager.findUser(id);
        return u == null ? id : u.getName();
    }

    /** Sends a swap request for the selected listing to its owner through
     *  the ChatManager; switches to the Messages page on success. */
    private void sendSwapRequest() {
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Select an offer first.", "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        SkillPost post = manager.posts[selected];
        if (post.getOwnerId().equals(userId())) {
            JOptionPane.showMessageDialog(this, "That is your own listing.", "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            chat.sendSwapRequest(userId(), post.getOwnerId(), post.getPostId());
            refreshChatPartners();
            chatPartnerIndex = findPartnerIndex(post.getOwnerId());
            refreshChat();
            showPage(2);
            JOptionPane.showMessageDialog(this, "Swap request sent to " + post.getOwnerName() + ".", "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
        } catch (InvalidSwapException e) { error(e); }
    }

    /** Index into users[] of the partner id, for selecting them in chat. */
    private int findPartnerIndex(String id) {
        for (int i = 0; i < manager.userCount; i++) {
            if (manager.users[i].getId().equalsIgnoreCase(id)) return i;
        }
        return -1;
    }

    /** Messages page: conversation list on the left, chat bubbles and a
     *  pending swap-request card with Accept/Decline on the right. */
    private JPanel messagesPage() {
        JPanel p = page();
        p.add(heading(TABS[2], "Coordinate swaps with other students.", null), BorderLayout.NORTH);

        JPanel conversation = rounded(new BorderLayout(0, 12), SURFACE, 16);
        pad(conversation, 14, 14);
        conversation.add(label("Conversations", 19, true), BorderLayout.NORTH);
        partnerList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        partnerList.setBackground(PAPER);
        partnerList.setCellRenderer((items, name, index, chosen, focus) -> {
            JPanel card = rounded(new GridLayout(1, 1), chosen ? LIGHT[1] : Color.WHITE, 14);
            pad(card, 10, 12);
            card.add(label(name, 15, chosen));
            return card;
        });
        partnerList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String name = partnerList.getSelectedValue();
                chatPartnerIndex = findPartnerIndex(name == null ? "" : name.substring(name.lastIndexOf('(') + 1, name.length() - 1));
                refreshChat();
            }
        });
        conversation.add(scrollPane(partnerList));
        conversation.setPreferredSize(new Dimension(265, 200));

        JPanel chatPanel = rounded(new BorderLayout(0, 12), SURFACE, 16);
        pad(chatPanel, 14, 14);
        JPanel chatHead = panel(new BorderLayout());
        chatHead.add(chatPartner, BorderLayout.CENTER);
        chatPanel.add(chatHead, BorderLayout.NORTH);
        chatPanel.add(scrollPane(chatLog));
        JPanel reply = panel(new BorderLayout(8, 0));
        JButton send = button("Send", PURPLE, Color.WHITE);
        send.addActionListener(e -> sendChat());
        chatInput.addActionListener(e -> sendChat());
        reply.add(chatInput, BorderLayout.CENTER);
        reply.add(send, BorderLayout.EAST);
        chatPanel.add(reply, BorderLayout.SOUTH);

        JPanel split = panel(new BorderLayout(14, 0));
        split.add(conversation, BorderLayout.WEST);
        split.add(chatPanel);
        p.add(split);
        return p;
    }

    /** Rebuilds the conversation list from messages[] involving the active
     *  student, keeping each partner's most recent direction. */
    private void refreshChatPartners() {
        String me = userId();
        partnerModel.clear();
        for (int i = 0; i < manager.userCount; i++) {
            if (chat.conversationLength(me, manager.users[i].getId()) > 0) {
                User u = manager.users[i];
                partnerModel.addElement(u.getName() + " (" + u.getId() + ")");
            }
        }
        if (partnerModel.isEmpty()) partnerModel.addElement("No conversations yet");
    }

    /** Shows the selected partner's chat: bubbles for each message plus a
     *  pending swap-request card with Accept/Decline buttons when present. */
    private void refreshChat() {
        chatLog.removeAll();
        if (chatPartnerIndex < 0 || chatPartnerIndex >= manager.userCount) {
            chatPartner.setText("Select a conversation");
            chatInput.setEnabled(false);
            chatLog.add(label("Pick a conversation on the left, or send a swap request from the marketplace.", 14, false));
        } else {
            User partner = manager.users[chatPartnerIndex];
            chatPartner.setText("Chat with " + partner.getName() + " (" + partner.getId() + ")");
            chatInput.setEnabled(true);
            Message[] thread = new Message[chat.conversationLength(userId(), partner.getId())];
            int count = chat.getConversation(userId(), partner.getId(), thread);
            Message pending = chat.findPendingRequest(userId(), partner.getId());
            for (int i = 0; i < count; i++) {
                Message m = thread[i];
                if (m.getKind().equals(Message.REQUEST)) continue; // request rendered separately
                boolean mine = m.getFromId().equals(userId());
                if (Message.TERMINATION.equals(m.getKind())) {
                    JPanel notice = rounded(new GridLayout(2, 1, 0, 3), Color.WHITE, 14);
                    pad(notice, 9, 12);
                    notice.add(label((mine ? "You" : partner.getName()) + " terminated the swap · "
                            + m.getTimestamp().replace('T', ' ').substring(0, 16), 14, true));
                    notice.add(label(m.getText() + " · Slot released for both students", 13, false));
                    chatLog.add(notice);
                    continue;
                }
                JPanel bubble = rounded(new BorderLayout(), mine ? LIGHT[1] : Color.WHITE, 14);
                pad(bubble, 8, 12);
                JPanel text = panel(new GridLayout(2, 1, 0, 2));
                text.add(label((mine ? "You: " : partner.getName() + ": ") + m.getText(), 14, false));
                text.add(label(m.getTimestamp().length() > 16 ? m.getTimestamp().replace('T', ' ').substring(0, 16) : m.getTimestamp(), 11, false));
                bubble.add(text, mine ? BorderLayout.EAST : BorderLayout.WEST);
                chatLog.add(bubble);
            }
            if (pending != null) {
                SkillPost post = chat.findRequestPost(pending);
                JPanel req = rounded(new BorderLayout(8, 0), LIGHT[2], 16);
                pad(req, 10, 12);
                JPanel words = panel(new GridLayout(2, 1, 0, 2));
                words.add(label("Swap request from " + manager.findUser(pending.getFromId()).getName(), 15, true));
                words.add(label(pending.getText(), 13, false));
                req.add(words, BorderLayout.CENTER);
                if (post != null) {
                    JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                    JButton accept = button("Accept", PURPLE, Color.WHITE);
                    accept.addActionListener(e -> answerRequest(pending, post, true));
                    JButton decline = button("Decline", Color.WHITE, INK);
                    decline.addActionListener(e -> answerRequest(pending, post, false));
                    actions.add(accept);
                    actions.add(decline);
                    req.add(actions, BorderLayout.SOUTH);
                } else {
                    words.add(label("(The original listing was removed or already handled.)", 12, false));
                }
                chatLog.add(req);
            }
        }
        chatLog.revalidate();
        chatLog.repaint();
        JScrollPane scroller = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, chatLog);
        if (scroller != null) scroller.getVerticalScrollBar().setValue(scroller.getVerticalScrollBar().getMaximum());
    }

    /** Sends the typed chat line to the selected partner and refreshes. */
    private void sendChat() {
        if (chatPartnerIndex < 0 || chatPartnerIndex >= manager.userCount) return;
        try {
            chat.sendText(userId(), manager.users[chatPartnerIndex].getId(), chatInput.getText());
            chatInput.setText("");
            refreshChat();
        } catch (InvalidSwapException e) { error(e); }
    }

    /** Accepts or declines the given pending swap request through the
     *  ChatManager; accepting records the real swap (quota may still throw). */
    private void answerRequest(Message pending, SkillPost post, boolean accepted) {
        try {
            if (accepted) {
                chat.acceptRequest(pending, post);
                JOptionPane.showMessageDialog(this, "Swap recorded — " + post.getTeachSkill() + " with " + post.getOwnerName() + ".", "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
            } else {
                chat.declineRequest(pending);
                JOptionPane.showMessageDialog(this, "Request declined.", "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
            }
            refreshTables();
            refreshChat();
        } catch (InvalidSwapException | QuotaExceededException e) { error(e); }
    }

    private JPanel historyPage() {
        JPanel p = page();
        JButton back = button("←  Marketplace", Color.WHITE, INK);
        back.addActionListener(e -> showPage(0));
        JPanel top = panel(new BorderLayout(0, 12));
        top.add(heading(TABS[3], "Manage your active swaps and review past exchanges.", back), BorderLayout.NORTH);

        JPanel toolbar = rounded(new BorderLayout(14, 0), SURFACE, 16);
        pad(toolbar, 9, 12);
        JPanel usage = panel(new BorderLayout(0, 5));
        usage.add(swapUsage, BorderLayout.NORTH);
        swapProgress.setForeground(PURPLE);
        swapProgress.setPreferredSize(new Dimension(160, 9));
        usage.add(swapProgress, BorderLayout.SOUTH);
        toolbar.add(usage);
        JPanel filters = panel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        String[] names = {"All", "Active", "Terminated"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            historyFilters[i] = button(names[i], Color.WHITE, INK);
            historyFilters[i].addActionListener(e -> selectHistoryFilter(index));
            filters.add(historyFilters[i]);
        }
        toolbar.add(filters, BorderLayout.EAST);
        top.add(toolbar);
        p.add(top, BorderLayout.NORTH);

        JPanel list = rounded(new BorderLayout(0, 10), SURFACE, 16);
        pad(list, 12, 12);
        list.add(label("Your exchanges", 18, true), BorderLayout.NORTH);
        historyList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyList.setBackground(SURFACE);
        historyList.setFixedCellWidth(278);
        historyList.setCellRenderer((items, swap, index, chosen, focus) -> {
            JPanel card = rounded(new BorderLayout(0, 5), chosen ? LIGHT[1] : Color.WHITE, 14);
            card.setBorder(new EmptyBorder(8, 11, 10, 11));
            JPanel title = panel(new BorderLayout(6, 0));
            title.add(label(studentName(swap.partnerOf(userId())), 15, true));
            title.add(statusBadge(swap), BorderLayout.EAST);
            card.add(title, BorderLayout.NORTH);
            card.add(label(swap.getSkillTopic().replace(" <-> ", " ⇄ "), 13, false));
            return card;
        });
        historyList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showExchange(); });
        JScrollPane entries = scrollPane(historyList);
        entries.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        entries.getViewport().setBackground(SURFACE);
        list.add(entries);
        list.setPreferredSize(new Dimension(310, 200));
        JPanel split = panel(new BorderLayout(14, 0));
        split.add(list, BorderLayout.WEST);
        split.add(scrollPane(exchangeDetails));
        p.add(split);
        return p;
    }

    private JPanel statusBadge(SwapRecord swap) {
        JPanel tag = rounded(new BorderLayout(), swap.isActive() ? LIGHT[3] : new Color(0xE6E6EC), 18);
        pad(tag, 4, 9);
        JLabel state = label(swap.isActive() ? "Active" : "Terminated", 12, true);
        state.setForeground(swap.isActive() ? new Color(0x126548) : MUTED);
        tag.add(state);
        return tag;
    }

    private void selectHistoryFilter(int filter) {
        historyFilter = filter;
        for (int i = 0; i < historyFilters.length; i++) {
            historyFilters[i].setBackground(i == filter ? PURPLE : Color.WHITE);
            historyFilters[i].setForeground(i == filter ? Color.WHITE : INK);
        }
        refreshHistory();
    }

    private void refreshHistory() {
        int used = manager.activeSwaps(userId());
        int limit = manager.users[active].getMaxSwaps();
        int free = limit - used;
        swapUsage.setText("Active swaps   " + used + " / " + limit + "     ·     "
                + (free <= 0 ? "Limit reached" : free + (free == 1 ? " slot available" : " slots available")));
        swapProgress.setMaximum(limit);
        swapProgress.setValue(used);
        quotaBanner.setVisible(free <= 0);

        SwapRecord previous = historyList.getSelectedValue();
        exchangeModel.clear();
        for (int i = manager.swapCount - 1; i >= 0; i--) {
            SwapRecord s = manager.swaps[i];
            if (!s.involves(userId())) continue;
            if (historyFilter == 1 && !s.isActive()) continue;
            if (historyFilter == 2 && s.isActive()) continue;
            exchangeModel.addElement(s);
        }
        if (!exchangeModel.isEmpty()) {
            int index = Math.max(0, exchangeModel.indexOf(previous));
            historyList.setSelectedIndex(index);
            historyList.ensureIndexIsVisible(index);
        }
        showExchange();
    }

    private JPanel infoCard(String title, String value, Color colour) {
        JPanel card = rounded(new GridLayout(2, 1, 0, 6), colour, 18);
        pad(card, 14, 15);
        card.add(label(title, 14, false));
        JLabel text = label(value, 18, true);
        text.setToolTipText(value);
        card.add(text);
        return card;
    }

    private void showExchange() {
        exchangeDetails.removeAll();
        SwapRecord swap = historyList.getSelectedValue();
        JPanel stack = panel(new BorderLayout(0, 12));
        if (swap == null) {
            String empty = historyFilter == 0 ? "No swaps recorded yet."
                    : historyFilter == 1 ? "No active swaps." : "No terminated swaps.";
            stack.add(infoCard("Swap History", empty, SURFACE));
        } else {
            String partnerId = swap.partnerOf(userId());
            String name = studentName(partnerId);
            boolean requester = userId().equalsIgnoreCase(swap.getRequesterId());
            JPanel summary = rounded(new BorderLayout(8, 6), Color.WHITE, 16);
            pad(summary, 14, 16);
            summary.add(label("Swap with " + name, 20, true));
            summary.add(statusBadge(swap), BorderLayout.EAST);
            JLabel caption = label(swap.getSwapId() + "   ·   " + partnerId + "   ·   Requested by "
                    + studentName(swap.getRequesterId()), 13, false);
            caption.setForeground(MUTED);
            summary.add(caption, BorderLayout.SOUTH);
            stack.add(summary, BorderLayout.NORTH);

            String[] skills = swap.getSkillTopic().split(" <-> ", 2);
            if (skills.length == 2) {
                JPanel topics = panel(new GridLayout(1, 2, 10, 0));
                topics.add(infoCard("You learn", skills[requester ? 0 : 1], LIGHT[3]));
                topics.add(infoCard("You teach", skills[requester ? 1 : 0], LIGHT[2]));
                stack.add(topics);
            } else stack.add(infoCard("Recorded topic", swap.getSkillTopic(), LIGHT[3]));

            JPanel actions = rounded(new BorderLayout(10, 0), SURFACE, 16);
            pad(actions, 12, 14);
            JPanel notes = panel(new GridLayout(2, 1, 0, 4));
            if (swap.isActive()) {
                notes.add(label("Free a slot for both students", 14, true));
                notes.add(label("Both keep their earned points.", 13, false));
                JButton terminate = button("Terminate swap", new Color(0xFFE3E3), new Color(0x992532));
                terminate.addActionListener(e -> confirmTermination(swap));
                actions.add(terminate, BorderLayout.EAST);
            } else {
                String when = swap.getTerminatedAt().replace('T', ' ').substring(0, 16);
                notes.add(label("Terminated by " + studentName(swap.getTerminatedBy()) + "   ·   " + when, 14, true));
                notes.add(label("Both slots released. Earned points kept.", 13, false));
            }
            actions.add(notes);
            stack.add(actions, BorderLayout.SOUTH);
        }
        exchangeDetails.add(stack, BorderLayout.NORTH);
        exchangeDetails.revalidate();
        exchangeDetails.repaint();
    }

    private void confirmTermination(SwapRecord swap) {
        String partnerName = studentName(swap.partnerOf(userId()));
        int used = manager.activeSwaps(userId());
        int limit = manager.users[active].getMaxSwaps();
        String message = "End your swap with " + partnerName + "?\n"
                + swap.getSkillTopic().replace(" <-> ", " ⇄ ") + "\n\n"
                + "Your active swaps: " + used + "/" + limit + " → " + (used - 1) + "/" + limit
                + "\nBoth students regain one slot and keep their points."
                + "\nThis swap will stay in history. This action is permanent.";
        Object[] options = {"Cancel", "Terminate swap"};
        int choice = JOptionPane.showOptionDialog(this, message, "Terminate swap?",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        if (choice != 1) return;
        try {
            SwapRecord ended = manager.terminateSwap(swap, userId());
            refreshTables();
            refreshChat();
            if (historyFilter == 1) selectHistoryFilter(0);
            historyList.setSelectedValue(ended, true);
        } catch (InvalidSwapException e) { error(e); }
    }

    /** Refreshes every data-driven view after a backend change. */
    private void refreshTables() {
        refreshStudents();
        rebindLeaderboard();
        refreshHistory();
        refreshChatPartners();
    }

    /** Update only the Students & Points strip, leaving the marketplace quota banner in place. */
    private void rebindLeaderboard() {
        leaderboard.removeAll();
        leaderboard.add(leaderboardPanel());
        leaderboard.revalidate();
        leaderboard.repaint();
    }

    /** Removes the selected listing when the active student owns it; the
     *  backend validates ownership and shifts the plain array to close the
     *  gap. Any pending swap requests for it become unanswerable. */
    private void removeOwnPost() {
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Select one of your listings first.",
                    "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        SkillPost p = manager.posts[selected];
        if (!p.getOwnerId().equals(userId())) {
            JOptionPane.showMessageDialog(this, "You can only remove your own listing.",
                    "SkillSwap UM", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Remove your listing '" + p.getTeachSkill() + "'?", "Remove listing",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;
        try {
            manager.removePost(selected, userId());
            selected = -1;
            refreshCards();
            refreshChat();
            JOptionPane.showMessageDialog(this, "Listing removed.", "SkillSwap UM",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (InvalidSwapException e) { error(e); }
    }

    private boolean submit(String title, Object... fields) {
        return JOptionPane.showConfirmDialog(this, fields, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void error(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "SkillSwap UM", JOptionPane.ERROR_MESSAGE);
    }

    /** "Offer a skill" dialog; re-prompts on InvalidSwapException until
     *  the backend accepts the listing or the user cancels. */
    private void post() {
        JTextField offered = new JTextField(24), wanted = new JTextField(24);
        while (submit("Offer a skill", "I can teach", offered, "I want to learn", wanted)) {
            try {
                manager.addPost(userId(), offered.getText(), wanted.getText());
                search.setText("");
                selected = manager.postCount - 1;
                refreshCards();
                return;
            } catch (InvalidSwapException e) { error(e); }
        }
    }

    /** Registration dialog (role + matric ID + name); re-prompts on
     *  InvalidSwapException until accepted or the user cancels. */
    private void register() {
        JTextField id = new JTextField(24), name = new JTextField(24);
        JComboBox<String> role = new JComboBox<>(new String[]{"UG","PG"});
        while (submit("Register student", "Role", role, "Matric ID", id, "Name", name)) {
            try {
                manager.registerUser((String) role.getSelectedItem(), id.getText(), name.getText());
                refreshTables();
                JOptionPane.showMessageDialog(this, "Student registered.");
                return;
            } catch (InvalidSwapException e) { error(e); }
        }
    }

    /** Study Advisor page: asks SkillManager.askAi on a SwingWorker (keeps
     *  the UI responsive during the network call) and renders the AI reply
     *  as HTML; the [Fallback Mode] notice is styled as a warning banner. */
    private JPanel advisorPage() {
        JPanel p = page(), top = panel(new BorderLayout(12, 12));
        top.add(heading(TABS[4], "Get guidance and a practice plan for your study topic.", null), BorderLayout.NORTH);
        JTextField topic = new JTextField(24);
        JPanel input = rounded(new BorderLayout(10,0), Color.WHITE, 12);
        pad(input,12,14);
        input.add(label("Topic to learn", 16, true), BorderLayout.WEST);
        input.add(topic);
        JButton ask = button("Ask advisor", new Color(0x374151), Color.WHITE);
        input.add(ask, BorderLayout.EAST);
        top.add(input);
        p.add(top, BorderLayout.NORTH);
        topic.addActionListener(e -> ask.doClick());
        JEditorPane reply = new JEditorPane("text/html", "");
        reply.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);
        JPanel response = rounded(new BorderLayout(0,12), Color.WHITE,18);
        pad(response,18,18);
        JLabel responseTitle = label("Advisor response", 19, true);
        responseTitle.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0,0,1,0,LINE), new EmptyBorder(0,0,12,0)));
        response.add(responseTitle, BorderLayout.NORTH);
        reply.setEditable(false);
        reply.setForeground(new Color(0x303846));
        reply.setBackground(Color.WHITE);
        reply.setText("Enter a topic above to get started.");
        reply.setFont(label("", 16, false).getFont());
        pad(reply, 8, 4);
        response.add(scrollPane(reply));
        p.add(response);
        ask.addActionListener(e -> {
            // Capture the chosen topic and student before starting the network call.
            String id = userId(), question = topic.getText().trim();
            String student = manager.users[active].getName();
            responseTitle.setText("Advisor response");
            ask.setEnabled(false);
            reply.setText("Getting advice…");
            new SwingWorker<String, Void>() {
                protected String doInBackground() throws Exception { return manager.askAi(id, question); }
                protected void done() {
                    try {
                        String advice = get();
                        boolean plan = advice != null && !advice.startsWith("[Fallback Mode") && !advice.startsWith("AI Match for ");
                        if (plan) responseTitle.setText(question + " study plan");
                        reply.setText(advisorMarkup(advice, plan ? student : null));
                        reply.setCaretPosition(0);
                    }
                    catch (Exception ex) { reply.setText(advisorMarkup(ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(), null)); }
                    finally { ask.setEnabled(true); }
                }
            }.execute();
        });
        return p;
    }

    /** Escapes a plain-text fragment for safe inclusion in the HTML reply. */
    private static String advisorText(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    /** Converts an advisor reply (AI or fallback) into styled HTML: yellow
     *  banner for [Fallback Mode], green banner for "AI Match for ...",
     *  or a structured study plan for the given student. */
    private static String advisorMarkup(String message, String student) {
        String text = message == null ? "" : message.replace("\r\n", "\n");
        StringBuilder html = new StringBuilder("<html><body>");
        int noticeEnd = text.indexOf("]\n");
        if (text.startsWith("[Fallback Mode") && noticeEnd >= 0) {
            html.append("<p style='color:#805518;background-color:#FFF1D5;padding:8px'><b>")
                    .append(advisorText(text.substring(1, noticeEnd))).append("</b></p>");
            text = text.substring(noticeEnd + 2);
        }
        if (text.startsWith("AI Match for ")) {
            int end = text.indexOf('\n');
            String heading = end < 0 ? text : text.substring(0, end);
            html.append("<p style='color:#24574D;background-color:#E5F2EE;padding:8px'><b>")
                    .append(advisorText(heading)).append("</b></p>");
            if (end >= 0) {
                html.append("<div style='border:1px solid #D7DDE2;padding:12px'>")
                        .append(advisorText(text.substring(end + 1))).append("</div>");
            }
        } else {
            if (student == null) html.append("<p>").append(advisorText(text)).append("</p>");
            else appendStudyPlan(html, text, student);
        }
        return html.append("</body></html>").toString();
    }

    /** Formats an AI study-plan reply into headings, numbered steps and
     *  detail boxes using regex over the plain-text lines. */
    private static void appendStudyPlan(StringBuilder html, String text, String student) {
        html.append("<p style='color:#55586B'>Prepared for ").append(advisorText(student)).append("</p>");
        java.util.regex.Pattern section = java.util.regex.Pattern.compile(
                "(?i)^(?:here(?: is| are|['’]s) )?(?:your |a |the )?"
                + "(peer[-‐‑–— ]swap tip|(?:3|three)[-‐‑–— ]step (?:[^:!?]+? )?study plan)\\b");
        java.util.regex.Pattern step = java.util.regex.Pattern.compile("^(\\d+)[.)]\\s+(.+)");
        boolean planHeadingShown = false;
        boolean inStep = false;
        StringBuilder details = new StringBuilder();
        for (String raw : text.split("\n")) {
            String line = raw.trim().replaceFirst("^#{1,6}\\s+", "");
            if (line.isEmpty()) continue;
            String plain = line.replace("**", "");
            java.util.regex.Matcher heading = section.matcher(plain);
            if (heading.find()) {
                flushStepDetails(html, details);
                inStep = false;
                String title = heading.group(1).toLowerCase(Locale.ROOT).startsWith("peer")
                        ? "Peer-swap tip" : "3-step study plan";
                appendAdvisorHeading(html, title);
                if (title.equals("3-step study plan")) planHeadingShown = true;
                line = plain.substring(heading.end()).replaceFirst("^\\s*[:–-]?\\s*", "");
                if (line.isEmpty()) continue;
            }
            java.util.regex.Matcher numbered = step.matcher(line);
            if (numbered.matches()) {
                flushStepDetails(html, details);
                inStep = true;
                if (!planHeadingShown && numbered.group(1).equals("1")) {
                    appendAdvisorHeading(html, "3-step study plan");
                    planHeadingShown = true;
                }
                String content = numbered.group(2);
                java.util.regex.Matcher title = java.util.regex.Pattern.compile(
                        "^\\*\\*(.+?)\\*\\*\\s*:?\\s*(.*)$|^([^:]+):\\s*(.*)$").matcher(content);
                html.append("<p style='margin-top:10px'><b style='color:#176459'>")
                        .append(numbered.group(1)).append(".</b>&nbsp; ");
                if (title.matches()) {
                    String name = title.group(1) == null ? title.group(3) : title.group(1);
                    String detail = title.group(1) == null ? title.group(4) : title.group(2);
                    html.append("<b>").append(advisorText(name.replaceFirst(":$", ""))).append("</b>");
                    if (!detail.isEmpty()) details.append(advisorInline(detail));
                } else html.append(advisorInline(content));
                html.append("</p>");
            } else {
                if (inStep && plain.matches("(?i)^\\**(?:pro[-– ]?tip:|good luck\\b|all the best\\b|malaysia boleh\\b).*")) {
                    flushStepDetails(html, details);
                    inStep = false;
                }
                if (inStep) {
                    if (details.length() > 0) details.append("<br>");
                    details.append(advisorInline(line.replaceFirst("^[-*+]\\s+", "• ")));
                } else html.append("<p>").append(advisorInline(line)).append("</p>");
            }
        }
        flushStepDetails(html, details);
    }

    /** Emits accumulated step detail lines as a tinted box, then clears them. */
    private static void flushStepDetails(StringBuilder html, StringBuilder details) {
        if (details.length() == 0) return;
        html.append("<div style='background-color:#F6F9F9;border:1px solid #D5E0DE;")
                .append("margin-left:18px;margin-top:4px;padding:9px 12px'>")
                .append(details).append("</div>");
        details.setLength(0);
    }

    private static void appendAdvisorHeading(StringBuilder html, String title) {
        html.append("<p style='background-color:#DEF2EE;color:#176459;padding:7px'><b>")
                .append(title).append("</b></p>");
    }

    /** Inline markdown-lite: escapes HTML then turns **bold** / *italic*. */
    private static String advisorInline(String line) {
        return advisorText(line).replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>")
                .replaceAll("\\*([^*]+?)\\*", "<i>$1</i>");
    }

    /** Entry point: creates the GUI on the Event Dispatch Thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SkillSwapApp().setVisible(true));
    }
}
