package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.City;
import com.team1.mini_transport_tycoon.model.Consumer;
import com.team1.mini_transport_tycoon.model.Industry;
import com.team1.mini_transport_tycoon.model.Producer;
import com.team1.mini_transport_tycoon.model.Site;
import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Termelő / fogyasztó (ipar vagy város) kattintásra megnyíló részletes információs ablaka.
 */
public class SiteWindow extends JDialog {
    private static final Color PREVIEW_BG = new Color(225, 228, 232);
    private static final Color PREVIEW_BORDER = new Color(180, 185, 192);
    private static final Color SECTION_TITLE_COLOR = new Color(65, 72, 82);
    private static final Color RATE_ACTIVE_COLOR = new Color(45, 175, 75);
    private static final Color RATE_PARTIAL_COLOR = new Color(225, 155, 35);
    private static final Color RATE_STOPPED_COLOR = new Color(210, 60, 60);

    private final Site site;
    private final SiteContentPanel contentPanel;

    public SiteWindow(JFrame parent, Site site, Image siteImage, Board board) {
        super(parent, resolveTitle(site), false);
        this.site = site;
        this.contentPanel = new SiteContentPanel(site, siteImage);

        setContentPane(contentPanel);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        if (board != null) {
            board.setSelectedSite(site);
            board.repaint();
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (board != null) {
                    board.setSelectedSite(null);
                    board.repaint();
                }
            }
        });

        pack();
        if (parent != null) {
            Rectangle pb = parent.getBounds();
            int x = Math.max(pb.x + 20, pb.x + pb.width - getWidth() - 190);
            int y = pb.y + 100;
            setLocation(x, y);
        }
    }

    public Site getSite() {
        return site;
    }

    public void onGameTick() {
        contentPanel.refresh();
    }

    static JPanel createContentPanel(Site site, Image siteImage) {
        return new SiteContentPanel(site, siteImage);
    }

    private static String resolveTitle(Site site) {
        if (site instanceof Industry ind) {
            return ind.getName();
        }
        if (site instanceof City city) {
            return city.getName();
        }
        return "Helyszín";
    }

    static final class SiteContentPanel extends JPanel {
        private final Site site;
        private final List<CargoRow> rows = new ArrayList<>();
        private final StatusDot statusDot = new StatusDot();
        private final JLabel rateValueLabel = new JLabel();
        private final JLabel statusTextLabel = new JLabel();

        SiteContentPanel(Site site, Image siteImage) {
            this.site = site;
            setLayout(new BorderLayout(0, 12));
            setBorder(new EmptyBorder(12, 14, 12, 14));
            setBackground(new Color(248, 249, 251));

            add(buildHeader(site, siteImage), BorderLayout.NORTH);
            add(buildBarsSection(site), BorderLayout.CENTER);
            add(buildRateSection(), BorderLayout.SOUTH);

            refresh();
        }

        private JPanel buildHeader(Site target, Image siteImage) {
            JPanel header = new JPanel(new BorderLayout(12, 0));
            header.setOpaque(false);

            JPanel previewFrame = new JPanel(new BorderLayout());
            previewFrame.setPreferredSize(new Dimension(64, 64));
            previewFrame.setMinimumSize(new Dimension(64, 64));
            previewFrame.setMaximumSize(new Dimension(64, 64));
            previewFrame.setBackground(PREVIEW_BG);
            previewFrame.setBorder(BorderFactory.createLineBorder(PREVIEW_BORDER, 1, true));

            JLabel imgLabel = new JLabel();
            imgLabel.setHorizontalAlignment(SwingConstants.CENTER);
            imgLabel.setVerticalAlignment(SwingConstants.CENTER);
            if (siteImage != null) {
                imgLabel.setIcon(createSmoothThumbnail(siteImage, 56));
            }
            previewFrame.add(imgLabel, BorderLayout.CENTER);

            JPanel previewAlign = new JPanel(new BorderLayout());
            previewAlign.setOpaque(false);
            previewAlign.add(previewFrame, BorderLayout.NORTH);
            header.add(previewAlign, BorderLayout.WEST);

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setOpaque(false);

            JLabel titleLabel = new JLabel(resolveTitle(target));
            titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            titleLabel.setForeground(new Color(28, 34, 42));
            titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            String desc = "";
            if (target instanceof Industry ind) {
                desc = ind.getDescription();
            } else if (target instanceof City city) {
                desc = city.getDescription();
            }
            JLabel descLabel = new JLabel("<html><div style='width:260px;'>" + escapeHtml(desc) + "</div></html>");
            descLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            descLabel.setForeground(new Color(75, 82, 92));
            descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            textPanel.add(titleLabel);
            textPanel.add(Box.createVerticalStrut(4));
            textPanel.add(descLabel);
            header.add(textPanel, BorderLayout.CENTER);

            return header;
        }

        private JPanel buildBarsSection(Site target) {
            JPanel container = new JPanel();
            container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
            container.setOpaque(false);

            if (target instanceof Producer producer) {
                container.add(createSectionTitle("Termelés"));
                container.add(Box.createVerticalStrut(4));
                Cargo produced = producer.getProducedCargo();
                String label = (target instanceof City && produced == Cargo.PASSENGER)
                        ? "Utasok / munkások"
                        : CargoVisuals.getDisplayName(produced);
                CargoRow row = new CargoRow(produced, label, CargoVisuals.PRODUCER_BAR_COLOR, true);
                rows.add(row);
                container.add(row.panel);
            }

            if (target instanceof Consumer) {
                container.add(Box.createVerticalStrut(10));
                container.add(createSectionTitle("Fogyasztás"));
                container.add(Box.createVerticalStrut(4));

                if (target instanceof Industry ind) {
                    addConsumerRow(container, Cargo.PASSENGER);
                    container.add(Box.createVerticalStrut(5));
                    addConsumerRow(container, ind.getRawMaterial());
                } else if (target instanceof City) {
                    for (int i = 0; i < City.CONSUMED_GOODS.size(); i++) {
                        addConsumerRow(container, City.CONSUMED_GOODS.get(i));
                        if (i + 1 < City.CONSUMED_GOODS.size()) {
                            container.add(Box.createVerticalStrut(5));
                        }
                    }
                }
            }

            return container;
        }

        private void addConsumerRow(JPanel container, Cargo cargo) {
            CargoRow row = new CargoRow(
                    cargo,
                    CargoVisuals.getConsumerDisplayName(cargo),
                    CargoVisuals.getConsumerBarColor(cargo),
                    false
            );
            rows.add(row);
            container.add(row.panel);
        }

        private JPanel buildRateSection() {
            JPanel box = new JPanel(new BorderLayout(0, 4));
            box.setBackground(new Color(238, 241, 245));
            box.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(205, 210, 218), 1, true),
                    new EmptyBorder(8, 10, 8, 10)
            ));

            JPanel topRow = new JPanel(new BorderLayout(8, 0));
            topRow.setOpaque(false);

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            left.setOpaque(false);
            left.add(statusDot);
            JLabel title = new JLabel("Termelési ráta:");
            title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            title.setForeground(SECTION_TITLE_COLOR);
            left.add(title);

            rateValueLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            rateValueLabel.setForeground(new Color(28, 34, 42));

            topRow.add(left, BorderLayout.WEST);
            topRow.add(rateValueLabel, BorderLayout.EAST);

            statusTextLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            statusTextLabel.setForeground(new Color(85, 92, 102));

            box.add(topRow, BorderLayout.NORTH);
            box.add(statusTextLabel, BorderLayout.SOUTH);
            return box;
        }

        private static JLabel createSectionTitle(String text) {
            JLabel lbl = new JLabel(text);
            lbl.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            lbl.setForeground(SECTION_TITLE_COLOR);
            lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            return lbl;
        }

        void refresh() {
            for (CargoRow row : rows) {
                int current = 0;
                int max = 1;
                if (row.isProducer && site instanceof Producer producer) {
                    current = producer.getStock();
                    max = producer.getMaxStock();
                } else if (!row.isProducer && site instanceof Consumer consumer) {
                    current = consumer.getDelivered(row.cargo);
                    max = consumer.getMaxCapacity(row.cargo);
                }
                row.update(current, max);
            }

            NumberFormat fmt = NumberFormat.getNumberInstance(Locale.forLanguageTag("hu-HU"));
            fmt.setMinimumFractionDigits(1);
            fmt.setMaximumFractionDigits(1);

            if (site instanceof Industry ind) {
                double rate = ind.getProductionRate();
                rateValueLabel.setText(fmt.format(rate) + " egység / mp");
                statusTextLabel.setText("Állapot: " + ind.getProductionStatusText());
                statusDot.setDotColor(rate > 0.0 ? RATE_ACTIVE_COLOR : RATE_STOPPED_COLOR);
            } else if (site instanceof City city) {
                double rate = city.getProductionRate();
                double maxRate = city.getMaxProductionRate();
                rateValueLabel.setText(fmt.format(rate) + " / " + fmt.format(maxRate) + " utas / mp");
                String status = city.getProductionStatusText();
                statusTextLabel.setText("Állapot: " + status);
                if (rate <= 0.0) {
                    statusDot.setDotColor(RATE_STOPPED_COLOR);
                } else if (status.startsWith("Aktív")) {
                    statusDot.setDotColor(RATE_ACTIVE_COLOR);
                } else {
                    statusDot.setDotColor(RATE_PARTIAL_COLOR);
                }
            }

            revalidate();
            repaint();
        }
    }

    private static final class CargoRow {
        final Cargo cargo;
        final boolean isProducer;
        final JPanel panel;
        final CargoBar bar;
        final JLabel countLabel;

        CargoRow(Cargo cargo, String displayName, Color barColor, boolean isProducer) {
            this.cargo = cargo;
            this.isProducer = isProducer;
            this.panel = new JPanel(new GridBagLayout());
            this.panel.setOpaque(false);
            this.panel.setAlignmentX(Component.LEFT_ALIGNMENT);

            Icon icon = CargoVisuals.createIcon(cargo, 18);
            JLabel nameLabel = new JLabel(displayName, icon, SwingConstants.LEFT);
            nameLabel.setIconTextGap(6);
            nameLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            nameLabel.setForeground(new Color(35, 40, 48));
            nameLabel.setPreferredSize(new Dimension(155, 20));

            this.bar = new CargoBar(barColor);
            this.bar.setPreferredSize(new Dimension(130, 14));

            this.countLabel = new JLabel("0 / 0", SwingConstants.RIGHT);
            this.countLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
            this.countLabel.setForeground(new Color(55, 62, 72));
            this.countLabel.setPreferredSize(new Dimension(56, 18));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridy = 0;
            gbc.insets = new Insets(1, 0, 1, 8);
            gbc.anchor = GridBagConstraints.WEST;

            gbc.gridx = 0;
            gbc.weightx = 0;
            gbc.fill = GridBagConstraints.NONE;
            panel.add(nameLabel, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(bar, gbc);

            gbc.gridx = 2;
            gbc.weightx = 0;
            gbc.insets = new Insets(1, 0, 1, 0);
            gbc.fill = GridBagConstraints.NONE;
            gbc.anchor = GridBagConstraints.EAST;
            panel.add(countLabel, gbc);
        }

        void update(int current, int max) {
            int safeMax = Math.max(1, max);
            bar.setRatio((double) current / safeMax);
            countLabel.setText(current + " / " + max);
        }
    }

    private static final class CargoBar extends JPanel {
        private final Color fillColor;
        private double ratio;

        CargoBar(Color fillColor) {
            this.fillColor = fillColor;
            setOpaque(false);
        }

        void setRatio(double ratio) {
            this.ratio = Math.max(0.0, Math.min(1.0, ratio));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D gr = (Graphics2D) g.create();
            try {
                gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                gr.setColor(new Color(48, 54, 62));
                gr.fillRoundRect(0, 0, w - 1, h - 1, 6, 6);

                int fillW = (int) Math.round((w - 2) * ratio);
                if (fillW > 0) {
                    gr.setColor(fillColor);
                    gr.fillRoundRect(1, 1, fillW, h - 2, 5, 5);
                }

                gr.setColor(new Color(30, 34, 40));
                gr.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);
            } finally {
                gr.dispose();
            }
        }
    }

    private static final class StatusDot extends JPanel {
        private Color dotColor = RATE_STOPPED_COLOR;

        StatusDot() {
            setOpaque(false);
            setPreferredSize(new Dimension(11, 11));
            setMinimumSize(new Dimension(11, 11));
            setMaximumSize(new Dimension(11, 11));
        }

        void setDotColor(Color color) {
            this.dotColor = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D gr = (Graphics2D) g.create();
            try {
                gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                gr.setColor(dotColor);
                gr.fillOval(1, 1, 9, 9);
                gr.setColor(dotColor.darker());
                gr.drawOval(1, 1, 9, 9);
            } finally {
                gr.dispose();
            }
        }
    }

    private static Icon createSmoothThumbnail(Image source, int size) {
        BufferedImage thumb = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = thumb.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source, 0, 0, size, size, null);
        } finally {
            g.dispose();
        }
        return new ImageIcon(thumb);
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
