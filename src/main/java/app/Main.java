package app;

import javax.swing.*;
import java.io.*;
import java.util.*;

public class Main extends MeetingFrame {
    static final Properties cfg = new Properties();

    Main() {
        login();
    }

    public static void main(String[] args) throws Exception {
        try (var in = new FileInputStream("config.properties")) {
            cfg.load(in);
        }
        UITheme.applyGlobalDefaults();
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
