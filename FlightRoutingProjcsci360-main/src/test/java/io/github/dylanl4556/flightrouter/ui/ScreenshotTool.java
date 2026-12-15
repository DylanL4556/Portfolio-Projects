package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.data.Database;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

// regenerates docs/screenshots against a throwaway db
// java -cp "target/classes;target/test-classes;target/flight-router.jar" io.github.dylanl4556.flightrouter.ui.ScreenshotTool docs/screenshots
public final class ScreenshotTool {

    private ScreenshotTool() {
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args.length > 0 ? args[0] : "docs/screenshots");
        Files.createDirectories(out);
        Path db = Files.createTempDirectory("flightrouter-shots").resolve("shots.db");
        boolean wasDark = Theme.isDark();

        SwingUtilities.invokeAndWait(Theme::install);
        Database database = Database.open(db);
        AtomicReference<MainFrame> frameRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            if (Theme.isDark()) {
                Theme.setDark(false);
            }
            MainFrame frame = new MainFrame(new AppData(database, db));
            frame.setSize(1440, 900);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            frameRef.set(frame);
        });
        MainFrame frame = frameRef.get();

        try {
            plan(frame, "KAGS", "KSEA", "172S");
            capture(frame, out.resolve("planner-light.png"));

            SwingUtilities.invokeAndWait(() -> Theme.setDark(true));
            plan(frame, "KJFK", "EGLL", "172S");
            capture(frame, out.resolve("planner-dark.png"));

            SwingUtilities.invokeAndWait(() -> {
                Theme.setDark(false);
                frame.showPage("airports");
            });
            capture(frame, out.resolve("airports.png"));

            SwingUtilities.invokeAndWait(() -> frame.showPage("aircraft"));
            capture(frame, out.resolve("aircraft.png"));

            AppData data = new AppData(database, db);
            var augusta = data.airports().stream().filter(a -> a.icao().equals("KAGS")).findFirst().orElseThrow();
            captureDialog(() -> AirportDialog.show(frame, data, augusta), out.resolve("airport-dialog.png"));
            captureDialog(() -> AircraftDialog.show(frame, data, data.aircraft().getFirst()), out.resolve("aircraft-dialog.png"));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                Theme.setDark(wasDark);
                frame.dispose();
            });
        }
        System.out.println("Saved screenshots to " + out.toAbsolutePath());
        System.exit(0);
    }

    private static void plan(MainFrame frame, String from, String to, String aircraft) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            frame.showPage("plan");
            frame.planner().prefill(from, to, aircraft);
            frame.planner().findButton().doClick();
        });
        Thread.sleep(2500);
    }

    private static void captureDialog(Runnable openDialog, Path file) throws Exception {
        SwingUtilities.invokeLater(openDialog);
        Thread.sleep(1200);
        AtomicReference<BufferedImage> image = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            for (java.awt.Window window : java.awt.Window.getWindows()) {
                if (window instanceof javax.swing.JDialog dialog && dialog.isShowing()) {
                    var root = dialog.getRootPane();
                    BufferedImage shot = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = shot.createGraphics();
                    root.paint(g);
                    g.dispose();
                    image.set(shot);
                    dialog.dispose();
                }
            }
        });
        if (image.get() != null) {
            ImageIO.write(image.get(), "png", new File(file.toString()));
        }
    }

    private static void capture(MainFrame frame, Path file) throws Exception {
        Thread.sleep(600);
        AtomicReference<BufferedImage> image = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            var root = frame.getRootPane();
            BufferedImage shot = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = shot.createGraphics();
            root.paint(g);
            g.dispose();
            image.set(shot);
        });
        ImageIO.write(image.get(), "png", new File(file.toString()));
    }
}
