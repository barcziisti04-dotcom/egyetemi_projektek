package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Game;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.timer.Timer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

public class Minimap extends JPanel {
    private final Game game;
    private final JScrollPane mainScrollPane;
    private final int mapWidth = 200; // A minimap fix szélessége pixelben
    private int mapHeight;
    private double scaleX;
    private double scaleY;
    private BufferedImage terrainCache = null;
    private long cachedSignature = Long.MIN_VALUE;

    public Minimap(Game game, JScrollPane mainScrollPane) {
        this.game = game;
        this.mainScrollPane = mainScrollPane;

        // A minimap csak akkor rajzolódik újra, ha a térkép változott vagy a nézet elmozdult
        Timer.getInstance().addTickFunction(this::onGameTick);
        mainScrollPane.getViewport().addChangeListener(e -> repaint());

        // Kiszámoljuk az arányokat a pálya mérete alapján
        if (game.isLevelLoaded()) {
            mapHeight = (int) ((double) mapWidth / game.getLevelCols() * game.getLevelRows());
        } else {
            mapHeight = 150;
        }

        setPreferredSize(new Dimension(mapWidth, mapHeight));
        setMinimumSize(new Dimension(mapWidth, mapHeight));
        setMaximumSize(new Dimension(mapWidth, mapHeight));
        setBackground(Color.BLACK);
        setBorder(BorderFactory.createLineBorder(Color.GRAY, 2));

        // Navigáció: kattintás vagy húzás a minimapon
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                navigateTo(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                navigateTo(e.getX(), e.getY());
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    private void navigateTo(int mouseX, int mouseY) {
        if (!game.isLevelLoaded()) return;

        // Kiszámoljuk, hogy a kattintás melyik oszlopra/sorra esik
        int col = (int) (mouseX / scaleX);
        int row = (int) (mouseY / scaleY);

        // Lekorlátozzuk a pálya határaira
        col = Math.max(0, Math.min(game.getLevelCols() - 1, col));
        row = Math.max(0, Math.min(game.getLevelRows() - 1, row));

        // Megkeressük a fő játéktáblát a ScrollPane-ben
        JViewport viewport = mainScrollPane.getViewport();
        Component view = viewport.getView();

        if (view instanceof Board board) {
            int tileW = board.getPreferredSize().width / game.getLevelCols();
            int tileH = board.getPreferredSize().height / game.getLevelRows();

            // Kiszámoljuk a cél koordinátákat a nagy táblán
            int targetX = col * tileW;
            int targetY = row * tileH;

            // Középre igazítjuk a nézetet a kattintott pontra
            int viewWidth = viewport.getExtentSize().width;
            int viewHeight = viewport.getExtentSize().height;

            int scrollX = targetX - (viewWidth / 2);
            int scrollY = targetY - (viewHeight / 2);

            // Ne scrollozzunk túl a határokon
            scrollX = Math.max(0, Math.min(board.getPreferredSize().width - viewWidth, scrollX));
            scrollY = Math.max(0, Math.min(board.getPreferredSize().height - viewHeight, scrollY));

            viewport.setViewPosition(new Point(scrollX, scrollY));
        }
    }

    private void onGameTick() {
        if (!game.isLevelLoaded()) {
            if (terrainCache != null) {
                terrainCache = null;
                cachedSignature = Long.MIN_VALUE;
                repaint();
            }
            return;
        }
        long sig = computeSignature();
        if (sig != cachedSignature) {
            repaint();
        }
    }

    private long computeSignature() {
        if (!game.isLevelLoaded()) return 0L;
        int cols = game.getLevelCols();
        int rows = game.getLevelRows();
        long h = 17L;
        h = 31L * h + System.identityHashCode(game.gameLevel);
        h = 31L * h + getWidth();
        h = 31L * h + getHeight();
        h = 31L * h + cols;
        h = 31L * h + rows;
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                h = 31L * h + game.getItem(y, x).ordinal();
            }
        }
        return h;
    }

    private void ensureTerrainCache() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long sig = computeSignature();
        if (terrainCache != null && terrainCache.getWidth() == w && terrainCache.getHeight() == h && sig == cachedSignature) {
            return;
        }

        if (terrainCache == null || terrainCache.getWidth() != w || terrainCache.getHeight() != h) {
            terrainCache = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        }

        int cols = game.getLevelCols();
        int rows = game.getLevelRows();
        scaleX = (double) w / cols;
        scaleY = (double) h / rows;

        Graphics2D tg = terrainCache.createGraphics();
        try {
            tg.setColor(Color.BLACK);
            tg.fillRect(0, 0, w, h);
            for (int y = 0; y < rows; y++) {
                for (int x = 0; x < cols; x++) {
                    LevelItem item = game.getItem(y, x);
                    switch (item) {
                        case EMPTY -> tg.setColor(new Color(145, 195, 85)); // Fű
                        case WATER -> tg.setColor(new Color(85, 145, 195)); // Víz
                        case CITY -> tg.setColor(Color.LIGHT_GRAY);
                        case INDUSTRY -> tg.setColor(new Color(139, 69, 19)); // Barna
                        case GARAGE -> tg.setColor(Color.ORANGE);
                        case FOREST -> tg.setColor(new Color(34, 139, 34)); // Sötétzöld
                        case ROAD, STATION -> tg.setColor(Color.DARK_GRAY);
                        default -> tg.setColor(Color.BLACK);
                    }
                    int drawX = (int) (x * scaleX);
                    int drawY = (int) (y * scaleY);
                    int drawW = (int) Math.ceil(scaleX);
                    int drawH = (int) Math.ceil(scaleY);
                    tg.fillRect(drawX, drawY, drawW, drawH);
                }
            }
        } finally {
            tg.dispose();
        }
        cachedSignature = sig;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (!game.isLevelLoaded()) return;

        Graphics2D gr = (Graphics2D) g;
        int cols = game.getLevelCols();
        int rows = game.getLevelRows();
        scaleX = (double) getWidth() / cols;
        scaleY = (double) getHeight() / rows;

        ensureTerrainCache();
        if (terrainCache != null) {
            gr.drawImage(terrainCache, 0, 0, null);
        }

        // 2. Az aktuális kamera (nézet) keretének kirajzolása
        JViewport viewport = mainScrollPane.getViewport();
        Rectangle viewRect = viewport.getViewRect();
        Component view = viewport.getView();

        if (view instanceof Board board) {
            double boardWidth = board.getPreferredSize().getWidth();
            double boardHeight = board.getPreferredSize().getHeight();

            // Kiszámoljuk a keret arányos pozícióját és méretét a minimapon
            int viewX = (int) (viewRect.x / boardWidth * getWidth());
            int viewY = (int) (viewRect.y / boardHeight * getHeight());
            int viewW = (int) (viewRect.width / boardWidth * getWidth());
            int viewH = (int) (viewRect.height / boardHeight * getHeight());

            gr.setColor(Color.RED);
            gr.setStroke(new BasicStroke(2));
            gr.drawRect(viewX, viewY, viewW, viewH);
        }
    }
}
