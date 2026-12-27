package app;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

final class UITheme {
    // Color palette (modern light SaaS / maps aesthetic)
    static final Color BG = Color.decode("#F4F6FA");
    static final Color SURFACE = Color.decode("#FFFFFF");
    static final Color SURFACE_ALT = Color.decode("#F8FAFC");
    static final Color BORDER = Color.decode("#E2E8F0");
    static final Color BORDER_STRONG = Color.decode("#CBD5E1");

    static final Color TEXT = Color.decode("#0F172A");
    static final Color TEXT_SECONDARY = Color.decode("#475569");
    static final Color TEXT_MUTED = Color.decode("#94A3B8");

    static final Color PRIMARY = Color.decode("#2563EB");
    static final Color PRIMARY_HOVER = Color.decode("#1D4ED8");
    static final Color PRIMARY_SOFT = Color.decode("#EFF6FF");

    static final Color SUCCESS = Color.decode("#059669");
    static final Color SUCCESS_HOVER = Color.decode("#047857");
    static final Color SUCCESS_SOFT = Color.decode("#ECFDF5");

    static final Color WARNING = Color.decode("#EA580C");
    static final Color WARNING_HOVER = Color.decode("#C2410C");
    static final Color WARNING_SOFT = Color.decode("#FFF7ED");

    static final Color AI = Color.decode("#7C3AED");
    static final Color AI_HOVER = Color.decode("#6D28D9");
    static final Color AI_SOFT = Color.decode("#F5F3FF");

    static final Color DANGER = Color.decode("#DC2626");
    static final Color DANGER_HOVER = Color.decode("#B91C1C");
    static final Color DANGER_SOFT = Color.decode("#FEF2F2");

    static final Color TEAL = Color.decode("#0F766E");
    static final Color HERO_DARK = Color.decode("#0F172A");
    static final Color HERO_MID = Color.decode("#1E3A8A");

    private static final String FONT_FAMILY = resolveFontFamily();

    private static String resolveFontFamily() {
        String[] preferred = {"Segoe UI", "Inter", "Roboto", "Arial", "SansSerif"};
        var available = java.util.Set.of(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : preferred) {
            if (available.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    static Font font(int style, float size) {
        return new Font(FONT_FAMILY, style, Math.round(size));
    }

    static Font monoFont(int size) {
        return new Font(Font.MONOSPACED, Font.PLAIN, size);
    }

    static void applyGlobalDefaults() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        Font base = font(Font.PLAIN, 13);
        UIManager.put("Label.font", base);
        UIManager.put("Button.font", font(Font.BOLD, 13));
        UIManager.put("TextField.font", base);
        UIManager.put("PasswordField.font", base);
        UIManager.put("TextArea.font", base);
        UIManager.put("ComboBox.font", base);
        UIManager.put("List.font", base);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", font(Font.BOLD, 12));
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("Panel.background", BG);
        UIManager.put("ToolTip.background", HERO_DARK);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 9, 5, 9));
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", PRIMARY_SOFT);
        UIManager.put("ComboBox.selectionForeground", PRIMARY);
    }

    static void enableAA(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(r, g, bl);
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    // ---------- Vector Icon Set (zero missing emoji glyphs) ----------
    enum IconType {
        NONE, PIN, USERS, GROUP_PLUS, USER_PLUS, CHECK, LEAVE,
        GPS, GPS_OFF, MAP, SPARKLES, REFRESH, LOGOUT,
        EYE, EYE_OFF, PLUS, MINUS, TARGET, SHIELD, SEARCH
    }

    static class VectorIcon implements Icon {
        private final IconType type;
        private final int size;
        private final Color color;

        VectorIcon(IconType type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            if (type == IconType.NONE) return;
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            g.translate(x, y);
            double s = size / 24.0;
            g.scale(s, s);
            g.setColor(color);
            g.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case PIN -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 22);
                    p.curveTo(12, 22, 19, 15.4, 19, 10);
                    p.curveTo(19, 6.1, 15.9, 3, 12, 3);
                    p.curveTo(8.1, 3, 5, 6.1, 5, 10);
                    p.curveTo(5, 15.4, 12, 22, 12, 22);
                    p.closePath();
                    g.draw(p);
                    g.draw(new Ellipse2D.Double(9.2, 7.2, 5.6, 5.6));
                }
                case USERS -> {
                    g.draw(new Ellipse2D.Double(6, 4, 7, 7));
                    g.draw(new Arc2D.Double(2.5, 13.5, 14, 11, 20, 140, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(13.5, 5, 5, 5.5, -75, 155, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(15, 14, 7, 8, 15, 100, Arc2D.OPEN));
                }
                case GROUP_PLUS -> {
                    g.draw(new Ellipse2D.Double(4.5, 5, 6.5, 6.5));
                    g.draw(new Arc2D.Double(1.8, 14, 12, 10, 20, 140, Arc2D.OPEN));
                    g.draw(new Line2D.Double(18.5, 8.5, 18.5, 15.5));
                    g.draw(new Line2D.Double(15, 12, 22, 12));
                }
                case USER_PLUS -> {
                    g.draw(new Ellipse2D.Double(5, 4, 7, 7));
                    g.draw(new Arc2D.Double(2, 14, 13, 10, 20, 140, Arc2D.OPEN));
                    g.draw(new Line2D.Double(19, 8.5, 19, 15.5));
                    g.draw(new Line2D.Double(15.5, 12, 22.5, 12));
                }
                case CHECK -> {
                    g.draw(new Line2D.Double(4.5, 12.5, 9.5, 17.5));
                    g.draw(new Line2D.Double(9.5, 17.5, 19.5, 6.5));
                }
                case LEAVE, LOGOUT -> {
                    g.draw(new Line2D.Double(10, 4, 5, 4));
                    g.draw(new Line2D.Double(5, 4, 5, 20));
                    g.draw(new Line2D.Double(5, 20, 10, 20));
                    g.draw(new Line2D.Double(9.5, 12, 20, 12));
                    g.draw(new Line2D.Double(16, 8, 20, 12));
                    g.draw(new Line2D.Double(16, 16, 20, 12));
                }
                case GPS -> {
                    g.draw(new Ellipse2D.Double(5, 5, 14, 14));
                    g.fill(new Ellipse2D.Double(9.5, 9.5, 5, 5));
                    g.draw(new Line2D.Double(12, 2, 12, 5));
                    g.draw(new Line2D.Double(12, 19, 12, 22));
                    g.draw(new Line2D.Double(2, 12, 5, 12));
                    g.draw(new Line2D.Double(19, 12, 22, 12));
                }
                case GPS_OFF -> {
                    g.draw(new Ellipse2D.Double(5, 5, 14, 14));
                    g.draw(new Line2D.Double(4, 4, 20, 20));
                }
                case MAP -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(3, 6.5);
                    p.lineTo(9, 4);
                    p.lineTo(15, 6.5);
                    p.lineTo(21, 4);
                    p.lineTo(21, 17.5);
                    p.lineTo(15, 20);
                    p.lineTo(9, 17.5);
                    p.lineTo(3, 20);
                    p.closePath();
                    g.draw(p);
                    g.draw(new Line2D.Double(9, 4, 9, 17.5));
                    g.draw(new Line2D.Double(15, 6.5, 15, 20));
                }
                case SPARKLES -> {
                    Path2D star = new Path2D.Double();
                    star.moveTo(11, 2.5);
                    star.lineTo(13.2, 9);
                    star.lineTo(19.5, 11.2);
                    star.lineTo(13.2, 13.4);
                    star.lineTo(11, 20);
                    star.lineTo(8.8, 13.4);
                    star.lineTo(2.5, 11.2);
                    star.lineTo(8.8, 9);
                    star.closePath();
                    g.draw(star);
                    g.draw(new Line2D.Double(19.5, 3, 19.5, 6.5));
                    g.draw(new Line2D.Double(17.75, 4.75, 21.25, 4.75));
                }
                case REFRESH -> {
                    g.draw(new Arc2D.Double(4, 4, 16, 16, 35, 290, Arc2D.OPEN));
                    g.draw(new Line2D.Double(16.5, 3.5, 20, 7.5));
                    g.draw(new Line2D.Double(20, 7.5, 15.5, 8));
                }
                case EYE -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(2.5, 12);
                    p.curveTo(6, 5.5, 18, 5.5, 21.5, 12);
                    p.curveTo(18, 18.5, 6, 18.5, 2.5, 12);
                    p.closePath();
                    g.draw(p);
                    g.draw(new Ellipse2D.Double(9.2, 9.2, 5.6, 5.6));
                }
                case EYE_OFF -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(2.5, 12);
                    p.curveTo(6, 5.5, 18, 5.5, 21.5, 12);
                    p.curveTo(18, 18.5, 6, 18.5, 2.5, 12);
                    p.closePath();
                    g.draw(p);
                    g.draw(new Line2D.Double(4, 4, 20, 20));
                }
                case PLUS -> {
                    g.draw(new Line2D.Double(12, 5, 12, 19));
                    g.draw(new Line2D.Double(5, 12, 19, 12));
                }
                case MINUS -> g.draw(new Line2D.Double(5, 12, 19, 12));
                case TARGET -> {
                    g.draw(new Ellipse2D.Double(4, 4, 16, 16));
                    g.draw(new Ellipse2D.Double(8.5, 8.5, 7, 7));
                    g.fill(new Ellipse2D.Double(10.8, 10.8, 2.4, 2.4));
                }
                case SHIELD -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 2.5);
                    p.lineTo(19.5, 5.5);
                    p.lineTo(19.5, 11.5);
                    p.curveTo(19.5, 16.5, 16.2, 19.6, 12, 21.5);
                    p.curveTo(7.8, 19.6, 4.5, 16.5, 4.5, 11.5);
                    p.lineTo(4.5, 5.5);
                    p.closePath();
                    g.draw(p);
                    g.draw(new Line2D.Double(8.8, 12, 11.2, 14.4));
                    g.draw(new Line2D.Double(11.2, 14.4, 15.6, 9.6));
                }
                case SEARCH -> {
                    g.draw(new Ellipse2D.Double(4.5, 4.5, 11.5, 11.5));
                    g.draw(new Line2D.Double(14.5, 14.5, 20, 20));
                }
                case NONE -> {}
            }
            g.dispose();
        }
    }

    // ---------- Rounded Card Panel ----------
    static class RoundedPanel extends JPanel {
        private int radius = 14;
        private Color fill = SURFACE;
        private Color borderColor = BORDER;
        private boolean shadow = false;

        RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        RoundedPanel(int radius, Color fill, Color borderColor, boolean shadow) {
            this.radius = radius;
            this.fill = fill;
            this.borderColor = borderColor;
            this.shadow = shadow;
            setOpaque(false);
        }

        void setFill(Color fill) {
            this.fill = fill;
            repaint();
        }

        void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            int pad = shadow ? 6 : 0;
            int w = getWidth() - pad * 2;
            int h = getHeight() - pad * 2;
            if (shadow) {
                for (int i = 0; i < 4; i++) {
                    g.setColor(new Color(15, 23, 42, 7 + i * 3));
                    g.fill(new RoundRectangle2D.Double(pad - (3 - i), pad - (2 - i) + 2,
                            w + (3 - i) * 2, h + (3 - i) * 2, radius + (3 - i), radius + (3 - i)));
                }
            }
            if (fill != null) {
                g.setColor(fill);
                g.fill(new RoundRectangle2D.Double(pad, pad, w - 1, h - 1, radius, radius));
            }
            if (borderColor != null) {
                g.setColor(borderColor);
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Double(pad + 0.5, pad + 0.5, w - 1, h - 1, radius, radius));
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    // ---------- Modern Styled Button ----------
    enum ButtonVariant { SOLID, SOFT, OUTLINE, GHOST }

    static class StyledButton extends JButton {
        private final Color accent;
        private final Color hoverAccent;
        private final ButtonVariant variant;
        private final int radius;
        private final IconType iconType;
        private boolean hovered = false;
        private boolean pressed = false;

        StyledButton(String text, Color accent, ButtonVariant variant, IconType iconType, int radius) {
            super(text);
            this.accent = accent;
            this.hoverAccent = mix(accent, Color.BLACK, 0.14f);
            this.variant = variant;
            this.radius = radius;
            this.iconType = iconType;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(font(Font.BOLD, 13));
            setIconTextGap(8);
            setMargin(new Insets(9, 14, 9, 14));
            setHorizontalAlignment(SwingConstants.CENTER);
            updateIconAndFg();
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        private void updateIconAndFg() {
            Color fg;
            if (!isEnabled()) {
                fg = TEXT_MUTED;
            } else if (variant == ButtonVariant.SOLID) {
                fg = Color.WHITE;
            } else {
                fg = accent;
            }
            setForeground(fg);
            if (iconType != IconType.NONE) {
                setIcon(new VectorIcon(iconType, 16, fg));
            }
        }

        @Override
        public void setEnabled(boolean b) {
            super.setEnabled(b);
            updateIconAndFg();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            int w = getWidth();
            int h = getHeight();
            Shape r = new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, radius, radius);
            if (!isEnabled()) {
                g.setColor(variant == ButtonVariant.GHOST ? alpha(BG, 0) : Color.decode("#F1F5F9"));
                g.fill(r);
                if (variant == ButtonVariant.OUTLINE) {
                    g.setColor(BORDER);
                    g.draw(r);
                }
            } else {
                switch (variant) {
                    case SOLID -> {
                        Color bg = pressed ? mix(accent, Color.BLACK, 0.22f) : (hovered ? hoverAccent : accent);
                        g.setColor(bg);
                        g.fill(r);
                    }
                    case SOFT -> {
                        Color base = mix(accent, Color.WHITE, 0.89f);
                        Color bg = pressed ? mix(accent, Color.WHITE, 0.78f) : (hovered ? mix(accent, Color.WHITE, 0.82f) : base);
                        g.setColor(bg);
                        g.fill(r);
                    }
                    case OUTLINE -> {
                        Color bg = pressed ? mix(accent, Color.WHITE, 0.86f)
                                : (hovered ? mix(accent, Color.WHITE, 0.93f) : SURFACE);
                        g.setColor(bg);
                        g.fill(r);
                        g.setColor(hovered ? accent : mix(accent, BORDER_STRONG, 0.65f));
                        g.setStroke(new BasicStroke(1.2f));
                        g.draw(r);
                    }
                    case GHOST -> {
                        if (hovered || pressed) {
                            g.setColor(pressed ? mix(accent, Color.WHITE, 0.84f) : mix(accent, Color.WHITE, 0.92f));
                            g.fill(r);
                        }
                    }
                }
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static StyledButton solidButton(String text, Color color, IconType icon) {
        return new StyledButton(text, color, ButtonVariant.SOLID, icon, 10);
    }

    static StyledButton softButton(String text, Color color, IconType icon) {
        return new StyledButton(text, color, ButtonVariant.SOFT, icon, 10);
    }

    static StyledButton outlineButton(String text, Color color, IconType icon) {
        return new StyledButton(text, color, ButtonVariant.OUTLINE, icon, 10);
    }

    // ---------- Styled Text Field ----------
    static class StyledTextField extends JTextField {
        private final String placeholder;
        private boolean focused = false;

        StyledTextField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(font(Font.PLAIN, 13.5f));
            setForeground(TEXT);
            setCaretColor(PRIMARY);
            setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            Shape r = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            g.setColor(focused ? SURFACE : SURFACE_ALT);
            g.fill(r);
            g.setColor(focused ? PRIMARY : BORDER_STRONG);
            g.setStroke(new BasicStroke(focused ? 1.6f : 1.0f));
            g.draw(r);
            if (focused) {
                g.setColor(alpha(PRIMARY, 35));
                g.setStroke(new BasicStroke(3f));
                g.draw(new RoundRectangle2D.Double(1.5, 1.5, getWidth() - 3, getHeight() - 3, 10, 10));
            }
            g.dispose();
            super.paintComponent(g0);
            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g0.create();
                enableAA(g2);
                g2.setColor(TEXT_MUTED);
                g2.setFont(getFont());
                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(placeholder, in.left, y);
                g2.dispose();
            }
        }
    }

    // ---------- Styled Password Field with Show/Hide Toggle ----------
    static class StyledPasswordWrapper extends JPanel {
        final JPasswordField field;
        private boolean revealed = false;
        private boolean focused = false;
        private final JButton toggle;

        StyledPasswordWrapper(String placeholder) {
            setLayout(new BorderLayout(0, 0));
            setOpaque(false);
            field = new JPasswordField() {
                @Override
                protected void paintComponent(Graphics g0) {
                    super.paintComponent(g0);
                    if (getPassword().length == 0 && placeholder != null && !placeholder.isEmpty()) {
                        Graphics2D g = (Graphics2D) g0.create();
                        enableAA(g);
                        g.setColor(TEXT_MUTED);
                        g.setFont(getFont());
                        Insets in = getInsets();
                        FontMetrics fm = g.getFontMetrics();
                        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                        g.drawString(placeholder, in.left, y);
                        g.dispose();
                    }
                }
            };
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 4));
            field.setFont(font(Font.PLAIN, 13.5f));
            field.setForeground(TEXT);
            field.setCaretColor(PRIMARY);
            field.setEchoChar('\u2022');
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });

            toggle = new JButton(new VectorIcon(IconType.EYE, 16, TEXT_MUTED));
            toggle.setOpaque(false);
            toggle.setContentAreaFilled(false);
            toggle.setBorderPainted(false);
            toggle.setFocusPainted(false);
            toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            toggle.setToolTipText("Hiện / ẩn mật khẩu");
            toggle.setPreferredSize(new Dimension(40, 38));
            toggle.addActionListener(e -> {
                revealed = !revealed;
                field.setEchoChar(revealed ? (char) 0 : '\u2022');
                toggle.setIcon(new VectorIcon(revealed ? IconType.EYE_OFF : IconType.EYE, 16,
                        revealed ? PRIMARY : TEXT_MUTED));
            });

            add(field, BorderLayout.CENTER);
            add(toggle, BorderLayout.EAST);
        }

        char[] getPassword() { return field.getPassword(); }
        void setText(String s) { field.setText(s); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            Shape r = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            g.setColor(focused ? SURFACE : SURFACE_ALT);
            g.fill(r);
            g.setColor(focused ? PRIMARY : BORDER_STRONG);
            g.setStroke(new BasicStroke(focused ? 1.6f : 1.0f));
            g.draw(r);
            if (focused) {
                g.setColor(alpha(PRIMARY, 35));
                g.setStroke(new BasicStroke(3f));
                g.draw(new RoundRectangle2D.Double(1.5, 1.5, getWidth() - 3, getHeight() - 3, 10, 10));
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    // ---------- Status Badge Pill ----------
    static class BadgeLabel extends JLabel {
        private Color bg;
        private Color fg;
        private Color dot;

        BadgeLabel(String text, Color bg, Color fg, Color dot) {
            super(text);
            this.bg = bg;
            this.fg = fg;
            this.dot = dot;
            setFont(font(Font.BOLD, 11.5f));
            setOpaque(false);
            setForeground(fg);
            setBorder(BorderFactory.createEmptyBorder(4, dot == null ? 10 : 20, 4, 10));
        }

        void update(String text, Color bg, Color fg, Color dot) {
            setText(text);
            this.bg = bg;
            this.fg = fg;
            this.dot = dot;
            setForeground(fg);
            setBorder(BorderFactory.createEmptyBorder(4, dot == null ? 10 : 20, 4, 10));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            g.setColor(bg);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            if (dot != null) {
                g.setColor(dot);
                int ds = 7;
                g.fill(new Ellipse2D.Double(9, (getHeight() - ds) / 2.0, ds, ds));
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    // ---------- Circular Avatar ----------
    static class AvatarCircle extends JComponent {
        private String initials;
        private Color bg;
        private final int size;

        AvatarCircle(String initials, Color bg, int size) {
            this.initials = initials;
            this.bg = bg;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        void setUser(String name, Color bg) {
            this.initials = initials(name);
            this.bg = bg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            g.setColor(bg);
            g.fill(new Ellipse2D.Double(0, 0, size, size));
            g.setColor(Color.WHITE);
            g.setFont(font(Font.BOLD, Math.max(10, size * 0.38f)));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(initials);
            int th = fm.getAscent() - fm.getDescent();
            g.drawString(initials, (size - tw) / 2, (size + th) / 2);
            g.dispose();
        }
    }

    // ---------- Minimal Brand Logo Mark ----------
    static class LogoMark extends JComponent {
        private final int size;
        private final boolean darkBackground;

        LogoMark(int size, boolean darkBackground) {
            this.size = size;
            this.darkBackground = darkBackground;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            GradientPaint gp = darkBackground
                    ? new GradientPaint(0, 0, Color.decode("#38BDF8"), size, size, Color.decode("#6366F1"))
                    : new GradientPaint(0, 0, PRIMARY, size, size, AI);
            g.setPaint(gp);
            g.fill(new RoundRectangle2D.Double(0, 0, size, size, size * 0.28, size * 0.28));

            double s = size / 32.0;
            g.scale(s, s);
            g.setColor(Color.WHITE);
            Path2D pin = new Path2D.Double();
            pin.moveTo(16, 25.5);
            pin.curveTo(16, 25.5, 23.2, 18.8, 23.2, 13.4);
            pin.curveTo(23.2, 9.4, 20, 6.2, 16, 6.2);
            pin.curveTo(12, 6.2, 8.8, 9.4, 8.8, 13.4);
            pin.curveTo(8.8, 18.8, 16, 25.5, 16, 25.5);
            pin.closePath();
            g.fill(pin);

            g.setColor(darkBackground ? Color.decode("#1E3A8A") : PRIMARY);
            g.fill(new Ellipse2D.Double(12.8, 10.2, 6.4, 6.4));
            g.dispose();
        }
    }

    // ---------- Modern Thin ScrollBar ----------
    static void styleScrollPane(JScrollPane sp) {
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(SURFACE);
        sp.setBackground(SURFACE);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 8));
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new SlimScrollBarUI());
        sp.getVerticalScrollBar().setUnitIncrement(14);
    }

    private static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = Color.decode("#CBD5E1");
            trackColor = SURFACE;
        }
        @Override protected JButton createDecreaseButton(int o) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int o) { return zeroButton(); }
        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }
        @Override
        protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g = (Graphics2D) g0.create();
            enableAA(g);
            g.setColor(isDragging ? TEXT_MUTED : thumbColor);
            g.fill(new RoundRectangle2D.Double(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 6, 6));
            g.dispose();
        }
        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    // ---------- Sleek Modal Input Dialogs ----------
    static JDialog createDialog(Component parent, String title, int width, int height) {
        Window win = parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(win, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setSize(width, height);
        d.setLocationRelativeTo(win);
        d.setResizable(false);
        d.getContentPane().setBackground(SURFACE);
        return d;
    }

    static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 12.5f));
        l.setForeground(TEXT_SECONDARY);
        return l;
    }

    static JLabel sectionHeader(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 10.5f));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    static class InlineBanner extends RoundedPanel {
        private final JLabel label = new JLabel();

        InlineBanner() {
            super(10, DANGER_SOFT, alpha(DANGER, 60), false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
            label.setFont(font(Font.PLAIN, 12.5f));
            label.setForeground(DANGER);
            add(label, BorderLayout.CENTER);
            setVisible(false);
        }

        void showError(String msg) {
            setFill(DANGER_SOFT);
            setBorderColor(alpha(DANGER, 70));
            label.setForeground(DANGER);
            label.setText("<html><body style='width:290px'>" + escapeHtml(msg) + "</body></html>");
            setVisible(true);
            revalidate();
            repaint();
        }

        void showSuccess(String msg) {
            setFill(SUCCESS_SOFT);
            setBorderColor(alpha(SUCCESS, 70));
            label.setForeground(SUCCESS_HOVER);
            label.setText("<html><body style='width:290px'>" + escapeHtml(msg) + "</body></html>");
            setVisible(true);
            revalidate();
            repaint();
        }

        void clear() {
            setVisible(false);
            label.setText("");
        }

        private static String escapeHtml(String s) {
            if (s == null) return "";
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }

    static String showTextDialog(Component parent, String title, String subtitle, String fieldTitle,
                                 String placeholder, String okText, Color okColor, String[] quickChips) {
        final String[] result = {null};
        JDialog d = createDialog(parent, title, 420, quickChips != null ? 290 : 230);
        JPanel content = new JPanel();
        content.setOpaque(true);
        content.setBackground(SURFACE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel h = new JLabel(title);
        h.setFont(font(Font.BOLD, 17));
        h.setForeground(TEXT);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel(subtitle);
        sub.setFont(font(Font.PLAIN, 12.5f));
        sub.setForeground(TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel fl = fieldLabel(fieldTitle);
        fl.setAlignmentX(Component.LEFT_ALIGNMENT);

        StyledTextField input = new StyledTextField(placeholder);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(h);
        content.add(Box.createVerticalStrut(3));
        content.add(sub);
        content.add(Box.createVerticalStrut(14));
        content.add(fl);
        content.add(Box.createVerticalStrut(6));
        content.add(input);

        if (quickChips != null && quickChips.length > 0) {
            content.add(Box.createVerticalStrut(10));
            JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            chips.setOpaque(false);
            chips.setAlignmentX(Component.LEFT_ALIGNMENT);
            chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            for (String chip : quickChips) {
                StyledButton cb = new StyledButton(chip, TEXT_SECONDARY, ButtonVariant.SOFT, IconType.NONE, 14);
                cb.setFont(font(Font.PLAIN, 11.5f));
                cb.setMargin(new Insets(4, 10, 4, 10));
                cb.addActionListener(e -> input.setText(chip));
                chips.add(cb);
            }
            content.add(chips);
        }

        content.add(Box.createVerticalGlue());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        StyledButton cancel = outlineButton("Hủy", TEXT_SECONDARY, IconType.NONE);
        cancel.addActionListener(e -> d.dispose());
        StyledButton ok = solidButton(okText, okColor, IconType.NONE);
        Runnable submit = () -> {
            String val = input.getText().trim();
            if (val.isEmpty()) {
                input.requestFocus();
                return;
            }
            result[0] = val;
            d.dispose();
        };
        ok.addActionListener(e -> submit.run());
        input.addActionListener(e -> submit.run());
        footer.add(cancel);
        footer.add(ok);
        content.add(footer);

        d.setContentPane(content);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        SwingUtilities.invokeLater(input::requestFocusInWindow);
        d.setVisible(true);
        return result[0];
    }

    record LocationChoice(String placeName, double lat, double lon, boolean pickOnMap) {
        static LocationChoice pick() { return new LocationChoice(null, 0, 0, true); }
        static LocationChoice of(String name, double lat, double lon) { return new LocationChoice(name, lat, lon, false); }
    }

    private record PlaceOption(String title, String address, double lat, double lon) {}

    static LocationChoice showLocationDialog(Component parent, String currentPlaceName, double biasLat, double biasLon) {
        final LocationChoice[] result = {null};
        final PlaceOption[] selected = {null};
        JDialog d = createDialog(parent, "Cập nhật vị trí", 528, 502);
        JPanel content = new JPanel();
        content.setOpaque(true);
        content.setBackground(SURFACE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel h = new JLabel("Cập nhật & chia sẻ vị trí");
        h.setFont(font(Font.BOLD, 18));
        h.setForeground(TEXT);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Tìm theo tên địa điểm / địa chỉ hoặc chọn trực tiếp trên bản đồ.");
        sub.setFont(font(Font.PLAIN, 12.5f));
        sub.setForeground(TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        JLabel lbl = fieldLabel("Tên địa điểm hoặc địa chỉ");
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        StyledTextField queryField = new StyledTextField("Ví dụ: Bến Ninh Kiều, Cần Thơ");
        if (currentPlaceName != null && !currentPlaceName.isBlank()) {
            queryField.setText(currentPlaceName);
        }
        StyledButton searchBtn = solidButton("Tìm kiếm", PRIMARY, IconType.SEARCH);
        searchBtn.setPreferredSize(new Dimension(122, 42));
        searchRow.add(queryField, BorderLayout.CENTER);
        searchRow.add(searchBtn, BorderLayout.EAST);

        // Quick preset place chips
        JPanel presets = new JPanel();
        presets.setLayout(new BoxLayout(presets, BoxLayout.X_AXIS));
        presets.setOpaque(false);
        presets.setAlignmentX(Component.LEFT_ALIGNMENT);
        presets.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        PlaceOption[] quickPlaces = {
                new PlaceOption("Bến Ninh Kiều", "Ninh Kiều, Cần Thơ", 10.0342, 105.7876),
                new PlaceOption("Chợ Bến Thành", "Quận 1, TP. Hồ Chí Minh", 10.7725, 106.6980),
                new PlaceOption("Hồ Gươm", "Hoàn Kiếm, Hà Nội", 21.0285, 105.8542),
                new PlaceOption("Cầu Rồng", "Hải Châu, Đà Nẵng", 16.0611, 108.2275)
        };

        DefaultListModel<PlaceOption> listModel = new DefaultListModel<>();
        JList<PlaceOption> resultsList = new JList<>(listModel);
        resultsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsList.setOpaque(false);
        resultsList.setFixedCellHeight(56);
        resultsList.setCellRenderer((list, val, index, isSel, focus) -> {
            RoundedPanel row = new RoundedPanel(10,
                    isSel ? PRIMARY_SOFT : SURFACE,
                    isSel ? PRIMARY : BORDER, false);
            row.setLayout(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));

            JLabel pin = new JLabel(new VectorIcon(IconType.PIN, 16, isSel ? PRIMARY : TEXT_MUTED));
            JPanel txt = new JPanel(new GridLayout(2, 1, 0, 1));
            txt.setOpaque(false);
            JLabel t = new JLabel(val.title());
            t.setFont(font(Font.BOLD, 12.5f));
            t.setForeground(isSel ? PRIMARY : TEXT);
            String addrText = (val.address() != null && !val.address().isBlank())
                    ? val.address()
                    : String.format(java.util.Locale.ROOT, "%.4f, %.4f", val.lat(), val.lon());
            JLabel a = new JLabel(addrText);
            a.setFont(font(Font.PLAIN, 11.5f));
            a.setForeground(TEXT_SECONDARY);
            txt.add(t);
            txt.add(a);

            row.add(pin, BorderLayout.WEST);
            row.add(txt, BorderLayout.CENTER);
            if (isSel) {
                row.add(new JLabel(new VectorIcon(IconType.CHECK, 15, PRIMARY)), BorderLayout.EAST);
            }

            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
            wrap.add(row, BorderLayout.CENTER);
            return wrap;
        });

        JScrollPane scroll = new JScrollPane(resultsList);
        styleScrollPane(scroll);
        scroll.getViewport().setBackground(SURFACE_ALT);

        JLabel emptyHint = new JLabel("<html><center>Nhập tên địa điểm rồi nhấn <b>Tìm kiếm</b><br/>hoặc chọn nhanh gợi ý bên trên.</center></html>",
                SwingConstants.CENTER);
        emptyHint.setFont(font(Font.PLAIN, 12));
        emptyHint.setForeground(TEXT_MUTED);

        CardLayout listCards = new CardLayout();
        RoundedPanel listContainer = new RoundedPanel(12, SURFACE_ALT, BORDER, false);
        listContainer.setLayout(listCards);
        listContainer.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        listContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        listContainer.setPreferredSize(new Dimension(450, 175));
        listContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 185));
        listContainer.add(emptyHint, "empty");
        listContainer.add(scroll, "list");

        InlineBanner statusBanner = new InlineBanner();
        statusBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        StyledButton okBtn = solidButton("Lưu & chia sẻ", SUCCESS, IconType.GPS);
        okBtn.setEnabled(false);

        java.util.function.Consumer<PlaceOption> applySelection = opt -> {
            selected[0] = opt;
            if (opt != null) {
                okBtn.setEnabled(true);
                statusBanner.showSuccess("Đã chọn: " + opt.title()
                        + String.format(java.util.Locale.ROOT, " (%.4f, %.4f)", opt.lat(), opt.lon()));
            } else {
                okBtn.setEnabled(false);
                statusBanner.clear();
            }
        };

        resultsList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && resultsList.getSelectedValue() != null) {
                applySelection.accept(resultsList.getSelectedValue());
            }
        });

        for (int i = 0; i < quickPlaces.length; i++) {
            PlaceOption qp = quickPlaces[i];
            StyledButton cb = new StyledButton(qp.title(), PRIMARY, ButtonVariant.SOFT, IconType.NONE, 14);
            cb.setFont(font(Font.BOLD, 11.5f));
            cb.setMargin(new Insets(4, 11, 4, 11));
            cb.addActionListener(e -> {
                queryField.setText(qp.title());
                listModel.clear();
                listModel.addElement(qp);
                listCards.show(listContainer, "list");
                resultsList.setSelectedIndex(0);
                applySelection.accept(qp);
            });
            presets.add(cb);
            if (i < quickPlaces.length - 1) presets.add(Box.createHorizontalStrut(6));
        }
        presets.add(Box.createHorizontalGlue());

        Runnable doSearch = () -> {
            String q = queryField.getText().trim();
            if (q.isEmpty()) {
                statusBanner.showError("Vui lòng nhập tên địa điểm hoặc địa chỉ cần tìm.");
                queryField.requestFocusInWindow();
                return;
            }
            String key = Main.cfg.getProperty("here.key", "");
            if (key.isBlank()) {
                statusBanner.showError("Chưa cấu hình here.key trong config.properties. Hãy dùng gợi ý nhanh hoặc nút \"Chọn trên bản đồ\".");
                return;
            }
            searchBtn.setEnabled(false);
            searchBtn.setText("Đang tìm...");
            statusBanner.clear();

            new SwingWorker<java.util.List<PlaceOption>, Void>() {
                @Override
                protected java.util.List<PlaceOption> doInBackground() throws Exception {
                    String encoded = ApiClient.enc(q);
                    String discoverUrl = "https://discover.search.hereapi.com/v1/discover?at="
                            + biasLat + "," + biasLon + "&q=" + encoded + "&limit=5&lang=vi&apiKey=" + ApiClient.enc(key);
                    var items = parseHerePlaces(ApiClient.get(discoverUrl));
                    if (items.isEmpty()) {
                        String geocodeUrl = "https://geocode.search.hereapi.com/v1/geocode?q="
                                + encoded + "&limit=5&lang=vi&apiKey=" + ApiClient.enc(key);
                        items = parseHerePlaces(ApiClient.get(geocodeUrl));
                    }
                    return items;
                }

                @Override
                protected void done() {
                    searchBtn.setEnabled(true);
                    searchBtn.setText("Tìm kiếm");
                    try {
                        var found = get();
                        listModel.clear();
                        if (found.isEmpty()) {
                            listCards.show(listContainer, "empty");
                            emptyHint.setText("<html><center>Không tìm thấy địa điểm phù hợp cho <b>" + q + "</b>.<br/>Thử từ khóa khác hoặc chọn trên bản đồ.</center></html>");
                            applySelection.accept(null);
                            return;
                        }
                        for (PlaceOption opt : found) listModel.addElement(opt);
                        listCards.show(listContainer, "list");
                        resultsList.setSelectedIndex(0);
                        applySelection.accept(found.get(0));
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        statusBanner.showError("Lỗi tìm kiếm địa điểm: " + cause.getMessage());
                    }
                }
            }.execute();
        };

        searchBtn.addActionListener(e -> doSearch.run());
        queryField.addActionListener(e -> doSearch.run());

        // Footer: left = Pick on Map button, right = Cancel + Save
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        StyledButton pickMapBtn = outlineButton("Chọn trên bản đồ", PRIMARY, IconType.MAP);
        pickMapBtn.addActionListener(e -> {
            result[0] = LocationChoice.pick();
            d.dispose();
        });

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setOpaque(false);
        StyledButton cancelBtn = outlineButton("Hủy", TEXT_SECONDARY, IconType.NONE);
        cancelBtn.addActionListener(e -> d.dispose());
        okBtn.addActionListener(e -> {
            if (selected[0] == null) {
                doSearch.run();
                return;
            }
            PlaceOption o = selected[0];
            result[0] = LocationChoice.of(o.title(), o.lat(), o.lon());
            d.dispose();
        });
        rightBtns.add(cancelBtn);
        rightBtns.add(okBtn);

        footer.add(pickMapBtn, BorderLayout.WEST);
        footer.add(rightBtns, BorderLayout.EAST);

        content.add(h);
        content.add(Box.createVerticalStrut(3));
        content.add(sub);
        content.add(Box.createVerticalStrut(14));
        content.add(lbl);
        content.add(Box.createVerticalStrut(6));
        content.add(searchRow);
        content.add(Box.createVerticalStrut(8));
        content.add(presets);
        content.add(Box.createVerticalStrut(10));
        content.add(listContainer);
        content.add(Box.createVerticalStrut(10));
        content.add(statusBanner);
        content.add(Box.createVerticalGlue());
        content.add(Box.createVerticalStrut(10));
        content.add(footer);

        d.setContentPane(content);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        SwingUtilities.invokeLater(queryField::requestFocusInWindow);
        d.setVisible(true);
        return result[0];
    }

    private static java.util.List<PlaceOption> parseHerePlaces(String json) {
        var list = new java.util.ArrayList<PlaceOption>();
        var obj = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        if (!obj.has("items")) return list;
        for (var el : obj.getAsJsonArray("items")) {
            var item = el.getAsJsonObject();
            if (!item.has("position")) continue;
            var pos = item.getAsJsonObject("position");
            String title = item.has("title") ? item.get("title").getAsString() : "Địa điểm";
            String addr = "";
            if (item.has("address") && item.getAsJsonObject("address").has("label")) {
                addr = item.getAsJsonObject("address").get("label").getAsString();
            }
            list.add(new PlaceOption(title, addr, pos.get("lat").getAsDouble(), pos.get("lng").getAsDouble()));
        }
        return list;
    }
}
