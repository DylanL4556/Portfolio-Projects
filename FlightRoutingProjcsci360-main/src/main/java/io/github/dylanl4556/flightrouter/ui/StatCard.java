package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

final class StatCard extends JPanel {

    private final JLabel value = new JLabel("–");

    StatCard(String caption) {
        super(new MigLayout("insets 10 14 10 14, gap 2, wrap 1", "[grow, fill]"));
        setOpaque(false);
        JLabel captionLabel = Widgets.muted(caption);
        captionLabel.putClientProperty(FlatClientProperties.STYLE_CLASS, "small");
        value.putClientProperty(FlatClientProperties.STYLE_CLASS, "h3");
        add(captionLabel);
        add(value);
    }

    void setValue(String text) {
        value.setText(text);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UIManager.getColor("TextField.background"));
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g.setColor(UIManager.getColor("Component.borderColor"));
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g.dispose();
    }
}
