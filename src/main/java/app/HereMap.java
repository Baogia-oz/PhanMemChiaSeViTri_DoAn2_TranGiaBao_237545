package app;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.net.*;
import java.net.http.*;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Native Swing raster map with pan, zoom, floating controls, and vector markers. */
final class HereMap extends JPanel {
    private double lat = 10.045, lon = 105.746;
    private int zoom = 13;
    private java.util.List<Main.Person> members = java.util.List.of();
    private Main.Place meeting;
    private Point lastDrag;
    private Point pressPoint;
    private boolean dragging = false;

    // Interactive location picker state
    private boolean pickMode = false;
    private Double pickedLat = null;
    private Double pickedLon = null;
    private String pickedName = null;
    private boolean reverseGeocoding = false;
    private PickListener pickListener;

    interface PickListener {
        void onConfirmed(double lat, double lon, String placeName);
        void onCancelled();
    }

    private final Map<String, BufferedImage> tiles = new LinkedHashMap<>(64, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> e) {
            return size() > 128;
        }
    };
    private final Set<String> pending = new HashSet<>(), failed = new HashSet<>();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();

    private final UITheme.StyledButton zoomInBtn;
    private final UITheme.StyledButton zoomOutBtn;
    private final UITheme.StyledButton centerBtn;
    private final UITheme.RoundedPanel pickBanner;
    private final JLabel pickInfoLabel;
    private final UITheme.StyledButton pickConfirmBtn;
    private final UITheme.StyledButton pickCancelBtn;

    HereMap() {
        setLayout(null);
        setPreferredSize(new Dimension(560, 400));
        setBackground(Color.decode("#E8EEF5"));
        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

        zoomInBtn = makeMapControl(UITheme.IconType.PLUS, "Phóng to");
        zoomOutBtn = makeMapControl(UITheme.IconType.MINUS, "Thu nhỏ");
        centerBtn = makeMapControl(UITheme.IconType.TARGET, "Căn giữa tất cả vị trí");

        zoomInBtn.addActionListener(e -> setZoom(zoom + 1));
        zoomOutBtn.addActionListener(e -> setZoom(zoom - 1));
        centerBtn.addActionListener(e -> fitAll());

        // Floating pick-mode banner
        pickBanner = new UITheme.RoundedPanel(14, UITheme.alpha(UITheme.SURFACE, 248), UITheme.PRIMARY, true);
        pickBanner.setLayout(new BorderLayout(10, 0));
        pickBanner.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 12));
        pickBanner.setVisible(false);

        JPanel pickTextWrap = new JPanel(new GridLayout(2, 1, 0, 1));
        pickTextWrap.setOpaque(false);
        JLabel pickTitle = new JLabel("Chế độ chọn vị trí trên bản đồ");
        pickTitle.setFont(UITheme.font(Font.BOLD, 12.5f));
        pickTitle.setForeground(UITheme.PRIMARY);
        pickInfoLabel = new JLabel("Nhấp vào một điểm bất kỳ để ghim vị trí của bạn");
        pickInfoLabel.setFont(UITheme.font(Font.PLAIN, 11.5f));
        pickInfoLabel.setForeground(UITheme.TEXT_SECONDARY);
        pickTextWrap.add(pickTitle);
        pickTextWrap.add(pickInfoLabel);

        JPanel pickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pickActions.setOpaque(false);
        pickCancelBtn = UITheme.outlineButton("Hủy", UITheme.TEXT_SECONDARY, UITheme.IconType.NONE);
        pickCancelBtn.setMargin(new Insets(6, 12, 6, 12));
        pickCancelBtn.setFont(UITheme.font(Font.BOLD, 12));
        pickConfirmBtn = UITheme.solidButton("Xác nhận", UITheme.SUCCESS, UITheme.IconType.CHECK);
        pickConfirmBtn.setMargin(new Insets(6, 12, 6, 12));
        pickConfirmBtn.setFont(UITheme.font(Font.BOLD, 12));
        pickConfirmBtn.setEnabled(false);

        pickCancelBtn.addActionListener(e -> {
            PickListener l = pickListener;
            stopPickMode();
            if (l != null) l.onCancelled();
        });
        pickConfirmBtn.addActionListener(e -> {
            if (pickedLat == null || pickedLon == null) return;
            double a = pickedLat, b = pickedLon;
            String n = pickedName;
            PickListener l = pickListener;
            stopPickMode();
            if (l != null) l.onConfirmed(a, b, n);
        });
        pickActions.add(pickCancelBtn);
        pickActions.add(pickConfirmBtn);

        pickBanner.add(new JLabel(new UITheme.VectorIcon(UITheme.IconType.PIN, 20, UITheme.PRIMARY)), BorderLayout.WEST);
        pickBanner.add(pickTextWrap, BorderLayout.CENTER);
        pickBanner.add(pickActions, BorderLayout.EAST);

        add(pickBanner);
        add(zoomInBtn);
        add(zoomOutBtn);
        add(centerBtn);

        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { layoutOverlay(); }
        });

        addMouseWheelListener(e -> setZoom(zoom - e.getWheelRotation()));

        // Escape cancels pick mode
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancelPick");
        getActionMap().put("cancelPick", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (pickMode) {
                    PickListener l = pickListener;
                    stopPickMode();
                    if (l != null) l.onCancelled();
                }
            }
        });

        MouseAdapter drag = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    pressPoint = e.getPoint();
                    lastDrag = e.getPoint();
                    dragging = true;
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                boolean wasClick = pressPoint != null && e.getPoint().distance(pressPoint) < 5;
                dragging = false;
                lastDrag = null;
                pressPoint = null;
                if (pickMode && wasClick && SwingUtilities.isLeftMouseButton(e)) {
                    handleMapPick(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging || lastDrag == null) return;
                int dx = e.getX() - lastDrag.x;
                int dy = e.getY() - lastDrag.y;
                lastDrag = e.getPoint();
                double worldSize = 256L << zoom;
                double newX = x(lon) - dx;
                double newY = y(lat) - dy;
                lon = ((newX / worldSize) * 360.0 - 180.0);
                if (lon < -180) lon += 360;
                if (lon > 180) lon -= 360;
                double n = Math.PI - 2.0 * Math.PI * (newY / worldSize);
                lat = Math.toDegrees(Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
                lat = Math.max(-85.0, Math.min(85.0, lat));
                repaint();
            }
        };
        addMouseListener(drag);
        addMouseMotionListener(drag);
    }

    private void handleMapPick(int sx, int sy) {
        double worldSize = 256L << zoom;
        double left = x(lon) - getWidth() / 2.0;
        double top = y(lat) - getHeight() / 2.0;
        double wx = left + sx;
        double wy = top + sy;

        double pLon = (wx / worldSize) * 360.0 - 180.0;
        while (pLon < -180) pLon += 360;
        while (pLon > 180) pLon -= 360;
        double n = Math.PI - 2.0 * Math.PI * (wy / worldSize);
        double pLat = Math.toDegrees(Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
        pLat = Math.max(-85.0, Math.min(85.0, pLat));

        pickedLat = pLat;
        pickedLon = pLon;
        pickedName = null;
        pickConfirmBtn.setEnabled(true);
        String key = Main.cfg.getProperty("here.key", "");
        if (key.isBlank()) {
            pickInfoLabel.setText(String.format(Locale.ROOT, "Đã ghim: %.4f, %.4f", pLat, pLon));
            repaint();
            return;
        }
        pickInfoLabel.setText(String.format(Locale.ROOT, "Đang tìm tên địa điểm... (%.4f, %.4f)", pLat, pLon));
        reverseGeocoding = true;
        final double fLat = pLat, fLon = pLon;
        repaint();

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                String url = "https://revgeocode.search.hereapi.com/v1/revgeocode?at="
                        + fLat + "," + fLon + "&lang=vi&limit=1&apiKey=" + ApiClient.enc(key);
                var obj = com.google.gson.JsonParser.parseString(ApiClient.get(url)).getAsJsonObject();
                if (obj.has("items") && !obj.getAsJsonArray("items").isEmpty()) {
                    var item = obj.getAsJsonArray("items").get(0).getAsJsonObject();
                    if (item.has("title")) return item.get("title").getAsString();
                    if (item.has("address") && item.getAsJsonObject("address").has("label")) {
                        return item.getAsJsonObject("address").get("label").getAsString();
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                if (!pickMode || pickedLat == null || Math.abs(pickedLat - fLat) > 1e-7 || Math.abs(pickedLon - fLon) > 1e-7) {
                    return;
                }
                reverseGeocoding = false;
                try {
                    String found = get();
                    if (found != null && !found.isBlank()) {
                        pickedName = found;
                        String shortName = found.length() > 42 ? found.substring(0, 41) + "…" : found;
                        pickInfoLabel.setText(shortName);
                        pickInfoLabel.setToolTipText(found);
                    } else {
                        pickInfoLabel.setText(String.format(Locale.ROOT, "Đã ghim: %.4f, %.4f", fLat, fLon));
                    }
                } catch (Exception ex) {
                    pickInfoLabel.setText(String.format(Locale.ROOT, "Đã ghim: %.4f, %.4f", fLat, fLon));
                }
                repaint();
            }
        }.execute();
    }

    void startPickMode(PickListener listener) {
        this.pickMode = true;
        this.pickListener = listener;
        this.pickedLat = null;
        this.pickedLon = null;
        this.pickedName = null;
        this.reverseGeocoding = false;
        pickConfirmBtn.setEnabled(false);
        pickInfoLabel.setText("Nhấp vào một điểm bất kỳ để ghim vị trí của bạn");
        pickInfoLabel.setToolTipText(null);
        pickBanner.setVisible(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        layoutOverlay();
        repaint();
    }

    void setPreviewPin(double pLat, double pLon, String pName) {
        this.pickedLat = pLat;
        this.pickedLon = pLon;
        this.pickedName = pName;
        this.pickConfirmBtn.setEnabled(true);
        this.pickInfoLabel.setText(pName != null && !pName.isBlank()
                ? pName
                : String.format(Locale.ROOT, "Đã ghim: %.4f, %.4f", pLat, pLon));
        center(pLat, pLon);
        repaint();
    }

    void stopPickMode() {
        this.pickMode = false;
        this.pickListener = null;
        this.pickedLat = null;
        this.pickedLon = null;
        this.pickedName = null;
        this.reverseGeocoding = false;
        pickBanner.setVisible(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        repaint();
    }

    boolean isPickMode() { return pickMode; }
    double getCenterLat() { return lat; }
    double getCenterLon() { return lon; }

    private UITheme.StyledButton makeMapControl(UITheme.IconType icon, String tip) {
        UITheme.StyledButton b = new UITheme.StyledButton("", UITheme.TEXT,
                UITheme.ButtonVariant.OUTLINE, icon, 10);
        b.setToolTipText(tip);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    @Override
    public void doLayout() {
        super.doLayout();
        layoutOverlay();
    }

    private void layoutOverlay() {
        int bw = 36, bh = 36, pad = 14, gap = 6;
        int rx = Math.max(pad, getWidth() - bw - pad);
        int bottom = getHeight() - 42;
        zoomOutBtn.setBounds(rx, bottom - bh, bw, bh);
        zoomInBtn.setBounds(rx, bottom - bh * 2 - gap, bw, bh);
        centerBtn.setBounds(rx, bottom - bh * 3 - gap * 2 - 4, bw, bh);

        if (pickBanner.isVisible()) {
            int pw = Math.min(Math.max(360, getWidth() - 28), 540);
            int ph = 68;
            int px = Math.max(14, (getWidth() - pw) / 2);
            int py = 54;
            pickBanner.setBounds(px, py, pw, ph);
        }
    }

    void setZoom(int z) {
        zoom = Math.max(2, Math.min(19, z));
        repaint();
    }

    void center(double a, double b) {
        lat = a;
        lon = b;
        repaint();
    }

    void fitAll() {
        if (meeting != null && members.isEmpty()) {
            center(meeting.lat(), meeting.lon());
            return;
        }
        if (members.isEmpty() && meeting == null) return;
        double sumLat = 0, sumLon = 0;
        int count = 0;
        for (var p : members) {
            sumLat += p.lat();
            sumLon += p.lon();
            count++;
        }
        if (meeting != null) {
            sumLat += meeting.lat();
            sumLon += meeting.lon();
            count++;
        }
        if (count > 0) center(sumLat / count, sumLon / count);
    }

    void people(java.util.List<Main.Person> p) {
        members = java.util.List.copyOf(p);
        repaint();
    }

    void meeting(Main.Place p) {
        meeting = p;
        repaint();
    }

    double x(double l) {
        return (l + 180) / 360 * (256L << zoom);
    }

    double y(double a) {
        double r = Math.toRadians(Math.max(-85.0511, Math.min(85.0511, a)));
        return (1 - Math.log(Math.tan(r) + 1 / Math.cos(r)) / Math.PI) / 2 * (256L << zoom);
    }

    void request(String id, int z, int x, int y, String key) {
        if (!pending.add(id)) return;
        new SwingWorker<BufferedImage, Void>() {
            protected BufferedImage doInBackground() throws Exception {
                String url = "https://maps.hereapi.com/v3/base/mc/" + z + "/" + x + "/" + y
                        + "/png?size=256&apiKey=" + ApiClient.enc(key);
                var r = client.send(HttpRequest.newBuilder(URI.create(url))
                        .timeout(java.time.Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofByteArray());
                if (r.statusCode() != 200) throw new IOException("HTTP " + r.statusCode());
                var im = ImageIO.read(new ByteArrayInputStream(r.body()));
                if (im == null) throw new IOException("Invalid image");
                return im;
            }

            protected void done() {
                pending.remove(id);
                try {
                    tiles.put(id, get());
                } catch (Exception e) {
                    failed.add(id);
                }
                repaint();
            }
        }.execute();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        UITheme.enableAA(g);
        int w = getWidth(), h = getHeight();

        // Subtle cartographic grid backdrop while tiles load or offline
        drawFallbackGrid(g, w, h);

        double left = x(lon) - w / 2.0, top = y(lat) - h / 2.0;
        String key = Main.cfg.getProperty("here.key", "");
        int n = 1 << zoom;
        if (!key.isBlank()) {
            for (int tx = (int) Math.floor(left / 256); tx <= (int) Math.floor((left + w) / 256); tx++) {
                for (int ty = (int) Math.floor(top / 256); ty <= (int) Math.floor((top + h) / 256); ty++) {
                    if (ty < 0 || ty >= n) continue;
                    int wx = Math.floorMod(tx, n);
                    String id = zoom + "/" + wx + "/" + ty;
                    int dx = (int) (tx * 256 - left), dy = (int) (ty * 256 - top);
                    var im = tiles.get(id);
                    if (im != null) {
                        g.drawImage(im, dx, dy, 256, 256, null);
                    } else if (!failed.contains(id)) {
                        request(id, zoom, wx, ty, key);
                    } else {
                        g.setColor(UITheme.alpha(UITheme.TEXT_MUTED, 140));
                        g.setFont(UITheme.font(Font.PLAIN, 11));
                        g.drawString("Không tải được ô bản đồ", dx + 14, dy + 28);
                    }
                }
            }
        }

        // Draw member markers
        for (var p : members) {
            marker(g, p.lat(), p.lon(), p.name(), left, top, UITheme.PRIMARY, false);
        }
        // Draw AI meeting point marker on top
        if (meeting != null) {
            marker(g, meeting.lat(), meeting.lon(), meeting.name(), left, top, UITheme.AI, true);
        }
        // Draw interactive picked location marker
        if (pickMode && pickedLat != null && pickedLon != null) {
            String pinLabel = reverseGeocoding ? "Đang xác định..."
                    : (pickedName != null && !pickedName.isBlank() ? pickedName : "Vị trí đã chọn");
            marker(g, pickedLat, pickedLon, pinLabel, left, top, UITheme.SUCCESS, true);
        }

        // Top-left floating legend pill
        drawTopLegend(g, key.isBlank());

        // Bottom info bar
        g.setColor(UITheme.alpha(UITheme.SURFACE, 232));
        g.fillRect(0, h - 28, w, 28);
        g.setColor(UITheme.BORDER);
        g.drawLine(0, h - 28, w, h - 28);
        g.setFont(UITheme.font(Font.PLAIN, 11.5f));
        g.setColor(UITheme.TEXT_SECONDARY);
        String hint;
        if (pickMode) {
            hint = "Nhấp lên bản đồ để ghim vị trí  •  Esc để hủy";
        } else {
            hint = key.isBlank()
                    ? "Chưa cấu hình here.key  •  Đang hiển thị lưới tọa độ minh họa"
                    : "© HERE Maps  •  Kéo để di chuyển  •  Cuộn chuột để thu phóng";
        }
        g.drawString(hint, 12, h - 10);

        String coords = String.format(Locale.ROOT, "Zoom %d  •  %.4f, %.4f", zoom, lat, lon);
        int cw = g.getFontMetrics().stringWidth(coords);
        g.setColor(UITheme.TEXT_MUTED);
        g.drawString(coords, Math.max(260, w - cw - 12), h - 10);

        g.dispose();
    }

    private void drawFallbackGrid(Graphics2D g, int w, int h) {
        g.setColor(Color.decode("#EBF0F6"));
        g.fillRect(0, 0, w, h);
        g.setColor(Color.decode("#DCE4EE"));
        g.setStroke(new BasicStroke(1f));
        int step = 48;
        for (int gx = 0; gx < w; gx += step) g.drawLine(gx, 0, gx, h);
        for (int gy = 0; gy < h; gy += step) g.drawLine(0, gy, w, gy);
        g.setColor(Color.decode("#D0DBE8"));
        for (int gx = 0; gx < w; gx += step * 4) g.drawLine(gx, 0, gx, h);
        for (int gy = 0; gy < h; gy += step * 4) g.drawLine(0, gy, w, gy);
    }

    private void drawTopLegend(Graphics2D g, boolean offline) {
        String mLabel = "Thành viên (" + members.size() + ")";
        String meetLabel = meeting != null ? "Điểm hẹn AI" : null;
        g.setFont(UITheme.font(Font.BOLD, 11.5f));
        FontMetrics fm = g.getFontMetrics();
        int width = 12 + 15 + fm.stringWidth(mLabel) + (meetLabel != null ? 16 + 15 + fm.stringWidth(meetLabel) : 0) + 14;
        if (offline) width += 0;
        int x = 14, y = 14, height = 32;
        g.setColor(UITheme.alpha(UITheme.SURFACE, 240));
        g.fill(new RoundRectangle2D.Double(x, y, width, height, 16, 16));
        g.setColor(UITheme.BORDER);
        g.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 1, height - 1, 16, 16));

        int cx = x + 12;
        g.setColor(UITheme.PRIMARY);
        g.fill(new Ellipse2D.Double(cx, y + 11, 10, 10));
        cx += 15;
        g.setColor(UITheme.TEXT);
        g.drawString(mLabel, cx, y + 20);
        cx += fm.stringWidth(mLabel) + 14;

        if (meetLabel != null) {
            g.setColor(UITheme.AI);
            g.fill(new Ellipse2D.Double(cx, y + 11, 10, 10));
            cx += 15;
            g.setColor(UITheme.TEXT);
            g.drawString(meetLabel, cx, y + 20);
        }
    }

    void marker(Graphics2D g, double a, double b, String label, double left, double top, Color c, boolean isMeeting) {
        int px = (int) Math.round(x(b) - left);
        int py = (int) Math.round(y(a) - top);
        if (px < -120 || py < -120 || px > getWidth() + 120 || py > getHeight() + 120) return;

        // Soft halo ring
        g.setColor(UITheme.alpha(c, isMeeting ? 55 : 40));
        int halo = isMeeting ? 34 : 26;
        g.fill(new Ellipse2D.Double(px - halo / 2.0, py - halo / 2.0, halo, halo));

        // Shadow under dot
        g.setColor(UITheme.alpha(Color.BLACK, 45));
        g.fill(new Ellipse2D.Double(px - 8, py - 6, 16, 16));

        // Main marker pin/dot
        g.setColor(c);
        int ds = isMeeting ? 18 : 14;
        g.fill(new Ellipse2D.Double(px - ds / 2.0, py - ds / 2.0, ds, ds));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(new Ellipse2D.Double(px - ds / 2.0, py - ds / 2.0, ds, ds));

        if (isMeeting) {
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(px - 3, py - 3, 6, 6));
        }

        // Crisp rounded label chip
        String shown = label.length() > 34 ? label.substring(0, 33) + "…" : label;
        g.setFont(UITheme.font(Font.BOLD, isMeeting ? 12f : 11.5f));
        FontMetrics fm = g.getFontMetrics();
        int lw = fm.stringWidth(shown) + 14;
        int lh = 22;
        int lx = px - lw / 2;
        int ly = py - ds / 2 - lh - 7;

        g.setColor(UITheme.alpha(Color.BLACK, 28));
        g.fill(new RoundRectangle2D.Double(lx, ly + 2, lw, lh, 10, 10));
        g.setColor(isMeeting ? c : UITheme.SURFACE);
        g.fill(new RoundRectangle2D.Double(lx, ly, lw, lh, 10, 10));
        if (!isMeeting) {
            g.setColor(UITheme.BORDER_STRONG);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Double(lx + 0.5, ly + 0.5, lw - 1, lh - 1, 10, 10));
        }
        g.setColor(isMeeting ? Color.WHITE : UITheme.TEXT);
        g.drawString(shown, lx + 7, ly + (lh + fm.getAscent() - fm.getDescent()) / 2);
    }
}
