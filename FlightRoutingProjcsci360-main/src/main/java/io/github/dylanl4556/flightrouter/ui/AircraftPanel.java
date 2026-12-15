package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.TableRowSorter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

final class AircraftPanel extends JPanel {

    private final AppData data;
    private final AircraftTableModel model = new AircraftTableModel();
    private final JTable table = new JTable(model);
    private final JButton edit = new JButton("Edit");
    private final JButton delete = new JButton("Delete");

    AircraftPanel(AppData data) {
        super(new MigLayout("insets 24, wrap 1, gapy 10", "[grow, fill]", "[][][][grow, fill]"));
        this.data = data;

        JButton add = Widgets.primary("Add aircraft");
        add.addActionListener(e -> AircraftDialog.show(SwingUtilities.getWindowAncestor(this), data, null));
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());

        add(Widgets.heading("Aircraft"));
        add(Widgets.muted("<html>Performance is cruise only (no climb, wind or weight). Max leg keeps a 30 minute reserve. "
                + "Sample figures are approximate and for demonstration.</html>"));
        add(add, "split 3, gapleft push, growx 0");
        add(edit, "growx 0");
        add(delete, "growx 0");

        table.setRowSorter(new TableRowSorter<>(model));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Double.class, AirportsPanel.decimals(0));
        table.getColumnModel().getColumn(7).setCellRenderer(AirportsPanel.decimals(1));
        add(new JScrollPane(table));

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
        data.onAircraftChanged(this::reload);
    }

    private void reload() {
        model.setAircraft(data.aircraft());
        updateButtons();
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        edit.setEnabled(selected);
        delete.setEnabled(selected);
    }

    private Aircraft selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.aircraftAt(table.convertRowIndexToModel(row));
    }

    private void editSelected() {
        Aircraft aircraft = selected();
        if (aircraft != null) {
            AircraftDialog.show(SwingUtilities.getWindowAncestor(this), data, aircraft);
        }
    }

    private void deleteSelected() {
        Aircraft aircraft = selected();
        if (aircraft == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Delete " + aircraft.displayName() + "?",
                "Delete aircraft", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            data.deleteAircraft(aircraft.id());
        }
    }
}
