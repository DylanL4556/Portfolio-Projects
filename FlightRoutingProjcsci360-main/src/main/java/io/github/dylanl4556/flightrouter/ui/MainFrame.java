package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.util.ColorFunctions;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

final class MainFrame extends JFrame {

    private static final String PLAN = "plan";
    private static final String AIRPORTS = "airports";
    private static final String AIRCRAFT = "aircraft";

    private final AppData data;
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final RoutePlannerPanel planner;
    private final Map<String, JToggleButton> navButtons = new HashMap<>();

    MainFrame(AppData data) {
        super("Flight Router");
        this.data = data;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 720));
        setSize(1400, 880);
        setLocationRelativeTo(null);
        getRootPane().putClientProperty(FlatClientProperties.FULL_WINDOW_CONTENT, false);

        planner = new RoutePlannerPanel(data);
        pages.add(planner, PLAN);
        pages.add(new AirportsPanel(data), AIRPORTS);
        pages.add(new AircraftPanel(data), AIRCRAFT);

        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);
        add(pages, BorderLayout.CENTER);

        planner.prefill("KAGS", "KSEA", "172S");
        getRootPane().setDefaultButton(planner.findButton());
    }

    RoutePlannerPanel planner() {
        return planner;
    }

    void showPage(String page) {
        cards.show(pages, page);
        navButtons.get(page).setSelected(true);
        getRootPane().setDefaultButton(PLAN.equals(page) ? planner.findButton() : null);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new Sidebar();

        JLabel title = new JLabel("Flight Router");
        title.putClientProperty(FlatClientProperties.STYLE_CLASS, "h3");
        sidebar.add(title, "gapbottom 0");
        JLabel subtitle = Widgets.muted("Fuel-stop route planner");
        subtitle.putClientProperty(FlatClientProperties.STYLE_CLASS, "small");
        sidebar.add(subtitle, "gapbottom 22");

        ButtonGroup group = new ButtonGroup();
        JToggleButton plan = navButton(sidebar, "Plan route", PLAN, group);
        navButton(sidebar, "Airports", AIRPORTS, group);
        navButton(sidebar, "Aircraft", AIRCRAFT, group);
        plan.setSelected(true);

        JCheckBox dark = new JCheckBox("Dark mode", Theme.isDark());
        dark.addActionListener(e -> Theme.setDark(dark.isSelected()));
        UIManager.addPropertyChangeListener(e -> {
            if ("lookAndFeel".equals(e.getPropertyName())) {
                dark.setSelected(Theme.isDark());
            }
        });
        sidebar.add(dark, "push, aligny bottom, gapbottom 6");

        JButton reset = Widgets.flat("Reset sample data…", "Replace all airports and aircraft with the bundled sample data");
        reset.setHorizontalAlignment(SwingConstants.LEFT);
        reset.addActionListener(e -> resetData(reset));
        sidebar.add(reset);

        JLabel database = Widgets.muted("Database: " + data.databasePath().getFileName());
        database.putClientProperty(FlatClientProperties.STYLE_CLASS, "small");
        database.setToolTipText(data.databasePath().toAbsolutePath().toString());
        sidebar.add(database, "gaptop 4");
        return sidebar;
    }

    private JToggleButton navButton(JPanel sidebar, String text, String page, ButtonGroup group) {
        JToggleButton button = new NavButton(text);
        button.addActionListener(e -> showPage(page));
        group.add(button);
        navButtons.put(page, button);
        sidebar.add(button, "growx");
        return button;
    }

    private void resetData(JButton trigger) {
        int answer = JOptionPane.showConfirmDialog(this,
                "Replace every airport and aircraft, including ones you added or edited, with the sample data?",
                "Reset sample data", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        trigger.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                data.resetToSampleDataInBackground();
                return null;
            }

            @Override
            protected void done() {
                trigger.setEnabled(true);
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    data.reloadAll();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(MainFrame.this, e.getCause().getMessage(), "Reset failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static final class NavButton extends JToggleButton {
        NavButton(String text) {
            super(text);
            putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusable(false);
            applyStyle();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            applyStyle();
        }

        private void applyStyle() {
            String accent = FlatLaf.isLafDark() ? "#60A5FA" : "#2563EB";
            putClientProperty(FlatClientProperties.STYLE, "font: +1; margin: 7,12,7,12;"
                    + "selectedForeground: " + accent + "; toolbar.selectedBackground: fade(" + accent + ",16%)");
        }
    }

    private static final class Sidebar extends JPanel {
        Sidebar() {
            super(new MigLayout("wrap 1, insets 22 14 16 14, gapy 2, width 220!", "[grow, fill]"));
            applyColors();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            applyColors();
        }

        private void applyColors() {
            Color panel = UIManager.getColor("Panel.background");
            Color border = UIManager.getColor("Component.borderColor");
            if (panel == null || border == null) {
                return;
            }
            boolean dark = ColorFunctions.luma(panel) < 0.5;
            setBackground(dark ? ColorFunctions.lighten(panel, 0.03f) : ColorFunctions.darken(panel, 0.03f));
            setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, border));
        }
    }
}
