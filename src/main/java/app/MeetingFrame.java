package app;

import javax.swing.*;
import java.util.*;
import com.google.gson.*;
import static app.ApiClient.*;

abstract class MeetingFrame extends DashboardFrame {
    void recommend() throws Exception {
        var ps = people();
        if (ps.size() < 2) {
            throw new Exception("Cần ít nhất 2 thành viên đang chia sẻ vị trí trong nhóm để tìm điểm hẹn.");
        }
        String key = Main.cfg.getProperty("here.key", "");
        if (key.isBlank()) {
            throw new Exception("Vui lòng cấu hình here.key trong file config.properties trước.");
        }
        String type = UITheme.showTextDialog(
                this,
                "Tìm điểm hẹn AI",
                "Chọn nhanh hoặc nhập loại địa điểm nhóm muốn gặp mặt.",
                "Loại địa điểm",
                "Ví dụ: quán cà phê, nhà hàng...",
                "Tìm điểm hẹn",
                UITheme.AI,
                new String[]{"Quán cà phê", "Nhà hàng", "Công viên", "Trà sữa"}
        );
        if (type == null || type.isBlank()) return;

        if (timer != null) timer.stop();
        setMeetingSearching(true, "Đang tìm...");
        output.setText("Đang tìm địa điểm \"" + type + "\" và tính thời gian di chuyển bằng ô tô cho " + ps.size() + " thành viên...");

        new SwingWorker<String, Void>() {
            Place best;

            @Override
            protected String doInBackground() throws Exception {
                double a = ps.stream().mapToDouble(Person::lat).average().orElseThrow();
                double b = ps.stream().mapToDouble(Person::lon).average().orElseThrow();
                var result = JsonParser.parseString(
                        ApiClient.get("https://discover.search.hereapi.com/v1/discover?at=" + a + "," + b
                                + "&q=" + enc(type) + "&limit=5&apiKey=" + enc(key))
                ).getAsJsonObject();

                double score = Double.POSITIVE_INFINITY;
                StringBuilder report = new StringBuilder();
                if (!result.has("items")) throw new Exception("Không tìm thấy địa điểm phù hợp.");

                for (var el : result.getAsJsonArray("items")) {
                    var j = el.getAsJsonObject();
                    var l = j.getAsJsonObject("position");
                    Place p = new Place(j.get("title").getAsString(), l.get("lat").getAsDouble(), l.get("lng").getAsDouble());
                    double[] times = new double[ps.size()];
                    for (int i = 0; i < ps.size(); i++) {
                        Person u = ps.get(i);
                        var rr = JsonParser.parseString(
                                ApiClient.get("https://router.hereapi.com/v8/routes?transportMode=car&origin="
                                        + u.lat() + "," + u.lon() + "&destination=" + p.lat() + "," + p.lon()
                                        + "&return=summary&apiKey=" + enc(key))
                        ).getAsJsonObject();
                        if (!rr.has("routes") || rr.getAsJsonArray("routes").isEmpty()) {
                            times[i] = Double.POSITIVE_INFINITY;
                            continue;
                        }
                        double seconds = 0;
                        for (var section : rr.getAsJsonArray("routes").get(0).getAsJsonObject().getAsJsonArray("sections")) {
                            seconds += section.getAsJsonObject().getAsJsonObject("summary").get("duration").getAsDouble();
                        }
                        times[i] = seconds / 60;
                    }
                    if (Arrays.stream(times).anyMatch(t -> !Double.isFinite(t))) continue;
                    double avg = Arrays.stream(times).average().orElseThrow();
                    double max = Arrays.stream(times).max().orElseThrow();
                    double min = Arrays.stream(times).min().orElseThrow();
                    double s = .4 * avg + .4 * max + .2 * (max - min);
                    report.append(String.format(Locale.ROOT,
                            "• %s\n   TB: %.1fp  |  Lệch: %.1fp  |  Điểm: %.2f\n",
                            p.name(), avg, max - min, s));
                    if (s < score) {
                        score = s;
                        best = p;
                    }
                }
                if (best == null) throw new Exception("Không tìm được tuyến đường phù hợp cho nhóm.");

                String text = "Đề xuất tối ưu:\n" + best.name() + "\n\nSo sánh các lựa chọn:\n" + report;
                String gem = Main.cfg.getProperty("gemini.key", "");
                if (!gem.isBlank()) {
                    try {
                        JsonObject body = new JsonObject();
                        JsonArray contents = new JsonArray(), parts = new JsonArray();
                        JsonObject content = new JsonObject(), part = new JsonObject();
                        part.addProperty("text", "Giải thích bằng tiếng Việt kết quả tối ưu sau, không bịa thêm dữ liệu: " + text);
                        parts.add(part);
                        content.add("parts", parts);
                        contents.add(content);
                        body.add("contents", contents);
                        String model = Main.cfg.getProperty("gemini.model", "gemini-2.5-flash");
                        var r = JsonParser.parseString(
                                post("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent",
                                        body, Map.of("x-goog-api-key", gem))
                        ).getAsJsonObject();
                        text += "\nPhân tích Gemini AI:\n"
                                + r.getAsJsonArray("candidates").get(0).getAsJsonObject()
                                .getAsJsonObject("content").getAsJsonArray("parts").get(0)
                                .getAsJsonObject().get("text").getAsString();
                    } catch (Exception e) {
                        text += "\nGemini chưa khả dụng: " + e.getMessage();
                    }
                } else {
                    text += "\nChưa cấu hình Gemini API key; kết quả dùng thuật toán tối ưu thời gian di chuyển.";
                }
                return text;
            }

            @Override
            protected void done() {
                setMeetingSearching(false, "Hoàn tất");
                MeetingFrame.this.run(() -> {
                    try {
                        output.setText(get());
                        output.setCaretPosition(0);
                        map.meeting(best);
                        onMeetingFound(best);
                        if (best != null) {
                            map.center(best.lat(), best.lon());
                        }
                    } catch (Exception ex) {
                        setMeetingSearching(false, "Lỗi");
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        output.setText("Không thể tìm điểm hẹn:\n" + cause.getMessage());
                        throw new Exception(cause.getMessage(), cause);
                    } finally {
                        if (timer != null) timer.start();
                    }
                });
            }
        }.execute();
    }
}
