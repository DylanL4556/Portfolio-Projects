package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;
import io.github.dylanl4556.flightrouter.model.Airport;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Component;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

final class AirportField extends JTextField {

    private static final int SUGGESTIONS = 8;

    private final AppData data;
    private final DefaultListModel<Airport> suggestions = new DefaultListModel<>();
    private final JList<Airport> list = new JList<>(suggestions);
    private final JPopupMenu popup = new JPopupMenu();
    private final Timer searchDelay;

    private Airport selected;
    private Consumer<Airport> onChange = airport -> { };
    private boolean updatingText;

    AirportField(AppData data, String placeholder) {
        this.data = data;
        putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFocusable(false);
        list.setCellRenderer(new SuggestionRenderer());
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        popup.setFocusable(false);
        popup.add(scroll);

        searchDelay = new Timer(120, e -> showSuggestions());
        searchDelay.setRepeats(false);

        getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                textEdited();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                textEdited();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (!popup.isVisible()) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        showSuggestions();
                        e.consume();
                    }
                    return;
                }
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_DOWN -> moveSelection(1);
                    case KeyEvent.VK_UP -> moveSelection(-1);
                    case KeyEvent.VK_ENTER, KeyEvent.VK_TAB -> pick(list.getSelectedValue());
                    case KeyEvent.VK_ESCAPE -> popup.setVisible(false);
                    default -> {
                        return;
                    }
                }
                if (e.getKeyCode() != KeyEvent.VK_TAB) {
                    e.consume();
                }
            }
        });

        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int index = list.locationToIndex(e.getPoint());
                if (index >= 0) {
                    pick(suggestions.get(index));
                }
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                popup.setVisible(false);
                // exact code then tab away counts as a pick
                if (selected == null && !getText().isBlank()) {
                    List<Airport> exact = data.searchAirports(getText().trim(), 1);
                    if (!exact.isEmpty() && matchesCode(exact.getFirst(), getText().trim())) {
                        pick(exact.getFirst());
                    }
                }
            }
        });
    }

    Airport selectedAirport() {
        return selected;
    }

    void setSelectedAirport(Airport airport) {
        selected = airport;
        updatingText = true;
        setText(airport == null ? "" : airport.label());
        setCaretPosition(0);
        updatingText = false;
        putClientProperty(FlatClientProperties.OUTLINE, null);
        onChange.accept(airport);
    }

    void onChange(Consumer<Airport> listener) {
        this.onChange = listener;
    }

    private void textEdited() {
        if (updatingText) {
            return;
        }
        putClientProperty(FlatClientProperties.OUTLINE, null);
        if (selected != null) {
            selected = null;
            onChange.accept(null);
        }
        searchDelay.restart();
    }

    private void showSuggestions() {
        if (!isShowing() || !hasFocus()) {
            return;
        }
        String query = getText().trim();
        if (query.isEmpty()) {
            popup.setVisible(false);
            return;
        }
        suggestions.clear();
        data.searchAirports(query, SUGGESTIONS).forEach(suggestions::addElement);
        if (suggestions.isEmpty()) {
            popup.setVisible(false);
            return;
        }
        list.setSelectedIndex(0);
        list.setVisibleRowCount(suggestions.size());
        var insets = popup.getInsets();
        int height = list.getPreferredScrollableViewportSize().height + insets.top + insets.bottom + 2;
        popup.setPopupSize(Math.max(getWidth(), 360), height);
        // re-show so popup resizes
        popup.setVisible(false);
        popup.show(this, 0, getHeight() + 2);
        SwingUtilities.invokeLater(this::requestFocusInWindow);
    }

    private void moveSelection(int delta) {
        int size = suggestions.size();
        if (size == 0) {
            return;
        }
        int index = Math.floorMod(list.getSelectedIndex() + delta, size);
        list.setSelectedIndex(index);
        list.ensureIndexIsVisible(index);
    }

    private void pick(Airport airport) {
        popup.setVisible(false);
        if (airport != null) {
            setSelectedAirport(airport);
        }
    }

    private static boolean matchesCode(Airport airport, String text) {
        return airport.icao().equalsIgnoreCase(text) || airport.iata().equalsIgnoreCase(text);
    }

    private static final class SuggestionRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
            Airport airport = (Airport) value;
            String muted = selected ? "" : " style='color:" + hex(UIManager.getColor("Label.disabledForeground")) + "'";
            String code = airport.iata().isEmpty() ? airport.icao() : airport.icao() + " / " + airport.iata();
            label.setText("<html><b>" + code + "</b>&nbsp;&nbsp;" + escape(airport.name())
                    + "<br><span" + muted + ">" + escape(airport.location()) + "</span></html>");
            label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            return label;
        }

        private static String hex(java.awt.Color color) {
            return color == null ? "#888888" : String.format("#%06X", color.getRGB() & 0xFFFFFF);
        }

        private static String escape(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
