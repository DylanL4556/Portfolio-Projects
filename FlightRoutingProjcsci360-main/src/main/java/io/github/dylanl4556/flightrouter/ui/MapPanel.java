package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.geo.GeoMath;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.routing.Leg;
import io.github.dylanl4556.flightrouter.routing.Route;
import io.github.dylanl4556.flightrouter.util.Formats;

import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

final class MapPanel extends JComponent {

    private static final double MAX_LATITUDE = 85;
    private static final double MAX_SCALE = 400;
    private static final int ARC_SEGMENTS = 48;
    private static final int FIT_PADDING = 56;

    private List<Airport> airports = List.of();
    private Airport origin;
    private Airport destination;
    private Route route;
    private int selectedLeg = -1;

    private final List<double[][]> legLines = new ArrayList<>();

    // map coords are (lon, mercatorY) in degrees, scale is px per degree
    private double centerLon = 0;
    private double centerY = 25;
    private double scale = 0;
    private boolean fitPending = true;
    private Point dragStart;

    MapPanel() {
        setOpaque(true);
        setToolTipText("");
        setFocusable(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
                requestFocusInWindow();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart == null) {
                    return;
                }
                centerLon -= (e.getX() - dragStart.x) / scale;
                centerY += (e.getY() - dragStart.y) / scale;
                dragStart = e.getPoint();
                clampView();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragStart = null;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    fitToContent();
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                zoomAt(e.getPoint(), Math.pow(1.2, -e.getPreciseWheelRotation()));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (fitPending) {
                    fitToContent();
                } else {
                    clampView();
                }
            }
        });
    }

    static double mercatorY(double latitude) {
        double clamped = Math.max(-MAX_LATITUDE, Math.min(MAX_LATITUDE, latitude));
        return Math.toDegrees(Math.log(Math.tan(Math.PI / 4 + Math.toRadians(clamped) / 2)));
    }

    void setAirports(List<Airport> airports) {
        this.airports = List.copyOf(airports);
        repaint();
    }

    void setEndpoints(Airport origin, Airport destination) {
        this.origin = origin;
        this.destination = destination;
        this.route = null;
        this.selectedLeg = -1;
        rebuildLines();
        fitToContent();
    }

    void setRoute(Route route) {
        this.route = route;
        this.origin = route.origin();
        this.destination = route.destination();
        this.selectedLeg = -1;
        rebuildLines();
        fitToContent();
    }

    void setSelectedLeg(int index) {
        selectedLeg = index;
        repaint();
    }

    void zoomIn() {
        zoomAt(new Point(getWidth() / 2, getHeight() / 2), 1.5);
    }

    void zoomOut() {
        zoomAt(new Point(getWidth() / 2, getHeight() / 2), 1 / 1.5);
    }

    void fitToContent() {
        if (getWidth() == 0 || getHeight() == 0) {
            fitPending = true;
            return;
        }
        fitPending = false;

        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        int points = 0;
        for (double[][] line : legLines) {
            for (double[] p : line) {
                minX = Math.min(minX, p[0]);
                maxX = Math.max(maxX, p[0]);
                minY = Math.min(minY, p[1]);
                maxY = Math.max(maxY, p[1]);
                points++;
            }
        }
        if (points == 0) {
            for (Airport a : new Airport[]{origin, destination}) {
                if (a != null) {
                    minX = Math.min(minX, a.longitude());
                    maxX = Math.max(maxX, a.longitude());
                    minY = Math.min(minY, mercatorY(a.latitude()));
                    maxY = Math.max(maxY, mercatorY(a.latitude()));
                    points++;
                }
            }
        }

        if (points == 0) {
            centerLon = 0;
            centerY = 25;
            scale = minScale();
        } else {
            double spanX = Math.max(maxX - minX, 4);
            double spanY = Math.max(maxY - minY, 4);
            double usableW = Math.max(getWidth() - 2 * FIT_PADDING, 50);
            double usableH = Math.max(getHeight() - 2 * FIT_PADDING, 50);
            scale = Math.min(usableW / spanX, usableH / spanY);
            centerLon = (minX + maxX) / 2;
            centerY = (minY + maxY) / 2;
        }
        clampView();
        repaint();
    }

    private void zoomAt(Point anchor, double factor) {
        double lon = toLon(anchor.x);
        double y = toY(anchor.y);
        scale = Math.max(minScale(), Math.min(MAX_SCALE, scale * factor));
        centerLon = lon - (anchor.x - getWidth() / 2.0) / scale;
        centerY = y + (anchor.y - getHeight() / 2.0) / scale;
        clampView();
        repaint();
    }

    private double minScale() {
        return Math.max(getWidth(), 1) / 360.0;
    }

    private void clampView() {
        scale = Math.max(minScale(), Math.min(MAX_SCALE, scale));
        centerLon = ((centerLon + 180) % 360 + 360) % 360 - 180;
        double limit = mercatorY(MAX_LATITUDE);
        double halfHeight = getHeight() / 2.0 / scale;
        if (halfHeight >= limit) {
            centerY = 0;
        } else {
            centerY = Math.max(-limit + halfHeight, Math.min(limit - halfHeight, centerY));
        }
    }

    private void rebuildLines() {
        legLines.clear();
        List<Airport[]> pairs = new ArrayList<>();
        if (route != null) {
            for (Leg leg : route.legs()) {
                pairs.add(new Airport[]{leg.from(), leg.to()});
            }
        } else if (origin != null && destination != null) {
            pairs.add(new Airport[]{origin, destination});
        }

        double previousLon = Double.NaN;
        for (Airport[] pair : pairs) {
            List<double[]> arc = GeoMath.greatCirclePoints(pair[0].latitude(), pair[0].longitude(),
                    pair[1].latitude(), pair[1].longitude(), ARC_SEGMENTS);
            double[][] line = new double[arc.size()][];
            for (int i = 0; i < arc.size(); i++) {
                double lon = arc.get(i)[1];
                if (!Double.isNaN(previousLon)) {
                    // unwrap so date line crossings stay continuous
                    while (lon - previousLon > 180) {
                        lon -= 360;
                    }
                    while (lon - previousLon < -180) {
                        lon += 360;
                    }
                }
                line[i] = new double[]{lon, mercatorY(arc.get(i)[0])};
                previousLon = lon;
            }
            legLines.add(line);
        }
    }

    private double toScreenX(double lon) {
        return (lon - centerLon) * scale + getWidth() / 2.0;
    }

    private double toScreenY(double y) {
        return (centerY - y) * scale + getHeight() / 2.0;
    }

    private double toLon(double screenX) {
        return (screenX - getWidth() / 2.0) / scale + centerLon;
    }

    private double toY(double screenY) {
        return centerY - (screenY - getHeight() / 2.0) / scale;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (scale == 0) {
            fitToContent();
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Theme.MapColors colors = Theme.MapColors.current();

            g.setColor(colors.ocean());
            g.fillRect(0, 0, getWidth(), getHeight());
            paintGraticule(g, colors);
            paintLand(g, colors);
            paintAirports(g, colors);
            paintRoute(g, colors);
            paintHints(g, colors);
        } finally {
            g.dispose();
        }
    }

    private void paintGraticule(Graphics2D g, Theme.MapColors colors) {
        g.setColor(colors.grid());
        g.setStroke(new BasicStroke(1f));
        double step = scale > 20 ? 10 : 30;
        double west = toLon(0);
        double east = toLon(getWidth());
        for (double lon = Math.floor(west / step) * step; lon <= east; lon += step) {
            double x = toScreenX(lon);
            g.draw(new Line2D.Double(x, 0, x, getHeight()));
        }
        for (double lat = -80; lat <= 80; lat += step) {
            double y = toScreenY(mercatorY(lat));
            g.draw(new Line2D.Double(0, y, getWidth(), y));
        }
    }

    private void paintLand(Graphics2D g, Theme.MapColors colors) {
        Path2D land = LandOutline.shape();
        g.setStroke(new BasicStroke(1f));
        for (int copy = -1; copy <= 1; copy++) {
            AffineTransform transform = new AffineTransform(scale, 0, 0, -scale,
                    getWidth() / 2.0 + (copy * 360 - centerLon) * scale,
                    getHeight() / 2.0 + centerY * scale);
            Shape shape = transform.createTransformedShape(land);
            if (!shape.intersects(0, 0, getWidth(), getHeight())) {
                continue;
            }
            g.setColor(colors.land());
            g.fill(shape);
            g.setColor(colors.coast());
            g.draw(shape);
        }
    }

    private void paintAirports(Graphics2D g, Theme.MapColors colors) {
        g.setColor(colors.airport());
        double size = scale > 12 ? 4 : 2.5;
        for (Airport airport : airports) {
            double y = toScreenY(mercatorY(airport.latitude()));
            if (y < -size || y > getHeight() + size) {
                continue;
            }
            for (int copy = -1; copy <= 1; copy++) {
                double x = toScreenX(airport.longitude() + copy * 360);
                if (x >= -size && x <= getWidth() + size) {
                    g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
                }
            }
        }
    }

    private void paintRoute(Graphics2D g, Theme.MapColors colors) {
        BasicStroke halo = new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke line = new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke dashed = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 6f}, 0f);

        for (int copy = -2; copy <= 2; copy++) {
            double offset = copy * 360;
            for (int i = 0; i < legLines.size(); i++) {
                Path2D path = polyline(legLines.get(i), offset);
                if (!path.getBounds2D().intersects(-10, -10, getWidth() + 20, getHeight() + 20)) {
                    continue;
                }
                g.setStroke(halo);
                g.setColor(colors.routeHalo());
                g.draw(path);
                if (route == null) {
                    g.setStroke(dashed);
                    g.setColor(colors.route());
                } else {
                    g.setStroke(i == selectedLeg ? new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND) : line);
                    g.setColor(i == selectedLeg ? colors.selectedLeg() : colors.route());
                }
                g.draw(path);
            }
        }

        List<Airport> stops = route != null ? route.airports() : endpoints();
        Font font = UIManager.getFont("Label.font").deriveFont(Font.BOLD, 11.5f);
        g.setFont(font);
        for (int copy = -1; copy <= 1; copy++) {
            for (int i = 0; i < stops.size(); i++) {
                Airport airport = stops.get(i);
                boolean endpoint = i == 0 || i == stops.size() - 1;
                double x = toScreenX(airport.longitude() + copy * 360);
                double y = toScreenY(mercatorY(airport.latitude()));
                if (x < -40 || x > getWidth() + 40 || y < -40 || y > getHeight() + 40) {
                    continue;
                }
                double radius = endpoint ? 6.5 : 5;
                g.setStroke(new BasicStroke(2.5f));
                g.setColor(endpoint ? colors.route() : colors.routeHalo());
                g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
                g.setColor(endpoint ? colors.routeHalo() : colors.route());
                g.draw(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
                drawLabel(g, airport.icao(), x + radius + 4, y + 4, colors);
            }
        }
    }

    private List<Airport> endpoints() {
        List<Airport> list = new ArrayList<>(2);
        if (origin != null) {
            list.add(origin);
        }
        if (destination != null) {
            list.add(destination);
        }
        return list;
    }

    private Path2D polyline(double[][] points, double lonOffset) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < points.length; i++) {
            double x = toScreenX(points[i][0] + lonOffset);
            double y = toScreenY(points[i][1]);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        return path;
    }

    private static void drawLabel(Graphics2D g, String text, double x, double y, Theme.MapColors colors) {
        g.setColor(colors.routeHalo());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                g.drawString(text, (float) x + dx, (float) y + dy);
            }
        }
        g.setColor(colors.label());
        g.drawString(text, (float) x, (float) y);
    }

    private void paintHints(Graphics2D g, Theme.MapColors colors) {
        Font font = UIManager.getFont("Label.font").deriveFont(11f);
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        Color text = new Color(colors.label().getRed(), colors.label().getGreen(), colors.label().getBlue(), 150);
        g.setColor(text);
        g.drawString("Scroll to zoom  ·  drag to pan  ·  double-click to fit", 12, getHeight() - 12);
        String credit = "Map: Natural Earth  ·  Airports: OurAirports";
        g.drawString(credit, getWidth() - metrics.stringWidth(credit) - 12, getHeight() - 12);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        Airport nearest = null;
        double best = 7 * 7;
        for (Airport airport : airports) {
            double y = toScreenY(mercatorY(airport.latitude())) - e.getY();
            if (Math.abs(y) > 7) {
                continue;
            }
            for (int copy = -1; copy <= 1; copy++) {
                double x = toScreenX(airport.longitude() + copy * 360) - e.getX();
                double d = x * x + y * y;
                if (d < best) {
                    best = d;
                    nearest = airport;
                }
            }
        }
        if (nearest == null) {
            return null;
        }
        return "<html><b>" + escape(nearest.icao()) + "</b>  " + escape(nearest.name())
                + "<br>" + escape(nearest.location()) + "  ·  Fuel: " + escape(Formats.fuels(nearest)) + "</html>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
