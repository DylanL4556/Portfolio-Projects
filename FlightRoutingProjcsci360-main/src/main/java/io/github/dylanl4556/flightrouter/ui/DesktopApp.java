package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.data.Database;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;

public final class DesktopApp {

    private DesktopApp() {
    }

    public static void launch(Path databasePath) {
        SwingUtilities.invokeLater(Theme::install);

        Database database;
        // first open seeds ~5k airports, keep off EDT
        try {
            database = Database.open(databasePath);
        } catch (RuntimeException e) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Could not open the database at\n" + databasePath.toAbsolutePath() + "\n\n" + e.getMessage(),
                    "Flight Router", JOptionPane.ERROR_MESSAGE));
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(new AppData(database, databasePath));
            frame.setVisible(true);
        });
    }
}
