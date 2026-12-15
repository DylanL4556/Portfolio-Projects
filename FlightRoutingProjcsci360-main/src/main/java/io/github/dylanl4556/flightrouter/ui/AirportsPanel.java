package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;
import io.github.dylanl4556.flightrouter.model.Airport;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;
import java.util.regex.Pattern;

final class AirportsPanel extends JPanel {

    private final AppData data;
    private final AirportTableModel model = new AirportTableModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<AirportTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField filter = new JTextField();
    private final JLabel count = Widgets.muted("");
    private final JButton edit = new JButton("Edit");
    private final JButton delete = new JButton("Delete");

    AirportsPanel(AppData data) {
        super(new MigLayout("insets 24, wrap 1, gapy 10", "[grow, fill]", "[][][grow, fill]"));
        this.data = data;

        JButton add = Widgets.primary("Add airport");
        add.addActionListener(e -> addAirport());
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());

        add(Widgets.heading("Airports"), "split 2, growx 0");
        add(count, "gapleft 10, aligny baseline");

        filter.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Filter by code, name, city or country");
        filter.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        add(filter, "split 4, width 360!, growx 0");
        add(add, "gapleft push");
        add(edit);
        add(delete);

        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Double.class, decimals(4));
        Widgets.alignNumbers(table, column -> column == 8);
        int[] widths = {60, 50, 320, 160, 70, 90, 100, 100, 90, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        add(new JScrollPane(table));

        filter.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    editSelected();
                }
            }
        });

        reload();
        data.onAirportsChanged(this::reload);
    }

    private void reload() {
        model.setAirports(data.airports());
        updateCount();
        updateButtons();
    }

    private void applyFilter() {
        String text = filter.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 0, 1, 2, 3, 4));
        }
        updateCount();
    }

    private void updateCount() {
        int shown = table.getRowCount();
        int total = model.getRowCount();
        count.setText(shown == total
                ? String.format(Locale.US, "%,d airports", total)
                : String.format(Locale.US, "%,d of %,d airports", shown, total));
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        edit.setEnabled(selected);
        delete.setEnabled(selected);
    }

    private Airport selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.airportAt(table.convertRowIndexToModel(row));
    }

    private void addAirport() {
        if (AirportDialog.show(SwingUtilities.getWindowAncestor(this), data, null)) {
            filter.setText("");
        }
    }

    private void editSelected() {
        Airport airport = selected();
        if (airport != null) {
            AirportDialog.show(SwingUtilities.getWindowAncestor(this), data, airport);
        }
    }

    private void deleteSelected() {
        Airport airport = selected();
        if (airport == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + airport.label() + "?\nRoutes will no longer use it as a stop.",
                "Delete airport", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            data.deleteAirport(airport.icao());
        }
    }

    static DefaultTableCellRenderer decimals(int places) {
        String format = "%,." + places + "f";
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setText(value instanceof Number number ? String.format(Locale.US, format, number.doubleValue()) : "");
            }
        };
        renderer.setHorizontalAlignment(DefaultTableCellRenderer.RIGHT);
        return renderer;
    }
}
