package app;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.*;
import static app.Database.*;

abstract class BaseFrame extends JFrame {
    HereMap map = new HereMap();
    int uid;
    String name;
    boolean isSharing = false;
    Double myLat = null;
    Double myLon = null;
    String myPlaceName = null;
    Place lastMeeting = null;

    JComboBox<Group> groups = new JComboBox<>();
    JTextArea output = new JTextArea();
    JTextArea locations = new JTextArea();
    DefaultListModel<Person> memberListModel = new DefaultListModel<>();
    javax.swing.Timer timer;

    record Group(int id, String name, boolean accepted) {
        public String toString() {
            return name + (accepted ? "" : " (lời mời)");
        }
    }

    record Person(String name, double lat, double lon) {
        public String toString() {
            return name;
        }
    }

    record Place(String name, double lat, double lon) {
    }

    interface Job {
        void run() throws Exception;
    }

    BaseFrame() {
        super("GeoMeet — Phần mềm chia sẻ vị trí");
        setSize(1200, 740);
        setMinimumSize(new Dimension(980, 640));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UITheme.BG);
    }

    abstract void login();
    abstract void home() throws Exception;
    abstract void recommend() throws Exception;

    // Optional UI refresh hooks overridden by DashboardFrame
    void onStateChanged() {}
    void setMeetingSearching(boolean searching, String statusText) {}
    void onMeetingFound(Place place) {}

    void run(Job j) {
        try {
            j.run();
        } catch (Exception e) {
            String msg = (e.getMessage() == null || e.getMessage().isBlank())
                    ? e.getClass().getSimpleName()
                    : e.getMessage();
            JOptionPane.showMessageDialog(this, msg, "Thông báo lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    JButton button(String title, String color, Job j) {
        UITheme.StyledButton b = UITheme.solidButton(title, Color.decode(color), UITheme.IconType.NONE);
        b.addActionListener(e -> run(j));
        return b;
    }

    String ask(String label) {
        String s = UITheme.showTextDialog(this, label, "Vui lòng nhập thông tin bên dưới.",
                label, "", "Xác nhận", UITheme.PRIMARY, null);
        if (s == null || s.isBlank()) throw new IllegalArgumentException("Đã hủy hoặc bỏ trống");
        return s.trim();
    }

    Group group() {
        Group g = (Group) groups.getSelectedItem();
        if (g == null) throw new IllegalArgumentException("Vui lòng chọn hoặc tạo một nhóm trước");
        return g;
    }

    void loadGroups() throws Exception {
        Group old = (Group) groups.getSelectedItem();
        groups.removeAllItems();
        try (var c = db();
             var p = q(c, "SELECT g.id,g.name,m.accepted FROM Groups g JOIN Members m ON g.id=m.group_id WHERE m.user_id=?", uid);
             var r = p.executeQuery()) {
            while (r.next()) {
                Group g = new Group(r.getInt(1), r.getString(2), r.getBoolean(3));
                groups.addItem(g);
                if (old != null && old.id() == g.id()) groups.setSelectedItem(g);
            }
        }
        onStateChanged();
    }

    java.util.List<Person> people() throws Exception {
        var list = new ArrayList<Person>();
        Group g = group();
        if (!g.accepted()) throw new Exception("Cần chấp nhận lời mời để xem vị trí nhóm");
        try (var c = db();
             var p = q(c, "SELECT u.name,u.lat,u.lon FROM Users u JOIN Members m ON u.id=m.user_id WHERE m.group_id=? AND m.accepted=1 AND u.sharing=1 AND u.lat IS NOT NULL AND EXISTS(SELECT 1 FROM Members WHERE group_id=? AND user_id=? AND accepted=1)", g.id(), g.id(), uid);
             var r = p.executeQuery()) {
            while (r.next()) list.add(new Person(r.getString(1), r.getDouble(2), r.getDouble(3)));
        }
        return list;
    }

    void refresh() throws Exception {
        Group g = (Group) groups.getSelectedItem();
        memberListModel.clear();
        if (g == null) {
            map.people(java.util.List.of());
            locations.setText("Chưa có nhóm nào được chọn.");
            onStateChanged();
            return;
        }
        if (!g.accepted()) {
            map.people(java.util.List.of());
            locations.setText("Nhóm \"" + g.name() + "\" đang chờ bạn chấp nhận lời mời.");
            onStateChanged();
            return;
        }
        StringBuilder b = new StringBuilder("Vị trí đang chia sẻ (làm mới mỗi 10 giây)\n\n");
        var members = people();
        map.people(members);
        for (Person p : members) {
            memberListModel.addElement(p);
            b.append(String.format(Locale.ROOT, "%s: %.5f, %.5f%n", p.name(), p.lat(), p.lon()));
        }
        if (members.isEmpty()) {
            b.append("Chưa có thành viên nào bật chia sẻ vị trí.");
        }
        locations.setText(b.toString());
        onStateChanged();
    }
}
