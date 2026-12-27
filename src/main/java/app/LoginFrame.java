package app;

import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Arrays;
import static app.Database.*;
import static app.PasswordService.*;

abstract class LoginFrame extends BaseFrame {
    private static final String CARD_LOGIN = "login";
    private static final String CARD_REGISTER = "register";

    void login() {
        if (timer != null) timer.stop();
        map.people(java.util.List.of());
        map.meeting(null);
        isSharing = false;
        myLat = null;
        myLon = null;
        myPlaceName = null;
        lastMeeting = null;

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG);

        // ---------- LEFT: Brand / Hero Panel ----------
        HeroPanel hero = new HeroPanel();
        hero.setPreferredSize(new Dimension(540, 740));
        root.add(hero, BorderLayout.WEST);

        // ---------- RIGHT: Auth Card Panel ----------
        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setBackground(UITheme.BG);
        rightWrap.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        UITheme.RoundedPanel card = new UITheme.RoundedPanel(18, UITheme.SURFACE, UITheme.BORDER, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(30, 34, 28, 34));
        card.setPreferredSize(new Dimension(438, 608));
        card.setMaximumSize(new Dimension(458, 640));

        // Segmented tab switcher
        SegmentedSwitch switcher = new SegmentedSwitch("Đăng nhập", "Đăng ký");
        switcher.setAlignmentX(Component.LEFT_ALIGNMENT);
        switcher.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        CardLayout cardLayout = new CardLayout();
        JPanel forms = new JPanel(cardLayout);
        forms.setOpaque(false);
        forms.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Login form refs so Register can prefill email & switch back
        UITheme.StyledTextField loginEmail = new UITheme.StyledTextField("nhap-email@domain.com");
        UITheme.StyledPasswordWrapper loginPass = new UITheme.StyledPasswordWrapper("Nhập mật khẩu");
        UITheme.InlineBanner loginBanner = new UITheme.InlineBanner();

        JPanel loginForm = buildLoginForm(loginEmail, loginPass, loginBanner, () -> {
            loginBanner.clear();
            switcher.select(1);
            cardLayout.show(forms, CARD_REGISTER);
        });

        JPanel registerForm = buildRegisterForm((registeredEmail) -> {
            loginEmail.setText(registeredEmail);
            loginPass.setText("");
            switcher.select(0);
            cardLayout.show(forms, CARD_LOGIN);
            loginBanner.showSuccess("Đăng ký tài khoản thành công! Vui lòng đăng nhập.");
            SwingUtilities.invokeLater(loginPass.field::requestFocusInWindow);
        }, () -> {
            switcher.select(0);
            cardLayout.show(forms, CARD_LOGIN);
        });

        forms.add(loginForm, CARD_LOGIN);
        forms.add(registerForm, CARD_REGISTER);

        switcher.setListener(idx -> {
            cardLayout.show(forms, idx == 0 ? CARD_LOGIN : CARD_REGISTER);
            if (idx == 0) {
                SwingUtilities.invokeLater(loginEmail::requestFocusInWindow);
            }
        });

        card.add(switcher);
        card.add(Box.createVerticalStrut(22));
        card.add(forms);

        rightWrap.add(card);
        root.add(rightWrap, BorderLayout.CENTER);

        setContentPane(root);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(loginEmail::requestFocusInWindow);
    }

    private JPanel buildLoginForm(UITheme.StyledTextField email,
                                  UITheme.StyledPasswordWrapper pass,
                                  UITheme.InlineBanner banner,
                                  Runnable goRegister) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Chào mừng trở lại");
        title.setFont(UITheme.font(Font.BOLD, 24));
        title.setForeground(UITheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("<html><body style='width:340px'>Đăng nhập để theo dõi vị trí nhóm và tìm điểm hẹn tối ưu.</body></html>");
        sub.setFont(UITheme.font(Font.PLAIN, 13));
        sub.setForeground(UITheme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel emailLbl = UITheme.fieldLabel("Email");
        emailLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        email.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        email.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLbl = UITheme.fieldLabel("Mật khẩu");
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        pass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pass.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        UITheme.StyledButton submitBtn = UITheme.solidButton("Đăng nhập", UITheme.PRIMARY, UITheme.IconType.NONE);
        submitBtn.setFont(UITheme.font(Font.BOLD, 14));
        submitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        submitBtn.setPreferredSize(new Dimension(360, 46));
        submitBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        Runnable doLogin = () -> {
            String em = email.getText().trim();
            char[] pw = pass.getPassword();
            if (em.isEmpty() || !em.contains("@")) {
                banner.showError("Vui lòng nhập địa chỉ email hợp lệ.");
                email.requestFocusInWindow();
                return;
            }
            if (pw.length == 0) {
                banner.showError("Vui lòng nhập mật khẩu.");
                pass.field.requestFocusInWindow();
                return;
            }
            banner.clear();
            submitBtn.setEnabled(false);
            submitBtn.setText("Đang đăng nhập...");

            new SwingWorker<Object[], Void>() {
                @Override
                protected Object[] doInBackground() throws Exception {
                    try (var c = db();
                         var s = q(c, "SELECT id,name,password,sharing,lat,lon FROM Users WHERE email=?", em);
                         var r = s.executeQuery()) {
                        if (!r.next() || !verify(pw, r.getString("password"))) {
                            throw new Exception("Email hoặc mật khẩu không chính xác.");
                        }
                        int userId = r.getInt("id");
                        String userName = r.getString("name");
                        boolean sharing = r.getBoolean("sharing");
                        Object latObj = r.getObject("lat");
                        Object lonObj = r.getObject("lon");
                        Double latVal = latObj == null ? null : ((Number) latObj).doubleValue();
                        Double lonVal = lonObj == null ? null : ((Number) lonObj).doubleValue();
                        return new Object[]{userId, userName, sharing, latVal, lonVal};
                    } finally {
                        Arrays.fill(pw, '\0');
                    }
                }

                @Override
                protected void done() {
                    submitBtn.setEnabled(true);
                    submitBtn.setText("Đăng nhập");
                    try {
                        Object[] res = get();
                        uid = (Integer) res[0];
                        name = (String) res[1];
                        isSharing = (Boolean) res[2];
                        myLat = (Double) res[3];
                        myLon = (Double) res[4];
                        home();
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        banner.showError(cause.getMessage() != null ? cause.getMessage() : "Không thể kết nối cơ sở dữ liệu.");
                    }
                }
            }.execute();
        };

        submitBtn.addActionListener(e -> doLogin.run());
        email.addActionListener(e -> pass.field.requestFocusInWindow());
        pass.field.addActionListener(e -> doLogin.run());

        // Hint card for security
        UITheme.RoundedPanel tip = new UITheme.RoundedPanel(10, UITheme.PRIMARY_SOFT,
                UITheme.alpha(UITheme.PRIMARY, 45), false);
        tip.setLayout(new BorderLayout(10, 0));
        tip.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        tip.setAlignmentX(Component.LEFT_ALIGNMENT);
        tip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        JLabel shieldLbl = new JLabel(new UITheme.VectorIcon(UITheme.IconType.SHIELD, 18, UITheme.PRIMARY));
        JLabel tipText = new JLabel("<html><body style='width:280px'>Mật khẩu được mã hóa. Dữ liệu vị trí chỉ hiển thị cho thành viên cùng nhóm.</body></html>");
        tipText.setFont(UITheme.font(Font.PLAIN, 11.5f));
        tipText.setForeground(UITheme.TEXT_SECONDARY);
        tip.add(shieldLbl, BorderLayout.WEST);
        tip.add(tipText, BorderLayout.CENTER);

        // Footer link
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        foot.setOpaque(false);
        foot.setAlignmentX(Component.LEFT_ALIGNMENT);
        foot.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        JLabel askLbl = new JLabel("Chưa có tài khoản?");
        askLbl.setFont(UITheme.font(Font.PLAIN, 13));
        askLbl.setForeground(UITheme.TEXT_SECONDARY);
        JButton link = linkButton("Đăng ký ngay", UITheme.PRIMARY, goRegister);
        foot.add(askLbl);
        foot.add(link);

        p.add(title);
        p.add(Box.createVerticalStrut(5));
        p.add(sub);
        p.add(Box.createVerticalStrut(24));
        p.add(emailLbl);
        p.add(Box.createVerticalStrut(6));
        p.add(email);
        p.add(Box.createVerticalStrut(14));
        p.add(passLbl);
        p.add(Box.createVerticalStrut(6));
        p.add(pass);
        p.add(Box.createVerticalStrut(14));
        p.add(banner);
        p.add(Box.createVerticalStrut(14));
        p.add(submitBtn);
        p.add(Box.createVerticalStrut(22));
        p.add(tip);
        p.add(Box.createVerticalGlue());
        p.add(foot);
        return p;
    }

    private JPanel buildRegisterForm(java.util.function.Consumer<String> onSuccess, Runnable goLogin) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Tạo tài khoản mới");
        title.setFont(UITheme.font(Font.BOLD, 24));
        title.setForeground(UITheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("<html><body style='width:340px'>Đăng ký miễn phí để tạo nhóm và chia sẻ vị trí.</body></html>");
        sub.setFont(UITheme.font(Font.PLAIN, 13));
        sub.setForeground(UITheme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.StyledTextField fullName = new UITheme.StyledTextField("Ví dụ: Nguyễn Văn An");
        fullName.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        fullName.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.StyledTextField email = new UITheme.StyledTextField("nhap-email@domain.com");
        email.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        email.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.StyledPasswordWrapper pass = new UITheme.StyledPasswordWrapper("Tối thiểu 8 ký tự");
        pass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        pass.setAlignmentX(Component.LEFT_ALIGNMENT);

        PasswordStrengthBar strengthBar = new PasswordStrengthBar();
        strengthBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        strengthBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        pass.field.getDocument().addDocumentListener(new DocumentListener() {
            void upd() { strengthBar.updatePassword(pass.getPassword()); }
            @Override public void insertUpdate(DocumentEvent e) { upd(); }
            @Override public void removeUpdate(DocumentEvent e) { upd(); }
            @Override public void changedUpdate(DocumentEvent e) { upd(); }
        });

        UITheme.StyledPasswordWrapper confirm = new UITheme.StyledPasswordWrapper("Nhập lại mật khẩu");
        confirm.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        confirm.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.InlineBanner banner = new UITheme.InlineBanner();
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        UITheme.StyledButton submitBtn = UITheme.solidButton("Tạo tài khoản", UITheme.SUCCESS, UITheme.IconType.USER_PLUS);
        submitBtn.setFont(UITheme.font(Font.BOLD, 14));
        submitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        submitBtn.setPreferredSize(new Dimension(360, 46));
        submitBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        Runnable doRegister = () -> {
            String n = fullName.getText().trim();
            String em = email.getText().trim();
            char[] pw = pass.getPassword();
            char[] cf = confirm.getPassword();

            if (n.isEmpty()) {
                banner.showError("Vui lòng nhập họ và tên của bạn.");
                fullName.requestFocusInWindow();
                return;
            }
            if (em.isEmpty() || !em.contains("@") || em.startsWith("@") || em.endsWith("@")) {
                banner.showError("Vui lòng nhập địa chỉ email hợp lệ.");
                email.requestFocusInWindow();
                return;
            }
            if (pw.length < 8) {
                banner.showError("Mật khẩu phải có tối thiểu 8 ký tự.");
                pass.field.requestFocusInWindow();
                return;
            }
            if (!Arrays.equals(pw, cf)) {
                banner.showError("Mật khẩu xác nhận không khớp.");
                confirm.field.requestFocusInWindow();
                return;
            }

            banner.clear();
            submitBtn.setEnabled(false);
            submitBtn.setText("Đang tạo tài khoản...");

            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    try {
                        Database.update("INSERT INTO Users(name,email,password) VALUES(?,?,?)", n, em, encode(pw));
                    } finally {
                        Arrays.fill(pw, '\0');
                        Arrays.fill(cf, '\0');
                    }
                    return null;
                }

                @Override
                protected void done() {
                    submitBtn.setEnabled(true);
                    submitBtn.setText("Tạo tài khoản");
                    try {
                        get();
                        fullName.setText("");
                        email.setText("");
                        pass.setText("");
                        confirm.setText("");
                        strengthBar.updatePassword(new char[0]);
                        onSuccess.accept(em);
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        String msg = cause.getMessage() != null ? cause.getMessage() : "Đăng ký thất bại.";
                        if (msg.toLowerCase().contains("unique") || msg.toLowerCase().contains("duplicate")) {
                            msg = "Email này đã được đăng ký trước đó.";
                        }
                        banner.showError(msg);
                    }
                }
            }.execute();
        };

        submitBtn.addActionListener(e -> doRegister.run());
        fullName.addActionListener(e -> email.requestFocusInWindow());
        email.addActionListener(e -> pass.field.requestFocusInWindow());
        pass.field.addActionListener(e -> confirm.field.requestFocusInWindow());
        confirm.field.addActionListener(e -> doRegister.run());

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        foot.setOpaque(false);
        foot.setAlignmentX(Component.LEFT_ALIGNMENT);
        foot.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        JLabel askLbl = new JLabel("Đã có tài khoản?");
        askLbl.setFont(UITheme.font(Font.PLAIN, 13));
        askLbl.setForeground(UITheme.TEXT_SECONDARY);
        JButton link = linkButton("Đăng nhập", UITheme.PRIMARY, goLogin);
        foot.add(askLbl);
        foot.add(link);

        JLabel nLbl = UITheme.fieldLabel("Họ và tên");
        nLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel eLbl = UITheme.fieldLabel("Email");
        eLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel pLbl = UITheme.fieldLabel("Mật khẩu");
        pLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel cLbl = UITheme.fieldLabel("Xác nhận mật khẩu");
        cLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(title);
        p.add(Box.createVerticalStrut(4));
        p.add(sub);
        p.add(Box.createVerticalStrut(16));
        p.add(nLbl);
        p.add(Box.createVerticalStrut(5));
        p.add(fullName);
        p.add(Box.createVerticalStrut(10));
        p.add(eLbl);
        p.add(Box.createVerticalStrut(5));
        p.add(email);
        p.add(Box.createVerticalStrut(10));
        p.add(pLbl);
        p.add(Box.createVerticalStrut(5));
        p.add(pass);
        p.add(Box.createVerticalStrut(5));
        p.add(strengthBar);
        p.add(Box.createVerticalStrut(8));
        p.add(cLbl);
        p.add(Box.createVerticalStrut(5));
        p.add(confirm);
        p.add(Box.createVerticalStrut(12));
        p.add(banner);
        p.add(Box.createVerticalStrut(12));
        p.add(submitBtn);
        p.add(Box.createVerticalGlue());
        p.add(foot);
        return p;
    }

    private JButton linkButton(String text, Color color, Runnable action) {
        JButton b = new JButton(text);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setForeground(color);
        b.setFont(UITheme.font(Font.BOLD, 13));
        b.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> action.run());
        return b;
    }

    // ---------- Segmented Login/Register Tab Control ----------
    private static class SegmentedSwitch extends JPanel {
        private int selected = 0;
        private java.util.function.IntConsumer listener;
        private final JButton b0;
        private final JButton b1;

        SegmentedSwitch(String left, String right) {
            setLayout(new GridLayout(1, 2, 4, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            b0 = makeTab(left, 0);
            b1 = makeTab(right, 1);
            add(b0);
            add(b1);
            updateStyles();
        }

        private JButton makeTab(String text, int index) {
            JButton b = new JButton(text) {
                @Override
                protected void paintComponent(Graphics g0) {
                    if (selected == index) {
                        Graphics2D g = (Graphics2D) g0.create();
                        UITheme.enableAA(g);
                        g.setColor(UITheme.alpha(Color.BLACK, 18));
                        g.fill(new RoundRectangle2D.Double(0, 1, getWidth(), getHeight() - 1, 9, 9));
                        g.setColor(UITheme.SURFACE);
                        g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight() - 1, 9, 9));
                        g.dispose();
                    }
                    super.paintComponent(g0);
                }
            };
            b.setOpaque(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.setFont(UITheme.font(Font.BOLD, 13));
            b.addActionListener(e -> {
                select(index);
                if (listener != null) listener.accept(index);
            });
            return b;
        }

        void select(int idx) {
            selected = idx;
            updateStyles();
        }

        void setListener(java.util.function.IntConsumer l) {
            this.listener = l;
        }

        private void updateStyles() {
            b0.setForeground(selected == 0 ? UITheme.TEXT : UITheme.TEXT_SECONDARY);
            b1.setForeground(selected == 1 ? UITheme.TEXT : UITheme.TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            UITheme.enableAA(g);
            g.setColor(Color.decode("#F1F5F9"));
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    // ---------- Password Strength Indicator ----------
    private static class PasswordStrengthBar extends JPanel {
        private int score = 0; // 0..3
        private final JLabel status = new JLabel("Độ mạnh: nhập tối thiểu 8 ký tự");

        PasswordStrengthBar() {
            setLayout(new BorderLayout(8, 0));
            setOpaque(false);
            status.setFont(UITheme.font(Font.PLAIN, 11));
            status.setForeground(UITheme.TEXT_MUTED);
            JPanel bars = new JPanel() {
                @Override
                protected void paintComponent(Graphics g0) {
                    super.paintComponent(g0);
                    Graphics2D g = (Graphics2D) g0.create();
                    UITheme.enableAA(g);
                    int gap = 4, bw = (getWidth() - gap * 2) / 3, bh = 5, by = (getHeight() - bh) / 2;
                    Color active = score == 1 ? UITheme.DANGER : (score == 2 ? UITheme.WARNING : UITheme.SUCCESS);
                    for (int i = 0; i < 3; i++) {
                        g.setColor(i < score ? active : UITheme.BORDER);
                        g.fill(new RoundRectangle2D.Double(i * (bw + gap), by, bw, bh, 4, 4));
                    }
                    g.dispose();
                }
            };
            bars.setOpaque(false);
            bars.setPreferredSize(new Dimension(110, 14));
            add(bars, BorderLayout.WEST);
            add(status, BorderLayout.CENTER);
        }

        void updatePassword(char[] pw) {
            if (pw.length == 0) {
                score = 0;
                status.setText("Nhập tối thiểu 8 ký tự");
                status.setForeground(UITheme.TEXT_MUTED);
            } else {
                int s = 0;
                if (pw.length >= 8) s++;
                boolean hasDigit = false, hasUpper = false, hasSym = false;
                for (char ch : pw) {
                    if (Character.isDigit(ch)) hasDigit = true;
                    else if (Character.isUpperCase(ch)) hasUpper = true;
                    else if (!Character.isLetterOrDigit(ch)) hasSym = true;
                }
                if (pw.length >= 8 && (hasDigit || hasUpper)) s++;
                if (pw.length >= 10 && hasDigit && (hasUpper || hasSym)) s++;
                score = Math.max(1, s);
                if (score == 1) {
                    status.setText("Yếu (cần >= 8 ký tự)");
                    status.setForeground(UITheme.DANGER);
                } else if (score == 2) {
                    status.setText("Trung bình");
                    status.setForeground(UITheme.WARNING);
                } else {
                    status.setText("Mạnh");
                    status.setForeground(UITheme.SUCCESS);
                }
            }
            repaint();
        }
    }

    // ---------- Left Brand Hero Panel with Custom Vector Art ----------
    private static class HeroPanel extends JPanel {
        HeroPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(42, 40, 38, 40));
            setOpaque(false);

            // Brand Row
            JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            brand.setOpaque(false);
            brand.setAlignmentX(Component.LEFT_ALIGNMENT);
            brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            brand.add(new UITheme.LogoMark(42, true));
            JPanel brandText = new JPanel();
            brandText.setOpaque(false);
            brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
            JLabel appName = new JLabel("GeoMeet");
            appName.setFont(UITheme.font(Font.BOLD, 21));
            appName.setForeground(Color.WHITE);
            JLabel appSub = new JLabel("HERE Maps Desktop");
            appSub.setFont(UITheme.font(Font.PLAIN, 12));
            appSub.setForeground(new Color(203, 213, 225));
            brandText.add(appName);
            brandText.add(appSub);
            brand.add(brandText);

            // Headline
            JLabel headline = new JLabel("<html><body style='width:380px'>Kết nối vị trí nhóm,<br/>chọn điểm hẹn công bằng.</body></html>");
            headline.setFont(UITheme.font(Font.BOLD, 30));
            headline.setForeground(Color.WHITE);
            headline.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel desc = new JLabel("<html><body style='width:420px'>Quản lý nhóm bạn bè, chia sẻ tọa độ trực tiếp trên bản đồ HERE<br/>và để AI đề xuất nơi gặp mặt tối ưu theo thời gian di chuyển thực tế.</body></html>");
            desc.setFont(UITheme.font(Font.PLAIN, 14));
            desc.setForeground(new Color(226, 232, 240));
            desc.setAlignmentX(Component.LEFT_ALIGNMENT);

            // Decorative Radar / Map Card
            JPanel mapArt = new JPanel() {
                @Override
                protected void paintComponent(Graphics g0) {
                    super.paintComponent(g0);
                    Graphics2D g = (Graphics2D) g0.create();
                    UITheme.enableAA(g);
                    int w = getWidth(), h = getHeight();
                    // Glass panel
                    g.setColor(new Color(255, 255, 255, 18));
                    g.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 18, 18));
                    g.setColor(new Color(255, 255, 255, 38));
                    g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2, 18, 18));

                    // Subtle grid inside
                    g.setClip(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 18, 18));
                    g.setColor(new Color(255, 255, 255, 16));
                    for (int gx = 32; gx < w; gx += 36) g.drawLine(gx, 0, gx, h);
                    for (int gy = 28; gy < h; gy += 36) g.drawLine(0, gy, w, gy);

                    int cx = w / 2, cy = h / 2 + 4;
                    // Radar rings
                    for (int r : new int[]{36, 72, 108}) {
                        g.setColor(new Color(96, 165, 250, 48 - r / 4));
                        g.setStroke(new BasicStroke(1.2f));
                        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                    }

                    // Member positions
                    int[][] pts = {{cx - 120, cy - 38}, {cx + 115, cy - 42}, {cx - 52, cy + 56}};
                    String[] labels = {"Minh", "Lan", "Hùng"};
                    Stroke dashed = new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            1f, new float[]{5f, 5f}, 0f);
                    g.setStroke(dashed);
                    g.setColor(new Color(147, 197, 253, 180));
                    for (int[] pt : pts) g.drawLine(pt[0], pt[1], cx, cy);

                    // Draw member dots + pills
                    for (int i = 0; i < pts.length; i++) {
                        int px = pts[i][0], py = pts[i][1];
                        g.setColor(new Color(59, 130, 246, 80));
                        g.fill(new Ellipse2D.Double(px - 13, py - 13, 26, 26));
                        g.setColor(Color.decode("#3B82F6"));
                        g.fill(new Ellipse2D.Double(px - 7, py - 7, 14, 14));
                        g.setColor(Color.WHITE);
                        g.setStroke(new BasicStroke(2f));
                        g.draw(new Ellipse2D.Double(px - 7, py - 7, 14, 14));

                        g.setFont(UITheme.font(Font.BOLD, 11));
                        FontMetrics fm = g.getFontMetrics();
                        int lw = fm.stringWidth(labels[i]) + 14;
                        g.setColor(new Color(15, 23, 42, 200));
                        g.fill(new RoundRectangle2D.Double(px - lw / 2.0, py + 12, lw, 20, 10, 10));
                        g.setColor(Color.WHITE);
                        g.drawString(labels[i], px - fm.stringWidth(labels[i]) / 2, py + 26);
                    }

                    // Central AI Meeting pin
                    g.setColor(new Color(167, 139, 250, 75));
                    g.fill(new Ellipse2D.Double(cx - 22, cy - 22, 44, 44));
                    g.setColor(Color.decode("#8B5CF6"));
                    g.fill(new Ellipse2D.Double(cx - 12, cy - 12, 24, 24));
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(2.2f));
                    g.draw(new Ellipse2D.Double(cx - 12, cy - 12, 24, 24));
                    g.fill(new Ellipse2D.Double(cx - 3.5, cy - 3.5, 7, 7));

                    String meetText = "Điểm hẹn tối ưu AI";
                    g.setFont(UITheme.font(Font.BOLD, 11));
                    FontMetrics fm = g.getFontMetrics();
                    int mw = fm.stringWidth(meetText) + 18;
                    g.setColor(Color.decode("#7C3AED"));
                    g.fill(new RoundRectangle2D.Double(cx - mw / 2.0, cy - 42, mw, 22, 11, 11));
                    g.setColor(Color.WHITE);
                    g.drawString(meetText, cx - fm.stringWidth(meetText) / 2, cy - 27);
                    g.dispose();
                }
            };
            mapArt.setOpaque(false);
            mapArt.setAlignmentX(Component.LEFT_ALIGNMENT);
            mapArt.setMaximumSize(new Dimension(Integer.MAX_VALUE, 195));
            mapArt.setPreferredSize(new Dimension(420, 195));

            // Feature rows
            JPanel features = new JPanel();
            features.setOpaque(false);
            features.setLayout(new BoxLayout(features, BoxLayout.Y_AXIS));
            features.setAlignmentX(Component.LEFT_ALIGNMENT);
            features.add(featureRow(UITheme.IconType.USERS, "Nhóm riêng tư & lời mời an toàn",
                    "Chỉ thành viên đã chấp nhận lời mời mới xem được vị trí."));
            features.add(Box.createVerticalStrut(12));
            features.add(featureRow(UITheme.IconType.MAP, "Bản đồ HERE tương tác trực tiếp",
                    "Kéo thả, thu phóng mượt mà và tự động cập nhật mỗi 10 giây."));
            features.add(Box.createVerticalStrut(12));
            features.add(featureRow(UITheme.IconType.SPARKLES, "Gợi ý điểm hẹn thông minh (AI)",
                    "Tối ưu thời gian lái xe trung bình, tối đa và độ công bằng."));

            JLabel footer = new JLabel("Java Swing • HERE Maps API • SQL Server • Gemini AI");
            footer.setFont(UITheme.font(Font.PLAIN, 11.5f));
            footer.setForeground(new Color(148, 163, 184));
            footer.setAlignmentX(Component.LEFT_ALIGNMENT);

            add(brand);
            add(Box.createVerticalStrut(32));
            add(headline);
            add(Box.createVerticalStrut(12));
            add(desc);
            add(Box.createVerticalStrut(26));
            add(mapArt);
            add(Box.createVerticalStrut(26));
            add(features);
            add(Box.createVerticalGlue());
            add(footer);
        }

        private JPanel featureRow(UITheme.IconType icon, String title, String subtitle) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            UITheme.RoundedPanel iconBox = new UITheme.RoundedPanel(10, new Color(255, 255, 255, 24),
                    new Color(255, 255, 255, 42), false);
            iconBox.setLayout(new GridBagLayout());
            iconBox.setPreferredSize(new Dimension(40, 40));
            iconBox.add(new JLabel(new UITheme.VectorIcon(icon, 18, Color.decode("#93C5FD"))));

            JPanel txt = new JPanel(new GridLayout(2, 1, 0, 2));
            txt.setOpaque(false);
            JLabel t = new JLabel(title);
            t.setFont(UITheme.font(Font.BOLD, 13));
            t.setForeground(Color.WHITE);
            JLabel s = new JLabel(subtitle);
            s.setFont(UITheme.font(Font.PLAIN, 11.5f));
            s.setForeground(new Color(203, 213, 225));
            txt.add(t);
            txt.add(s);

            row.add(iconBox, BorderLayout.WEST);
            row.add(txt, BorderLayout.CENTER);
            return row;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            UITheme.enableAA(g);
            int w = getWidth(), h = getHeight();
            GradientPaint gp = new GradientPaint(0, 0, UITheme.HERO_DARK, w, h, UITheme.HERO_MID);
            g.setPaint(gp);
            g.fillRect(0, 0, w, h);

            // Soft teal glow top-right
            RadialGradientPaint glow1 = new RadialGradientPaint(
                    new Point2D.Float(w * 0.9f, h * 0.12f), w * 0.65f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(15, 118, 110, 120), new Color(15, 118, 110, 0)});
            g.setPaint(glow1);
            g.fillRect(0, 0, w, h);

            // Soft purple glow bottom-left
            RadialGradientPaint glow2 = new RadialGradientPaint(
                    new Point2D.Float(w * 0.1f, h * 0.88f), w * 0.55f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(124, 58, 237, 85), new Color(124, 58, 237, 0)});
            g.setPaint(glow2);
            g.fillRect(0, 0, w, h);
            g.dispose();
        }
    }
}
