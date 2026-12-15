package io.github.dylanl4556.flightrouter.ui;

import java.awt.geom.Path2D;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

// Natural Earth 1:110m land, public domain. built by tools/BuildLandOutline.java
final class LandOutline {

    private static Path2D.Double shape;

    private LandOutline() {
    }

    static synchronized Path2D.Double shape() {
        if (shape == null) {
            shape = load();
        }
        return shape;
    }

    private static Path2D.Double load() {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        InputStream stream = LandOutline.class.getResourceAsStream("/map/land.txt");
        if (stream == null) {
            return path;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                boolean first = true;
                for (String point : line.split(";")) {
                    int space = point.indexOf(' ');
                    double lon = Double.parseDouble(point.substring(0, space));
                    double y = MapPanel.mercatorY(Double.parseDouble(point.substring(space + 1)));
                    if (first) {
                        path.moveTo(lon, y);
                        first = false;
                    } else {
                        path.lineTo(lon, y);
                    }
                }
                path.closePath();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return path;
    }
}
