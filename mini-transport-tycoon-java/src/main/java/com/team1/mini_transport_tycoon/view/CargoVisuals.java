package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CargoVisuals {
    public static final Color PRODUCER_BAR_COLOR = new Color(55, 205, 85);

    private static final Map<String, Icon> ICON_CACHE = new ConcurrentHashMap<>();

    private CargoVisuals() {
    }

    public static String getDisplayName(Cargo cargo) {
        if (cargo == null) return "";
        return switch (cargo) {
            case PASSENGER -> "Utasok";
            case IRON -> "Vasérc";
            case WOOD -> "Faanyag";
            case STEEL -> "Acél";
            case PAPER -> "Papír";
            case TOOLS -> "Szerszámok";
        };
    }

    public static String getConsumerDisplayName(Cargo cargo) {
        if (cargo == Cargo.PASSENGER) {
            return "Munkások";
        }
        return getDisplayName(cargo);
    }

    public static Color getConsumerBarColor(Cargo cargo) {
        if (cargo == null) return Color.GRAY;
        return switch (cargo) {
            case PASSENGER -> new Color(70, 155, 245);
            case IRON -> new Color(210, 100, 60);
            case WOOD -> new Color(185, 130, 65);
            case STEEL -> new Color(150, 175, 205);
            case PAPER -> new Color(235, 235, 240);
            case TOOLS -> new Color(245, 185, 50);
        };
    }

    public static Icon createIcon(Cargo cargo, int size) {
        int clampedSize = Math.max(8, size);
        String key = (cargo != null ? cargo.name() : "NULL") + "_" + clampedSize;
        return ICON_CACHE.computeIfAbsent(key, k -> {
            BufferedImage img = new BufferedImage(clampedSize, clampedSize, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            try {
                drawCargoIcon(g, cargo, 0, 0, clampedSize);
            } finally {
                g.dispose();
            }
            return new ImageIcon(img);
        });
    }

    public static void drawCargoIcon(Graphics2D parentG, Cargo cargo, int x, int y, int size) {
        if (cargo == null || size <= 0) return;
        Graphics2D g = (Graphics2D) parentG.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            double s = size;
            float strokeW = Math.max(1.0f, (float) (s * 0.08));
            g.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (cargo) {
                case PASSENGER -> drawPassengerIcon(g, s);
                case IRON -> drawIronIcon(g, s);
                case WOOD -> drawWoodIcon(g, s);
                case STEEL -> drawSteelIcon(g, s);
                case PAPER -> drawPaperIcon(g, s);
                case TOOLS -> drawToolsIcon(g, s);
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawPassengerIcon(Graphics2D g, double s) {
        Ellipse2D head = new Ellipse2D.Double(0.32 * s, 0.10 * s, 0.36 * s, 0.36 * s);
        Arc2D body = new Arc2D.Double(0.16 * s, 0.48 * s, 0.68 * s, 0.72 * s, 0, 180, Arc2D.CHORD);
        Color fill = new Color(110, 190, 255);
        Color outline = new Color(25, 48, 82);
        g.setColor(fill);
        g.fill(body);
        g.fill(head);
        g.setColor(outline);
        g.draw(body);
        g.draw(head);
    }

    private static void drawIronIcon(Graphics2D g, double s) {
        Path2D rock = new Path2D.Double();
        rock.moveTo(0.16 * s, 0.76 * s);
        rock.lineTo(0.12 * s, 0.46 * s);
        rock.lineTo(0.38 * s, 0.16 * s);
        rock.lineTo(0.74 * s, 0.22 * s);
        rock.lineTo(0.88 * s, 0.56 * s);
        rock.lineTo(0.68 * s, 0.84 * s);
        rock.closePath();

        Path2D oreFacet = new Path2D.Double();
        oreFacet.moveTo(0.16 * s, 0.48 * s);
        oreFacet.lineTo(0.38 * s, 0.18 * s);
        oreFacet.lineTo(0.64 * s, 0.40 * s);
        oreFacet.lineTo(0.42 * s, 0.62 * s);
        oreFacet.closePath();

        Path2D glint = new Path2D.Double();
        glint.moveTo(0.56 * s, 0.54 * s);
        glint.lineTo(0.76 * s, 0.46 * s);
        glint.lineTo(0.66 * s, 0.72 * s);
        glint.closePath();

        g.setColor(new Color(120, 95, 90));
        g.fill(rock);
        g.setColor(new Color(220, 102, 58));
        g.fill(oreFacet);
        g.setColor(new Color(248, 175, 115));
        g.fill(glint);
        g.setColor(new Color(48, 30, 24));
        g.draw(rock);
    }

    private static void drawWoodIcon(Graphics2D g, double s) {
        double r = 0.21 * s;
        drawSingleLog(g, 0.30 * s, 0.68 * s, r);
        drawSingleLog(g, 0.70 * s, 0.68 * s, r);
        drawSingleLog(g, 0.50 * s, 0.34 * s, r);
    }

    private static void drawSingleLog(Graphics2D g, double cx, double cy, double r) {
        Ellipse2D outer = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        double ir = r * 0.62;
        Ellipse2D inner = new Ellipse2D.Double(cx - ir, cy - ir, ir * 2, ir * 2);
        g.setColor(new Color(126, 74, 34));
        g.fill(outer);
        g.setColor(new Color(230, 186, 118));
        g.fill(inner);
        g.setColor(new Color(62, 34, 14));
        g.draw(outer);
    }

    private static void drawSteelIcon(Graphics2D g, double s) {
        Path2D beam = new Path2D.Double();
        beam.moveTo(0.14 * s, 0.16 * s);
        beam.lineTo(0.86 * s, 0.16 * s);
        beam.lineTo(0.86 * s, 0.32 * s);
        beam.lineTo(0.62 * s, 0.32 * s);
        beam.lineTo(0.62 * s, 0.68 * s);
        beam.lineTo(0.86 * s, 0.68 * s);
        beam.lineTo(0.86 * s, 0.84 * s);
        beam.lineTo(0.14 * s, 0.84 * s);
        beam.lineTo(0.14 * s, 0.68 * s);
        beam.lineTo(0.38 * s, 0.68 * s);
        beam.lineTo(0.38 * s, 0.32 * s);
        beam.lineTo(0.14 * s, 0.32 * s);
        beam.closePath();

        g.setColor(new Color(160, 188, 218));
        g.fill(beam);
        g.setColor(new Color(226, 240, 255));
        g.fill(new Rectangle2D.Double(0.16 * s, 0.18 * s, 0.68 * s, 0.09 * s));
        g.setColor(new Color(45, 62, 85));
        g.draw(beam);
    }

    private static void drawPaperIcon(Graphics2D g, double s) {
        Path2D sheet = new Path2D.Double();
        sheet.moveTo(0.20 * s, 0.12 * s);
        sheet.lineTo(0.62 * s, 0.12 * s);
        sheet.lineTo(0.82 * s, 0.32 * s);
        sheet.lineTo(0.82 * s, 0.88 * s);
        sheet.lineTo(0.20 * s, 0.88 * s);
        sheet.closePath();

        Path2D fold = new Path2D.Double();
        fold.moveTo(0.62 * s, 0.12 * s);
        fold.lineTo(0.62 * s, 0.32 * s);
        fold.lineTo(0.82 * s, 0.32 * s);
        fold.closePath();

        g.setColor(new Color(248, 250, 252));
        g.fill(sheet);
        g.setColor(new Color(190, 208, 226));
        g.fill(fold);
        g.setColor(new Color(115, 140, 170));
        g.draw(new java.awt.geom.Line2D.Double(0.32 * s, 0.46 * s, 0.68 * s, 0.46 * s));
        g.draw(new java.awt.geom.Line2D.Double(0.32 * s, 0.64 * s, 0.68 * s, 0.64 * s));
        g.setColor(new Color(55, 72, 95));
        g.draw(sheet);
        g.draw(fold);
    }

    private static void drawToolsIcon(Graphics2D g, double s) {
        g.rotate(-Math.PI / 4.0, 0.5 * s, 0.5 * s);
        Area wrench = new Area(new RoundRectangle2D.Double(0.30 * s, 0.41 * s, 0.58 * s, 0.18 * s, 0.14 * s, 0.14 * s));
        wrench.add(new Area(new Ellipse2D.Double(0.10 * s, 0.28 * s, 0.36 * s, 0.44 * s)));
        wrench.subtract(new Area(new Rectangle2D.Double(0.06 * s, 0.41 * s, 0.22 * s, 0.18 * s)));

        g.setColor(new Color(248, 198, 52));
        g.fill(wrench);
        g.setColor(new Color(72, 50, 14));
        g.draw(wrench);
    }
}
