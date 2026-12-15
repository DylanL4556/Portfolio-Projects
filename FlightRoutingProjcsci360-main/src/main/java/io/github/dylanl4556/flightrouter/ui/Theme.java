package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Window;
import java.util.Map;
import java.util.prefs.Preferences;

final class Theme {

    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static final String DARK_KEY = "darkMode";

    private Theme() {
    }

    static void install() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#2563EB"));
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
        UIManager.put("Table.cellMargins", new java.awt.Insets(2, 10, 2, 10));
        UIManager.put("TableHeader.height", 30);
        UIManager.put("TitlePane.unifiedBackground", true);
        apply(isDark());
    }

    static boolean isDark() {
        return PREFS.getBoolean(DARK_KEY, false);
    }

    static void setDark(boolean dark) {
        PREFS.putBoolean(DARK_KEY, dark);
        apply(dark);
        FlatLaf.updateUI();
        for (Window window : Window.getWindows()) {
            window.repaint();
        }
    }

    private static void apply(boolean dark) {
        if (dark) {
            FlatMacDarkLaf.setup();
        } else {
            FlatMacLightLaf.setup();
        }
    }

    record MapColors(Color ocean, Color land, Color coast, Color grid, Color airport, Color route, Color routeHalo,
                     Color marker, Color label, Color selectedLeg) {

        static MapColors current() {
            if (FlatLaf.isLafDark()) {
                return new MapColors(
                        new Color(0x0B1220), new Color(0x1E293B), new Color(0x334155), new Color(0x16213A),
                        new Color(148, 163, 184, 70), new Color(0x60A5FA), new Color(11, 18, 32, 200),
                        new Color(0xF8FAFC), new Color(0xE2E8F0), new Color(0xFBBF24));
            }
            return new MapColors(
                    new Color(0xD3E3F3), new Color(0xFAFBFC), new Color(0xA8BBCF), new Color(0xC4D7EB),
                    new Color(71, 85, 105, 95), new Color(0x2563EB), new Color(255, 255, 255, 220),
                    new Color(0x0F172A), new Color(0x0F172A), new Color(0xD97706));
        }
    }
}
