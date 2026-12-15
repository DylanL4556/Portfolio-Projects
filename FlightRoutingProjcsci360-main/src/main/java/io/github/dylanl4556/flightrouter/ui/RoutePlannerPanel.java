package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;
import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.routing.DijkstraRouter;
import io.github.dylanl4556.flightrouter.routing.Objective;
import io.github.dylanl4556.flightrouter.routing.Route;
import io.github.dylanl4556.flightrouter.routing.RouteRequest;
import io.github.dylanl4556.flightrouter.routing.RouteResult;
import io.github.dylanl4556.flightrouter.util.Formats;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.JSeparator;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

final class RoutePlannerPanel extends JPanel {

    private final AppData data;
    private final DijkstraRouter router = new DijkstraRouter();

    private final AirportField fromField;
    private final AirportField toField;
    private final JComboBox<Aircraft> aircraftBox = new JComboBox<>();
    private final JLabel aircraftInfo = Widgets.muted(" ");
    private final JToggleButton shortestButton = new JToggleButton(Objective.SHORTEST_DISTANCE.label());
    private final JToggleButton fewestButton = new JToggleButton(Objective.FEWEST_STOPS.label());
    private final JSpinner reserveSpinner = new JSpinner(new SpinnerNumberModel(30, 0, 240, 5));
    private final JButton findButton = Widgets.primary("Find route");

    private final JLabel message = Widgets.error();
    private final StatCard distanceCard = new StatCard("Distance");
    private final StatCard timeCard = new StatCard("Flight time");
    private final StatCard stopsCard = new StatCard("Fuel stops");
    private final StatCard fuelCard = new StatCard("Fuel burned");
    private final JLabel searchStats = Widgets.muted(" ");

    private final MapPanel map = new MapPanel();
    private final LegTableModel legs = new LegTableModel();
    private final JTable legTable = new JTable(legs);
    private final JLabel itineraryTitle = new JLabel("Itinerary");

    RoutePlannerPanel(AppData data) {
        super(new BorderLayout());
        this.data = data;
        this.fromField = new AirportField(data, "Departure — code, name or city");
        this.toField = new AirportField(data, "Arrival — code, name or city");

        JScrollPane formScroll = new JScrollPane(buildForm(), ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        JPanel west = new JPanel(new BorderLayout());
        west.add(formScroll, BorderLayout.CENTER);
        west.add(new JSeparator(SwingConstants.VERTICAL), BorderLayout.EAST);
        add(west, BorderLayout.WEST);
        add(buildResults(), BorderLayout.CENTER);

        wireEvents();
        reloadAircraft();
        map.setAirports(data.airports());
        data.onAirportsChanged(() -> map.setAirports(data.airports()));
        data.onAircraftChanged(this::reloadAircraft);
    }

    void prefill(String fromIcao, String toIcao, String aircraftName) {
        data.airports().stream().filter(a -> a.icao().equals(fromIcao)).findFirst().ifPresent(fromField::setSelectedAirport);
        data.airports().stream().filter(a -> a.icao().equals(toIcao)).findFirst().ifPresent(toField::setSelectedAirport);
        for (int i = 0; i < aircraftBox.getItemCount(); i++) {
            if (aircraftBox.getItemAt(i).displayName().contains(aircraftName)) {
                aircraftBox.setSelectedIndex(i);
                break;
            }
        }
    }

    JButton findButton() {
        return findButton;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new MigLayout("wrap 1, insets 24 24 16 24, gapy 4", "[300!, fill]"));

        form.add(Widgets.heading("Plan a route"));
        form.add(Widgets.muted("<html>Finds the shortest chain of fuel stops your aircraft can fly, "
                + "using Dijkstra's algorithm.</html>"), "gapbottom 14");

        JButton swap = Widgets.flat("⇅ Swap", "Swap departure and arrival");
        swap.addActionListener(e -> {
            Airport from = fromField.selectedAirport();
            fromField.setSelectedAirport(toField.selectedAirport());
            toField.setSelectedAirport(from);
        });

        form.add(new JLabel("From"), "split 2");
        form.add(swap, "right, growx 0");
        form.add(fromField, "gapbottom 6");
        form.add(new JLabel("To"));
        form.add(toField, "gapbottom 10");

        form.add(new JLabel("Aircraft"));
        form.add(aircraftBox);
        form.add(aircraftInfo, "gapbottom 10");

        ButtonGroup objective = new ButtonGroup();
        objective.add(shortestButton);
        objective.add(fewestButton);
        shortestButton.setSelected(true);
        shortestButton.setToolTipText("Minimise total distance flown");
        fewestButton.setToolTipText("Minimise the number of landings, then distance");
        form.add(new JLabel("Optimise for"));
        form.add(shortestButton, "split 2, sizegroup objective, growx");
        form.add(fewestButton, "sizegroup objective, growx, gapbottom 10");

        reserveSpinner.setToolTipText("Fuel that must be left in the tanks at the end of every leg. 30 minutes is the FAA day-VFR minimum.");
        form.add(new JLabel("Fuel reserve"));
        form.add(reserveSpinner, "split 2, width 90!");
        form.add(Widgets.muted("minutes on landing"), "gapbottom 18");

        findButton.putClientProperty(FlatClientProperties.MINIMUM_HEIGHT, 38);
        form.add(findButton, "gapbottom 12");
        form.add(message, "hidemode 3");

        form.add(distanceCard, "split 2, sizegroup card, growx, gaptop 4");
        form.add(timeCard, "sizegroup card, growx");
        form.add(stopsCard, "split 2, sizegroup card, growx");
        form.add(fuelCard, "sizegroup card, growx");
        form.add(searchStats, "gaptop 6");

        form.add(Widgets.muted("<html>For practice and study only. Not for real-world navigation: "
                + "winds, weather, airspace and fuel availability are not modelled.</html>"), "push, aligny bottom");

        message.setVisible(false);
        return form;
    }

    private JPanel buildResults() {
        JPanel mapCard = new JPanel(new BorderLayout());
        JPanel mapToolbar = new JPanel(new MigLayout("insets 8 12 8 8, gap 2", "[]push[][][]"));
        mapToolbar.add(new JLabel("Route map"));
        JButton zoomIn = Widgets.flat("+", "Zoom in");
        JButton zoomOut = Widgets.flat("−", "Zoom out");
        JButton fit = Widgets.flat("Fit", "Fit the route in view");
        zoomIn.addActionListener(e -> map.zoomIn());
        zoomOut.addActionListener(e -> map.zoomOut());
        fit.addActionListener(e -> map.fitToContent());
        mapToolbar.add(zoomIn);
        mapToolbar.add(zoomOut);
        mapToolbar.add(fit);
        mapCard.add(mapToolbar, BorderLayout.NORTH);
        mapCard.add(map, BorderLayout.CENTER);
        map.setPreferredSize(new Dimension(900, 560));

        legTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        legTable.setFillsViewportHeight(true);
        legTable.getTableHeader().setReorderingAllowed(false);
        Widgets.alignNumbers(legTable, LegTableModel::isNumeric);
        int[] widths = {36, 60, 60, 260, 90, 70, 80, 80, 90};
        for (int i = 0; i < widths.length; i++) {
            legTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        legTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                map.setSelectedLeg(legTable.getSelectedRow());
            }
        });

        JPanel tableCard = new JPanel(new BorderLayout());
        JPanel tableHeader = new JPanel(new MigLayout("insets 8 12 8 12"));
        tableHeader.add(itineraryTitle);
        tableCard.add(tableHeader, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(legTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(900, 220));
        tableCard.add(scroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, mapCard, tableCard);
        split.setResizeWeight(0.68);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setContinuousLayout(true);

        JPanel results = new JPanel(new BorderLayout());
        results.add(split, BorderLayout.CENTER);
        return results;
    }

    private void wireEvents() {
        fromField.onChange(a -> endpointsChanged());
        toField.onChange(a -> endpointsChanged());
        aircraftBox.addActionListener(e -> updateAircraftInfo());
        reserveSpinner.addChangeListener(e -> updateAircraftInfo());
        findButton.addActionListener(e -> findRoute());

        aircraftBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Aircraft aircraft) {
                    setText(aircraft.displayName() + "  ·  " + aircraft.engine().label());
                }
                return this;
            }
        });
    }

    private void endpointsChanged() {
        clearResult();
        map.setEndpoints(fromField.selectedAirport(), toField.selectedAirport());
    }

    private void reloadAircraft() {
        Aircraft current = (Aircraft) aircraftBox.getSelectedItem();
        List<Aircraft> all = data.aircraft();
        aircraftBox.setModel(new DefaultComboBoxModel<>(all.toArray(Aircraft[]::new)));
        if (current != null) {
            all.stream().filter(a -> a.id() == current.id()).findFirst().ifPresent(aircraftBox::setSelectedItem);
        }
        updateAircraftInfo();
    }

    private void updateAircraftInfo() {
        Aircraft aircraft = (Aircraft) aircraftBox.getSelectedItem();
        if (aircraft == null) {
            aircraftInfo.setText("Add an aircraft on the Aircraft page first.");
            return;
        }
        double maxLeg = aircraft.maxLegNm(reserveMinutes());
        aircraftInfo.setText("Burns %s  ·  %s kt cruise  ·  max leg %s".formatted(
                aircraft.fuel().label(), Formats.number(aircraft.cruiseSpeedKt(), 0), Formats.nm(maxLeg)));
    }

    private double reserveMinutes() {
        return ((Number) reserveSpinner.getValue()).doubleValue();
    }

    private void findRoute() {
        Airport from = fromField.selectedAirport();
        Airport to = toField.selectedAirport();
        Aircraft aircraft = (Aircraft) aircraftBox.getSelectedItem();
        fromField.putClientProperty(FlatClientProperties.OUTLINE, from == null ? FlatClientProperties.OUTLINE_ERROR : null);
        toField.putClientProperty(FlatClientProperties.OUTLINE, to == null ? FlatClientProperties.OUTLINE_ERROR : null);
        if (from == null || to == null) {
            showMessage("Pick both airports from the suggestion list.");
            return;
        }
        if (aircraft == null) {
            showMessage("Choose an aircraft.");
            return;
        }

        Objective objective = fewestButton.isSelected() ? Objective.FEWEST_STOPS : Objective.SHORTEST_DISTANCE;
        RouteRequest request = new RouteRequest(from, to, aircraft, objective, reserveMinutes());
        List<Airport> airports = data.airports();

        findButton.setEnabled(false);
        findButton.setText("Searching…");
        new SwingWorker<RouteResult, Void>() {
            @Override
            protected RouteResult doInBackground() {
                return router.findRoute(request, airports);
            }

            @Override
            protected void done() {
                findButton.setEnabled(true);
                findButton.setText("Find route");
                try {
                    show(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    showMessage("Routing failed: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void show(RouteResult result) {
        RouteResult.SearchStats stats = result.stats();
        searchStats.setText("<html>Searched %s airports in %s ms<br>%s settled  ·  %s legs measured</html>".formatted(
                Formats.number(stats.candidateAirports(), 0), String.format(Locale.US, "%.0f", stats.elapsedMillis()),
                Formats.number(stats.airportsSettled(), 0), Formats.number(stats.legsEvaluated(), 0)));

        switch (result) {
            case RouteResult.Found found -> {
                Route route = found.route();
                message.setVisible(false);
                distanceCard.setValue(Formats.nm(route.totalDistanceNm()));
                timeCard.setValue(Formats.duration(route.totalHours()));
                stopsCard.setValue(String.valueOf(route.fuelStops()));
                fuelCard.setValue(Formats.liters(route.totalFuelL()));
                legs.setRoute(route);
                itineraryTitle.setText("Itinerary  ·  " + route.legs().size() + (route.legs().size() == 1 ? " leg" : " legs"));
                map.setRoute(route);
            }
            case RouteResult.NotFound notFound -> {
                clearCards();
                legs.setRoute(null);
                itineraryTitle.setText("Itinerary");
                showMessage(notFound.reason());
            }
        }
    }

    private void showMessage(String text) {
        message.setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</html>");
        message.setVisible(true);
    }

    private void clearResult() {
        message.setVisible(false);
        clearCards();
        legs.setRoute(null);
        itineraryTitle.setText("Itinerary");
        searchStats.setText(" ");
    }

    private void clearCards() {
        distanceCard.setValue("–");
        timeCard.setValue("–");
        stopsCard.setValue("–");
        fuelCard.setValue("–");
    }
}
