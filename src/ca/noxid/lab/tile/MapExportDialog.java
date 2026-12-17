
package ca.noxid.lab.tile;

import ca.noxid.lab.mapdata.MapInfo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public final class MapExportDialog {

    private MapExportDialog() {
    }

    public static class Options {
        public final boolean background;
        public final boolean tiles;
        public final boolean entities;
        public Options(boolean background, boolean tiles, boolean entities) {
            this.background = background;
            this.tiles = tiles;
            this.entities = entities;
        }
    }

    private static class PreviewPanel extends JPanel {

        private BufferedImage image;

        public PreviewPanel() {
            setPreferredSize(new Dimension(400, 250));
            setMinimumSize(new Dimension(300, 200));
            setBackground(new Color(35, 35, 35));
            setBorder(BorderFactory.createLineBorder(Color.GRAY));
        }
        public void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (image == null) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(
                        RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                int panelWidth = getWidth();
                int panelHeight = getHeight();
                double scale = Math.min(
                        (double) panelWidth / image.getWidth(),
                        (double) panelHeight / image.getHeight());
                int drawWidth = Math.max(1, (int) (image.getWidth() * scale));
                int drawHeight = Math.max(1, (int) (image.getHeight() * scale));
                int x = (panelWidth - drawWidth) / 2;
                int y = (panelHeight - drawHeight) / 2;
                g.drawImage(
                        image,
                        x, y,
                        drawWidth, drawHeight,
                        null);
            } finally {
                g.dispose();
            }
        }
    }

    public static Options show(Component parent, MapInfo mapInfo) {

        JCheckBox background = new JCheckBox("Background", true);
        JCheckBox tiles = new JCheckBox("Tiles", true);
        JCheckBox entities = new JCheckBox("Entities", true);
        JPanel optionsPanel = new JPanel();
        optionsPanel.setLayout(new javax.swing.BoxLayout(
                optionsPanel, javax.swing.BoxLayout.Y_AXIS));
        optionsPanel.add(background);
        optionsPanel.add(tiles);
        optionsPanel.add(entities);

        PreviewPanel preview = new PreviewPanel();
        JPanel previewContainer = new JPanel(new BorderLayout(0, 6));
        previewContainer.add(
                new JLabel("Preview", SwingConstants.CENTER),
                BorderLayout.NORTH);
        previewContainer.add(preview, BorderLayout.CENTER);
        JPanel panel = new JPanel(new BorderLayout(15, 0));
        panel.add(optionsPanel, BorderLayout.WEST);
        panel.add(previewContainer, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(570, 290));
        Runnable updatePreview = () -> {
            try {
                Options currentOptions = new Options(
                        background.isSelected(),
                        tiles.isSelected(),
                        entities.isSelected());
                BufferedImage image =
                        MapExporter.render(mapInfo, currentOptions);
                preview.setImage(image);
            } catch (IOException | RuntimeException ex) {
                preview.setImage(null);
            }
        };
        background.addActionListener(e -> updatePreview.run());
        tiles.addActionListener(e -> updatePreview.run());
        entities.addActionListener(e -> updatePreview.run());
        updatePreview.run();
        int result = JOptionPane.showConfirmDialog(
                parent,
                panel,
                "Export map as PNG",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return null;
        }
        return new Options(
                background.isSelected(),
                tiles.isSelected(),
                entities.isSelected());
    }
}