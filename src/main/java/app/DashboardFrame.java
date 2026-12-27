package app;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.sql.*;
import java.util.*;
import static app.Database.*;

abstract class DashboardFrame extends LoginFrame {
    private UITheme.BadgeLabel groupStatusBadge;
    private UITheme.BadgeLabel sharingBadge;
    private JLabel gpsCoordsLabel;
    private JLabel memberCountBadge;
    private JLabel aiStatusLabel;
    private JProgressBar aiProgress;
    private UITheme.StyledButton btnAcceptInvite;
    private UITheme.StyledButton btnLeaveGroup;
    private UITheme.StyledButton btnInviteMember;
    private UITheme.StyledButton btnStopShare;
    private UITheme.StyledButton btnViewMeeting;
    private UITheme.StyledButton btnFindAI;
    private JPanel membersContainer;
    private JLabel emptyMembersLabel;
    private JList<Person> memberList;

    void home() throws Exception {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UITheme.BG);

        // ---------- TOP HEADER BAR ----------
        root.add(buildHeader(), BorderLayout.NORTH);

        // ---------- MAIN BODY: LEFT SIDEBAR + WORKSPACE ----------
        JPanel body = new JPanel(new BorderLayout(0, 0));
        body.setBackground(UITheme.BG);
        body.add(buildSidebar(), BorderLayout.WEST);
        body.add(buildWorkspace(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        // Group selection refreshes map & member list immediately
        for (var l : groups.getActionListeners()) groups.removeActionListener(l);
        groups.addActionListener(e -> {
            if (groups.getSelectedItem() != null) {
                try {
                    refresh();
                } catch (Exception ignored) {
                }
            } else {
                onStateChanged();
            }
        });

        setContentPane(root);
        loadGroups();
        if (timer != null) timer.stop();
        timer = new javax.swing.Timer(10000, e -> {
            try {
                refresh();
            } catch (Exception ignored) {
            }
        });
        timer.start();
        refresh();
        onStateChanged();
        revalidate();
        repaint();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UITheme.SURFACE);
        header.setPreferredSize(new Dimension(0, 64));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));

        // Left: Brand
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        left.setOpaque(false);
        left.add(new UITheme.LogoMark(34, false));
        JPanel brandTxt = new JPanel(new GridLayout(2, 1, 0, 0));
        brandTxt.setOpaque(false);
        JLabel appTitle = new JLabel("GeoMeet");
        appTitle.setFont(UITheme.font(Font.BOLD, 16));
        appTitle.setForeground(UITheme.TEXT);
        JLabel appSub = new JLabel("Chia sẻ vị trí nhóm ");
        appSub.setFont(UITheme.font(Font.PLAIN, 11));
        appSub.setForeground(UITheme.TEXT_MUTED);
        brandTxt.add(appTitle);
        brandTxt.add(appSub);
        left.add(brandTxt);

        // Center: Group selector + status badge + refresh
        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        center.setOpaque(false);
        JLabel grpLbl = new JLabel("Nhóm:");
        grpLbl.setFont(UITheme.font(Font.BOLD, 12.5f));
        grpLbl.setForeground(UITheme.TEXT_SECONDARY);

        groups.setPreferredSize(new Dimension(210, 36));
        groups.setFont(UITheme.font(Font.BOLD, 12.5f));
        groups.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_STRONG, 1, true));
        groups.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                if (value == null) {
                    l.setText("Chưa có nhóm nào");
                    l.setForeground(UITheme.TEXT_MUTED);
                } else if (value instanceof Group g) {
                    l.setText(g.name() + (g.accepted() ? "" : "  •  Lời mời"));
                    l.setForeground(isSelected ? UITheme.PRIMARY : (g.accepted() ? UITheme.TEXT : UITheme.WARNING));
                }
                return l;
            }
        });

        UITheme.StyledButton refreshBtn = UITheme.outlineButton("", UITheme.TEXT_SECONDARY, UITheme.IconType.REFRESH);
        refreshBtn.setPreferredSize(new Dimension(36, 36));
        refreshBtn.setMargin(new Insets(0, 0, 0, 0));
        refreshBtn.setToolTipText("Làm mới danh sách nhóm và vị trí");
        refreshBtn.addActionListener(e -> run(() -> {
            loadGroups();
            refresh();
        }));

        groupStatusBadge = new UITheme.BadgeLabel("Chưa chọn nhóm", UITheme.SURFACE_ALT, UITheme.TEXT_MUTED, UITheme.TEXT_MUTED);

        center.add(grpLbl);
        center.add(groups);
        center.add(refreshBtn);
        center.add(groupStatusBadge);

        // Right: Sharing indicator + Avatar + Name + Logout
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        right.setOpaque(false);

        sharingBadge = new UITheme.BadgeLabel("Đang tắt GPS", UITheme.SURFACE_ALT, UITheme.TEXT_SECONDARY, UITheme.TEXT_MUTED);

        JPanel divider = new JPanel();
        divider.setPreferredSize(new Dimension(1, 26));
        divider.setBackground(UITheme.BORDER);

        UITheme.AvatarCircle avatar = new UITheme.AvatarCircle(UITheme.initials(name), UITheme.PRIMARY, 34);
        JLabel userLbl = new JLabel(name == null ? "Người dùng" : name);
        userLbl.setFont(UITheme.font(Font.BOLD, 13));
        userLbl.setForeground(UITheme.TEXT);

        UITheme.StyledButton logoutBtn = UITheme.softButton("Đăng xuất", UITheme.DANGER, UITheme.IconType.LOGOUT);
        logoutBtn.setMargin(new Insets(7, 12, 7, 12));
        logoutBtn.setFont(UITheme.font(Font.BOLD, 12));
        logoutBtn.addActionListener(e -> run(() -> {
            String msg = isSharing
                    ? "Bạn có chắc muốn đăng xuất?\nTrạng thái chia sẻ vị trí của bạn vẫn sẽ được giữ nguyên."
                    : "Bạn có chắc muốn đăng xuất?";
            int ok = JOptionPane.showConfirmDialog(this,
                    msg,
                    "Xác nhận đăng xuất", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (ok == JOptionPane.YES_OPTION) {
                login();
            }
        }));

        right.add(sharingBadge);
        right.add(divider);
        right.add(avatar);
        right.add(userLbl);
        right.add(logoutBtn);

        header.add(left, BorderLayout.WEST);
        header.add(center, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private static class TrackWidthPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 48; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private JComponent buildSidebar() {
        TrackWidthPanel side = new TrackWidthPanel();
        side.setBackground(UITheme.SURFACE);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(18, 15, 16, 15));

        // --- Section: Group Management ---
        side.add(leftAlign(UITheme.sectionHeader("QUẢN LÝ NHÓM")));
        side.add(Box.createVerticalStrut(10));

        UITheme.StyledButton btnCreateGroup = fullWidth(UITheme.solidButton("Tạo nhóm mới", UITheme.PRIMARY, UITheme.IconType.GROUP_PLUS));
        btnCreateGroup.addActionListener(e -> run(() -> {
            String n = UITheme.showTextDialog(this, "Tạo nhóm mới",
                    "Đặt tên dễ nhớ cho nhóm bạn bè hoặc đồng nghiệp.",
                    "Tên nhóm", "Ví dụ: Nhóm đi cà phê cuối tuần", "Tạo nhóm", UITheme.PRIMARY, null);
            if (n == null) return;
            try (var c = db()) {
                c.setAutoCommit(false);
                try (var p = c.prepareStatement("INSERT INTO Groups(name,owner_id) VALUES(?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    p.setString(1, n);
                    p.setInt(2, uid);
                    p.executeUpdate();
                    try (var r = p.getGeneratedKeys()) {
                        r.next();
                        try (var m = q(c, "INSERT INTO Members VALUES(?,?,1)", r.getInt(1), uid)) {
                            m.executeUpdate();
                        }
                    }
                    c.commit();
                } catch (Exception ex) {
                    c.rollback();
                    throw ex;
                }
            }
            loadGroups();
            refresh();
        }));

        btnInviteMember = fullWidth(UITheme.outlineButton("Mời thành viên", UITheme.PRIMARY, UITheme.IconType.USER_PLUS));
        btnInviteMember.addActionListener(e -> run(() -> {
            int g = group().id();
            String em = UITheme.showTextDialog(this, "Mời thành viên vào nhóm",
                    "Chỉ trưởng nhóm mới có thể gửi lời mời qua email.",
                    "Email người được mời", "ban@example.com", "Gửi lời mời", UITheme.PRIMARY, null);
            if (em == null) return;
            try (var c = db();
                 var p = q(c, "INSERT INTO Members SELECT g.id,u.id,0 FROM Groups g CROSS JOIN Users u WHERE g.id=? AND g.owner_id=? AND u.email=?", g, uid, em)) {
                if (p.executeUpdate() == 0) {
                    throw new Exception("Không có quyền mời thành viên hoặc email không tồn tại.");
                }
            }
            JOptionPane.showMessageDialog(this, "Đã gửi lời mời tới " + em + "!", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        }));

        btnAcceptInvite = fullWidth(UITheme.softButton("Chấp nhận lời mời", UITheme.SUCCESS, UITheme.IconType.CHECK));
        btnAcceptInvite.addActionListener(e -> run(() -> {
            Database.update("UPDATE Members SET accepted=1 WHERE group_id=? AND user_id=?", group().id(), uid);
            loadGroups();
            refresh();
        }));

        btnLeaveGroup = fullWidth(UITheme.outlineButton("Rời nhóm", UITheme.DANGER, UITheme.IconType.LEAVE));
        btnLeaveGroup.addActionListener(e -> run(() -> {
            Group g = group();
            int ok = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc muốn rời khỏi nhóm \"" + g.name() + "\"?",
                    "Xác nhận rời nhóm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;
            Database.update("DELETE FROM Members WHERE group_id=? AND user_id=?", g.id(), uid);
            loadGroups();
            refresh();
        }));

        side.add(btnCreateGroup);
        side.add(Box.createVerticalStrut(8));
        side.add(btnInviteMember);
        side.add(Box.createVerticalStrut(8));
        side.add(btnAcceptInvite);
        side.add(Box.createVerticalStrut(8));
        side.add(btnLeaveGroup);

        side.add(Box.createVerticalStrut(18));
        side.add(sidebarDivider());
        side.add(Box.createVerticalStrut(16));

        // --- Section: GPS Sharing ---
        side.add(leftAlign(UITheme.sectionHeader("CHIA SẺ VỊ TRÍ (GPS)")));
        side.add(Box.createVerticalStrut(10));

        UITheme.RoundedPanel gpsCard = new UITheme.RoundedPanel(12, UITheme.SURFACE_ALT, UITheme.BORDER, false);
        gpsCard.setLayout(new BoxLayout(gpsCard, BoxLayout.Y_AXIS));
        gpsCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        gpsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        gpsCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        JLabel gpsTitle = new JLabel("Vị trí của bạn");
        gpsTitle.setFont(UITheme.font(Font.BOLD, 11.5f));
        gpsTitle.setForeground(UITheme.TEXT_SECONDARY);
        gpsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        gpsCoordsLabel = new JLabel("Chưa chia sẻ vị trí");
        gpsCoordsLabel.setFont(UITheme.font(Font.BOLD, 11.5f));
        gpsCoordsLabel.setForeground(UITheme.TEXT_MUTED);
        gpsCoordsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        gpsCard.add(gpsTitle);
        gpsCard.add(Box.createVerticalStrut(3));
        gpsCard.add(gpsCoordsLabel);

        UITheme.StyledButton btnUpdateGPS = fullWidth(UITheme.solidButton("Cập nhật vị trí", UITheme.SUCCESS, UITheme.IconType.GPS));
        btnUpdateGPS.addActionListener(e -> run(() -> {
            double biasLat = myLat != null ? myLat : map.getCenterLat();
            double biasLon = myLon != null ? myLon : map.getCenterLon();
            UITheme.LocationChoice choice = UITheme.showLocationDialog(this, myPlaceName, biasLat, biasLon);
            if (choice == null) return;
            if (choice.pickOnMap()) {
                startMapLocationPick();
                return;
            }
            saveMyLocation(choice.lat(), choice.lon(), choice.placeName());
        }));

        btnStopShare = fullWidth(UITheme.softButton("Tắt chia sẻ GPS", UITheme.DANGER, UITheme.IconType.GPS_OFF));
        btnStopShare.addActionListener(e -> run(() -> {
            if (map.isPickMode()) map.stopPickMode();
            Database.update("UPDATE Users SET sharing=0,lat=NULL,lon=NULL WHERE id=?", uid);
            isSharing = false;
            myLat = null;
            myLon = null;
            myPlaceName = null;
            refresh();
        }));

        side.add(gpsCard);
        side.add(Box.createVerticalStrut(10));
        side.add(btnUpdateGPS);
        side.add(Box.createVerticalStrut(8));
        side.add(btnStopShare);

        side.add(Box.createVerticalStrut(18));
        side.add(sidebarDivider());
        side.add(Box.createVerticalStrut(16));

        // --- Section: Map & AI ---
        side.add(leftAlign(UITheme.sectionHeader("BẢN ĐỒ & AI ĐIỂM HẸN")));
        side.add(Box.createVerticalStrut(10));

        UITheme.StyledButton btnCenterMap = fullWidth(UITheme.outlineButton("Xem bản đồ HERE", UITheme.WARNING, UITheme.IconType.MAP));
        btnCenterMap.addActionListener(e -> run(() -> {
            refresh();
            var ps = people();
            if (!ps.isEmpty()) map.fitAll();
        }));

        btnFindAI = fullWidth(UITheme.solidButton("Tìm điểm hẹn AI", UITheme.AI, UITheme.IconType.SPARKLES));
        btnFindAI.addActionListener(e -> run(this::recommend));

        side.add(btnCenterMap);
        side.add(Box.createVerticalStrut(8));
        side.add(btnFindAI);

        side.add(Box.createVerticalGlue());
        side.add(Box.createVerticalStrut(14));

        // Bottom info note
        UITheme.RoundedPanel note = new UITheme.RoundedPanel(10, UITheme.PRIMARY_SOFT,
                UITheme.alpha(UITheme.PRIMARY, 40), false);
        note.setLayout(new BorderLayout(8, 0));
        note.setBorder(BorderFactory.createEmptyBorder(9, 11, 9, 11));
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        JLabel dot = new JLabel(new UITheme.VectorIcon(UITheme.IconType.REFRESH, 14, UITheme.PRIMARY));
        JLabel nt = new JLabel("<html>Tự động cập nhật vị trí<br/>nhóm mỗi 10 giây.</html>");
        nt.setFont(UITheme.font(Font.PLAIN, 11));
        nt.setForeground(UITheme.TEXT_SECONDARY);
        note.add(dot, BorderLayout.WEST);
        note.add(nt, BorderLayout.CENTER);
        side.add(note);

        JScrollPane sp = new JScrollPane(side, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        UITheme.styleScrollPane(sp);
        sp.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UITheme.BORDER));
        sp.setPreferredSize(new Dimension(262, 0));
        return sp;
    }

    private JPanel buildWorkspace() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UITheme.BG);
        wrap.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Map Card
        UITheme.RoundedPanel mapCard = new UITheme.RoundedPanel(14, UITheme.SURFACE, UITheme.BORDER, false);
        mapCard.setLayout(new BorderLayout());
        mapCard.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        mapCard.add(map, BorderLayout.CENTER);

        // Right drawer: Members + AI Recommendation
        JPanel rightCol = new JPanel(new BorderLayout(0, 12));
        rightCol.setOpaque(false);
        rightCol.setMinimumSize(new Dimension(305, 0));
        rightCol.setPreferredSize(new Dimension(334, 0));

        // --- Card 1: Sharing Members ---
        UITheme.RoundedPanel membersCard = new UITheme.RoundedPanel(14, UITheme.SURFACE, UITheme.BORDER, false);
        membersCard.setLayout(new BorderLayout(0, 8));
        membersCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));
        membersCard.setPreferredSize(new Dimension(334, 240));

        JPanel mHead = new JPanel(new BorderLayout());
        mHead.setOpaque(false);
        JLabel mTitle = new JLabel("Thành viên đang chia sẻ");
        mTitle.setFont(UITheme.font(Font.BOLD, 13.5f));
        mTitle.setForeground(UITheme.TEXT);
        memberCountBadge = new JLabel("0");
        memberCountBadge.setFont(UITheme.font(Font.BOLD, 11.5f));
        memberCountBadge.setForeground(UITheme.PRIMARY);
        memberCountBadge.setOpaque(true);
        memberCountBadge.setBackground(UITheme.PRIMARY_SOFT);
        memberCountBadge.setBorder(BorderFactory.createEmptyBorder(2, 9, 2, 9));
        mHead.add(mTitle, BorderLayout.WEST);
        mHead.add(memberCountBadge, BorderLayout.EAST);

        memberList = new JList<>(memberListModel);
        memberList.setOpaque(false);
        memberList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        memberList.setFixedCellHeight(52);
        memberList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            UITheme.RoundedPanel row = new UITheme.RoundedPanel(10,
                    isSelected ? UITheme.PRIMARY_SOFT : UITheme.SURFACE_ALT,
                    isSelected ? UITheme.alpha(UITheme.PRIMARY, 90) : UITheme.BORDER, false);
            row.setLayout(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

            Color[] palette = {UITheme.PRIMARY, UITheme.TEAL, UITheme.AI, UITheme.WARNING, UITheme.SUCCESS};
            Color avatarColor = palette[Math.abs(value.name().hashCode()) % palette.length];
            UITheme.AvatarCircle av = new UITheme.AvatarCircle(UITheme.initials(value.name()), avatarColor, 32);

            JPanel info = new JPanel(new GridLayout(2, 1, 0, 1));
            info.setOpaque(false);
            JLabel n = new JLabel(value.name());
            n.setFont(UITheme.font(Font.BOLD, 12.5f));
            n.setForeground(UITheme.TEXT);
            JLabel co = new JLabel(String.format(Locale.ROOT, "%.4f, %.4f", value.lat(), value.lon()));
            co.setFont(UITheme.font(Font.PLAIN, 11.5f));
            co.setForeground(UITheme.TEXT_SECONDARY);
            info.add(n);
            info.add(co);

            JLabel pin = new JLabel(new UITheme.VectorIcon(UITheme.IconType.PIN, 15,
                    isSelected ? UITheme.PRIMARY : UITheme.TEXT_MUTED));

            row.add(av, BorderLayout.WEST);
            row.add(info, BorderLayout.CENTER);
            row.add(pin, BorderLayout.EAST);

            JPanel outer = new JPanel(new BorderLayout());
            outer.setOpaque(false);
            outer.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
            outer.add(row, BorderLayout.CENTER);
            return outer;
        });
        memberList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Person p = memberList.getSelectedValue();
                if (p != null) map.center(p.lat(), p.lon());
            }
        });

        JScrollPane mScroll = new JScrollPane(memberList);
        UITheme.styleScrollPane(mScroll);

        emptyMembersLabel = new JLabel("<html><center>Chưa có thành viên nào chia sẻ vị trí.<br/>Hãy chọn nhóm và bật GPS.</center></html>",
                SwingConstants.CENTER);
        emptyMembersLabel.setFont(UITheme.font(Font.PLAIN, 12));
        emptyMembersLabel.setForeground(UITheme.TEXT_MUTED);
        emptyMembersLabel.setBorder(BorderFactory.createEmptyBorder(22, 10, 22, 10));

        membersContainer = new JPanel(new CardLayout());
        membersContainer.setOpaque(false);
        membersContainer.add(emptyMembersLabel, "empty");
        membersContainer.add(mScroll, "list");

        JLabel mHint = new JLabel("Nhấp vào thành viên để định vị trên bản đồ");
        mHint.setFont(UITheme.font(Font.PLAIN, 11));
        mHint.setForeground(UITheme.TEXT_MUTED);

        membersCard.add(mHead, BorderLayout.NORTH);
        membersCard.add(membersContainer, BorderLayout.CENTER);
        membersCard.add(mHint, BorderLayout.SOUTH);

        // --- Card 2: AI Meeting Point ---
        UITheme.RoundedPanel aiCard = new UITheme.RoundedPanel(14, UITheme.SURFACE, UITheme.BORDER, false);
        aiCard.setLayout(new BorderLayout(0, 8));
        aiCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));

        JPanel aiHead = new JPanel(new BorderLayout(6, 0));
        aiHead.setOpaque(false);
        JPanel aiTitleWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        aiTitleWrap.setOpaque(false);
        aiTitleWrap.add(new JLabel(new UITheme.VectorIcon(UITheme.IconType.SPARKLES, 16, UITheme.AI)));
        JLabel aiTitle = new JLabel("Đề xuất điểm hẹn AI");
        aiTitle.setFont(UITheme.font(Font.BOLD, 13.5f));
        aiTitle.setForeground(UITheme.TEXT);
        aiTitleWrap.add(aiTitle);

        aiStatusLabel = new JLabel("Sẵn sàng");
        aiStatusLabel.setFont(UITheme.font(Font.BOLD, 11));
        aiStatusLabel.setForeground(UITheme.AI);
        aiStatusLabel.setOpaque(true);
        aiStatusLabel.setBackground(UITheme.AI_SOFT);
        aiStatusLabel.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

        aiHead.add(aiTitleWrap, BorderLayout.WEST);
        aiHead.add(aiStatusLabel, BorderLayout.EAST);

        aiProgress = new JProgressBar();
        aiProgress.setIndeterminate(true);
        aiProgress.setPreferredSize(new Dimension(0, 4));
        aiProgress.setForeground(UITheme.AI);
        aiProgress.setBackground(UITheme.AI_SOFT);
        aiProgress.setBorderPainted(false);
        aiProgress.setVisible(false);

        JPanel aiTop = new JPanel(new BorderLayout(0, 6));
        aiTop.setOpaque(false);
        aiTop.add(aiHead, BorderLayout.NORTH);
        aiTop.add(aiProgress, BorderLayout.SOUTH);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setFont(UITheme.font(Font.PLAIN, 12.5f));
        output.setForeground(UITheme.TEXT_SECONDARY);
        output.setBackground(UITheme.SURFACE_ALT);
        output.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        if (output.getText().isBlank()) {
            output.setText("Cần ít nhất 2 thành viên đang chia sẻ vị trí.\n\nNhấn \"Tìm điểm hẹn AI\" để tính thời gian di chuyển bằng ô tô qua HERE Routing và chấm điểm công bằng (40% trung bình + 40% tối đa + 20% chênh lệch).");
        }

        JScrollPane aiScroll = new JScrollPane(output);
        UITheme.styleScrollPane(aiScroll);
        aiScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1, true));

        btnViewMeeting = UITheme.softButton("Xem điểm hẹn trên bản đồ", UITheme.AI, UITheme.IconType.PIN);
        btnViewMeeting.setEnabled(lastMeeting != null);
        btnViewMeeting.addActionListener(e -> {
            if (lastMeeting != null) {
                map.center(lastMeeting.lat(), lastMeeting.lon());
                map.setZoom(15);
            }
        });

        aiCard.add(aiTop, BorderLayout.NORTH);
        aiCard.add(aiScroll, BorderLayout.CENTER);
        aiCard.add(btnViewMeeting, BorderLayout.SOUTH);

        rightCol.add(membersCard, BorderLayout.NORTH);
        rightCol.add(aiCard, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mapCard, rightCol);
        split.setBorder(null);
        split.setOpaque(false);
        split.setDividerSize(10);
        split.setResizeWeight(1.0);
        split.setContinuousLayout(true);

        wrap.add(split, BorderLayout.CENTER);
        return wrap;
    }

    void startMapLocationPick() {
        map.startPickMode(new HereMap.PickListener() {
            @Override
            public void onConfirmed(double lat, double lon, String placeName) {
                run(() -> saveMyLocation(lat, lon, placeName));
            }

            @Override
            public void onCancelled() {
                onStateChanged();
            }
        });
    }

    private void saveMyLocation(double lat, double lon, String placeName) throws Exception {
        Database.update("UPDATE Users SET lat=?,lon=?,sharing=1,updated=SYSUTCDATETIME() WHERE id=?",
                lat, lon, uid);
        myLat = lat;
        myLon = lon;
        myPlaceName = (placeName != null && !placeName.isBlank()) ? placeName : null;
        isSharing = true;
        map.center(lat, lon);
        refresh();
    }

    @Override
    void onStateChanged() {
        if (groupStatusBadge == null) return;
        Group g = (Group) groups.getSelectedItem();
        if (g == null) {
            groupStatusBadge.update("Chưa chọn nhóm", UITheme.SURFACE_ALT, UITheme.TEXT_MUTED, UITheme.TEXT_MUTED);
            btnAcceptInvite.setEnabled(false);
            btnInviteMember.setEnabled(false);
            btnLeaveGroup.setEnabled(false);
        } else if (!g.accepted()) {
            groupStatusBadge.update("Chờ chấp nhận lời mời", UITheme.WARNING_SOFT, UITheme.WARNING_HOVER, UITheme.WARNING);
            btnAcceptInvite.setEnabled(true);
            btnInviteMember.setEnabled(false);
            btnLeaveGroup.setEnabled(true);
        } else {
            groupStatusBadge.update("Đã tham gia", UITheme.SUCCESS_SOFT, UITheme.SUCCESS_HOVER, UITheme.SUCCESS);
            btnAcceptInvite.setEnabled(false);
            btnInviteMember.setEnabled(true);
            btnLeaveGroup.setEnabled(true);
        }

        if (isSharing && myLat != null && myLon != null) {
            sharingBadge.update("Đang chia sẻ GPS", UITheme.SUCCESS_SOFT, UITheme.SUCCESS_HOVER, UITheme.SUCCESS);
            if (myPlaceName != null && !myPlaceName.isBlank()) {
                String shortPlace = myPlaceName.length() > 26 ? myPlaceName.substring(0, 25) + "…" : myPlaceName;
                gpsCoordsLabel.setText(shortPlace);
                gpsCoordsLabel.setToolTipText(myPlaceName + String.format(Locale.ROOT, " (%.4f, %.4f)", myLat, myLon));
            } else {
                gpsCoordsLabel.setText(String.format(Locale.ROOT, "%.4f, %.4f", myLat, myLon));
                gpsCoordsLabel.setToolTipText(null);
            }
            gpsCoordsLabel.setForeground(UITheme.SUCCESS_HOVER);
            btnStopShare.setEnabled(true);
        } else if (isSharing) {
            sharingBadge.update("Đang chia sẻ GPS", UITheme.SUCCESS_SOFT, UITheme.SUCCESS_HOVER, UITheme.SUCCESS);
            gpsCoordsLabel.setText("Đã bật chia sẻ");
            gpsCoordsLabel.setForeground(UITheme.SUCCESS_HOVER);
            btnStopShare.setEnabled(true);
        } else {
            sharingBadge.update("Đang tắt GPS", UITheme.SURFACE_ALT, UITheme.TEXT_SECONDARY, UITheme.TEXT_MUTED);
            gpsCoordsLabel.setText("Chưa chia sẻ vị trí");
            gpsCoordsLabel.setForeground(UITheme.TEXT_MUTED);
            btnStopShare.setEnabled(false);
        }

        int count = memberListModel.size();
        memberCountBadge.setText(String.valueOf(count));
        if (membersContainer != null) {
            CardLayout cl = (CardLayout) membersContainer.getLayout();
            if (count == 0) {
                if (g != null && !g.accepted()) {
                    emptyMembersLabel.setText("<html><center>Bạn chưa chấp nhận lời mời vào nhóm<br/><b>\"" + g.name() + "\"</b>.</center></html>");
                } else {
                    emptyMembersLabel.setText("<html><center>Chưa có thành viên nào chia sẻ vị trí.<br/>Hãy bật GPS để bắt đầu.</center></html>");
                }
                cl.show(membersContainer, "empty");
            } else {
                cl.show(membersContainer, "list");
            }
        }
    }

    @Override
    void setMeetingSearching(boolean searching, String statusText) {
        if (aiProgress != null) aiProgress.setVisible(searching);
        if (aiStatusLabel != null) aiStatusLabel.setText(statusText);
        if (btnFindAI != null) btnFindAI.setEnabled(!searching);
    }

    @Override
    void onMeetingFound(Place place) {
        lastMeeting = place;
        if (btnViewMeeting != null) btnViewMeeting.setEnabled(place != null);
    }

    private UITheme.StyledButton fullWidth(UITheme.StyledButton b) {
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMargin(new Insets(9, 13, 9, 13));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setMinimumSize(new Dimension(180, 40));
        return b;
    }

    private JComponent leftAlign(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private JComponent sidebarDivider() {
        JPanel d = new JPanel();
        d.setBackground(UITheme.BORDER);
        d.setAlignmentX(Component.LEFT_ALIGNMENT);
        d.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        d.setPreferredSize(new Dimension(0, 1));
        return d;
    }
}
