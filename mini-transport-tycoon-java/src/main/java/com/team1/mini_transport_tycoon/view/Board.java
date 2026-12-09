package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Bridge;
import com.team1.mini_transport_tycoon.model.ChangingObject;
import com.team1.mini_transport_tycoon.model.City;
import com.team1.mini_transport_tycoon.model.Consumer;
import com.team1.mini_transport_tycoon.model.Game;
import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.Industry;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.MoneyEvent;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.Producer;
import com.team1.mini_transport_tycoon.model.Site;
import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.timer.Timer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.swing.JPanel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class Board extends JPanel {
    private static final double GARAGE_HEIGHT_SCALE = 1.75;
    private static final double INDUSTRY_HEIGHT_SCALE = 1.38;

    private final Game game;
    private final Image garage_img;
    private final VehicleSpriteManager spriteManager;
    private final CitySpriteManager citySpriteManager;
    private final IndustrySpriteManager industrySpriteManager;
    private final ForestSpriteManager forestSpriteManager;
    private final BridgeVisual bridgeVisual;
    private double scale;
    private int tileW;
    private int tileH;

    private final int base_tile_w = 32; 
    private final int base_tile_h = 32;
    private Vehicle selectedVehicle = null;
    private Site selectedSite = null;
    private final Map<Site, Rectangle> siteHudBounds = new LinkedHashMap<>();
    private final Map<Integer, Rectangle> lastVehicleBounds = new HashMap<>();
    private final Map<Integer, Direction> lastVehicleDirections = new HashMap<>();
    private final VehicleVisualTracker vehicleTracker = new VehicleVisualTracker();
    private GameLevel trackedLevel = null;
    private final Map<Site, Long> lastSiteStatusHashes = new HashMap<>();

    private BufferedImage terrainCache = null;
    private boolean terrainDirty = true;
    private long cachedTerrainSignature = Long.MIN_VALUE;
    private List<StructureSprite> sortedStructures = List.of();
    private Map<Integer, List<StructureSprite>> structuresByBottomRow = Map.of();

    private record StructureSprite(
            int bottomY,
            int sortX,
            Rectangle bounds,
            Object target,
            BufferedImage cachedImg,
            Image fallbackImg,
            com.team1.mini_transport_tycoon.model.Forest.ForestField forestField,
            Position tilePos
    ) {}

    private int scaledForTileW = -1;
    private int scaledForTileH = -1;
    private BufferedImage scaledGarageImg = null;
    private final Map<Integer, BufferedImage> scaledCityImages = new HashMap<>();
    private final Map<Integer, BufferedImage> scaledTreeImages = new HashMap<>();
    private final Map<Cargo, BufferedImage> scaledIndustryImages = new EnumMap<>(Cargo.class);

    private boolean bridgePreviewActive = false;
    private Position bridgePreviewPos = null;
    private int bridgePreviewLength = Bridge.SHORT_LENGTH;
    private boolean bridgePreviewHorizontal = true;
    private List<Position> routePreview = null; // szerkesztés alatt álló útvonal, ezt jelöljük a jármű útvonala helyett

    // Építési előnézet (út, megálló): az építhető mezők áttetszően, a nem építhetők pirosan, mellette felirat
    private static final Color PREVIEW_OK = new Color(60, 200, 60, 110);
    private static final Color PREVIEW_ROAD = new Color(65, 65, 65, 150);
    private static final Color PREVIEW_BAD = new Color(220, 40, 40, 120);
    private static final int MESSAGE_MILLIS = 2500;
    private List<Position> previewOk = List.of();
    private List<Position> previewBad = List.of();
    private boolean previewAsRoad = false;
    private String previewLabel = null;
    private Color previewLabelColor = Color.WHITE;
    private Point previewLabelAt = null;
    private String message = null;
    private Point messageAt = null;
    private final javax.swing.Timer messageTimer;

    // Bevételi feliratok („+$összeg”): a jármű fölött felfelé úsznak és elhalványulnak
    private static final long INCOME_LABEL_MILLIS = 1500;
    private record IncomeLabel(Position position, int amount, long createdAt) {}
    private final List<IncomeLabel> incomeLabels = new ArrayList<>();

    public Board(Game g) throws IOException {
        game = g;
        Timer timer = Timer.getInstance();
        timer.addAnimationFunction(this::onAnimationFrame);
        timer.addTickFunction(this::onGameTick);
        scale = 1.0;
        tileW = (int) (base_tile_w * scale);
        tileH = (int) (base_tile_h * scale);

        industrySpriteManager = new IndustrySpriteManager();
        garage_img = ResourceLoader.loadImage("garage.png");
        
        spriteManager = new VehicleSpriteManager();
        citySpriteManager = new CitySpriteManager();
        forestSpriteManager = new ForestSpriteManager();
        bridgeVisual = new BridgeVisual();

        // Az üzenet szünet alatt is eltűnjön, amikor az animációs timer nem rajzol újra
        messageTimer = new javax.swing.Timer(MESSAGE_MILLIS, e -> {
            message = null;
            repaint();
        });
        messageTimer.setRepeats(false);
    }

    // asRoad: az építhető mezők útszínnel látsak (útépítés), különben zölden (megálló)
    public void setBuildPreview(List<Position> ok, List<Position> bad, boolean asRoad,
                                String label, Color labelColor, Point labelAt) {
        this.previewOk = ok;
        this.previewBad = bad;
        this.previewAsRoad = asRoad;
        this.previewLabel = label;
        this.previewLabelColor = labelColor;
        this.previewLabelAt = labelAt;
        repaint();
    }

    public void clearBuildPreview() {
        setBuildPreview(List.of(), List.of(), false, null, Color.WHITE, null);
    }

    // Rövid ideig látható üzenet az egér mellett (pl. „Nincs elég pénz”)
    public void showMessage(String text, Point at) {
        this.message = text;
        this.messageAt = at;
        messageTimer.restart();
        repaint();
    }

    public void setSelectedVehicle(Vehicle v) {
        if (this.selectedVehicle != v) {
            this.selectedVehicle = v;
            repaint();
        }
    }

    public Vehicle getSelectedVehicle() {
        return selectedVehicle;
    }

    public void setSelectedSite(Site site) {
        if (this.selectedSite != site) {
            this.selectedSite = site;
            this.terrainDirty = true;
            repaint();
        }
    }

    public Site getSelectedSite() {
        return selectedSite;
    }

    public Optional<Site> getSiteHudAt(int mouseX, int mouseY) {
        for (Map.Entry<Site, Rectangle> entry : siteHudBounds.entrySet()) {
            if (entry.getValue().contains(mouseX, mouseY)) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    public Image getSitePreviewImage(Site site) {
        if (site instanceof Industry ind) {
            return industrySpriteManager.getIndustryImage(ind);
        }
        if (site instanceof City city) {
            int type = city.getBuildingTypes().values().stream().findFirst().orElse(1);
            return citySpriteManager.getBuildingImage(type);
        }
        return null;
    }

    public void setBridgePreview(boolean active, int length, boolean horizontal) {
        this.bridgePreviewActive = active;
        this.bridgePreviewLength = length;
        this.bridgePreviewHorizontal = horizontal;
        repaint();
    }

    public void setBridgePreviewPos(Position pos) {
        this.bridgePreviewPos = pos;
        repaint();
    }

    public void setRoutePreview(List<Position> routePreview) {
        this.routePreview = routePreview;
        repaint();
    }

    public boolean setScale(double scale) {
        this.scale = scale;
        tileW = (int) (base_tile_w * scale);
        tileH = (int) (base_tile_h * scale);
        this.terrainDirty = true;
        return refresh();
    }

    public boolean refresh() {
        if (!game.isLevelLoaded()) return false;
        
        int cols = game.getLevelCols();
        int rows = game.getLevelRows();
        
        int width = cols * tileW;
        int height = rows * tileH;
        
        Dimension dim = new Dimension(width, height);
        setPreferredSize(dim);
        setMaximumSize(dim);
        setSize(dim);
        terrainDirty = true;
        lastVehicleBounds.clear();
        lastVehicleDirections.clear();
        if (game.gameLevel != trackedLevel) {
            vehicleTracker.clear();
            incomeLabels.clear();
            trackedLevel = game.gameLevel;
        }
        lastSiteStatusHashes.clear();
        repaint();
        return true;
    }

    public Position getGridPosition(int mouseX, int mouseY) {
        if (!game.isLevelLoaded()) return new Position(0, 0);
        
        int x = mouseX / tileW;
        int y = mouseY / tileH;
        
        return new Position(x, y);
    }

    private boolean isRoad(int x, int y) {
        if (x < 0 || x >= game.getLevelCols() || y < 0 || y >= game.getLevelRows()) return false;
        LevelItem item = game.getItem(y, x);
        return item == LevelItem.ROAD || item == LevelItem.STATION;
    }

    private boolean isConnectedRoad(int x1, int y1, int x2, int y2) {
        if (!isRoad(x2, y2)) return false;
        if (game.gameLevel == null) return true;
        return game.gameLevel.canMoveBetween(new Position(x1, y1), new Position(x2, y2));
    }

    private void onAnimationFrame() {
        if (!game.isLevelLoaded() || game.gameLevel == null) {
            lastVehicleBounds.clear();
            lastVehicleDirections.clear();
            vehicleTracker.clear();
            incomeLabels.clear();
            trackedLevel = null;
            return;
        }
        if (game.gameLevel != trackedLevel) {
            vehicleTracker.clear();
            lastVehicleBounds.clear();
            lastVehicleDirections.clear();
            incomeLabels.clear();
            trackedLevel = game.gameLevel;
        }
        if (!incomeLabels.isEmpty()) {
            long now = System.currentTimeMillis();
            for (IncomeLabel label : incomeLabels) {
                repaint(incomeLabelBounds(label, now));
            }
            // A lejárt feliratok helyét még egyszer újrarajzoltuk, most eltávolíthatók
            incomeLabels.removeIf(label -> now - label.createdAt() > INCOME_LABEL_MILLIS);
        }
        int tickDelay = Timer.getInstance().getGameTimerDelay();
        double framesPerTick = Math.max(1.0, tickDelay / (1000.0 / 60.0));
        List<Vehicle> vehicles = game.gameLevel.getVehicles();
        Set<Integer> activeIds = new HashSet<>(vehicles.size());

        for (Vehicle v : vehicles) {
            activeIds.add(v.id);
            vehicleTracker.updateVehicle(v, framesPerTick);

            Position pos = v.getPosition();
            boolean insideGarage = isInsideGarage(v, pos);
            Rectangle newBounds = insideGarage ? null : computeVehicleBounds(v.visualX, v.visualY);
            Direction newDir = insideGarage ? null : vehicleTracker.getVisualDirection(v);
            Rectangle oldBounds = lastVehicleBounds.get(v.id);
            Direction oldDir = lastVehicleDirections.get(v.id);

            if (!java.util.Objects.equals(oldBounds, newBounds) || oldDir != newDir) {
                if (oldBounds != null && newBounds != null) {
                    Rectangle dirty = oldBounds.union(newBounds);
                    repaint(dirty.x, dirty.y, dirty.width, dirty.height);
                } else {
                    Rectangle dirty = newBounds != null ? newBounds : oldBounds;
                    if (dirty != null) {
                        repaint(dirty.x, dirty.y, dirty.width, dirty.height);
                    }
                }
            }
            if (newBounds != null) {
                lastVehicleBounds.put(v.id, newBounds);
                lastVehicleDirections.put(v.id, newDir);
            } else {
                lastVehicleBounds.remove(v.id);
                lastVehicleDirections.remove(v.id);
            }
        }

        vehicleTracker.retainAll(activeIds);
        lastVehicleBounds.entrySet().removeIf(entry -> {
            if (!activeIds.contains(entry.getKey())) {
                Rectangle old = entry.getValue();
                if (old != null) {
                    repaint(old.x, old.y, old.width, old.height);
                }
                lastVehicleDirections.remove(entry.getKey());
                return true;
            }
            return false;
        });
    }

    private void onGameTick() {
        if (!game.isLevelLoaded() || game.gameLevel == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (MoneyEvent event : game.gameLevel.takeMoneyEvents()) {
            incomeLabels.add(new IncomeLabel(event.position(), event.amount(), now));
        }
        long sig = computeTerrainSignature();
        if (sig != cachedTerrainSignature) {
            terrainDirty = true;
            updateSiteStatusSnapshots();
            repaint();
            return;
        }

        for (ChangingObject obj : game.gameLevel.getChangingObjects()) {
            if (obj instanceof Site site) {
                long statusHash = computeSiteStatusHash(site);
                Long prev = lastSiteStatusHashes.get(site);
                if (prev == null || prev != statusHash) {
                    lastSiteStatusHashes.put(site, statusHash);
                    Rectangle pillBounds = siteHudBounds.get(site);
                    if (pillBounds != null) {
                        repaint(pillBounds.x - 2, pillBounds.y - 2, pillBounds.width + 4, pillBounds.height + 4);
                    } else {
                        repaint();
                    }
                }
            }
        }
    }

    private void updateSiteStatusSnapshots() {
        if (game.gameLevel == null) return;
        for (ChangingObject obj : game.gameLevel.getChangingObjects()) {
            if (obj instanceof Site site) {
                lastSiteStatusHashes.put(site, computeSiteStatusHash(site));
            }
        }
    }

    private long computeSiteStatusHash(Site site) {
        long h = 17L;
        if (site instanceof Industry ind) {
            h = 31L * h + ind.getStock();
            h = 31L * h + ind.getDelivered(Cargo.PASSENGER);
            h = 31L * h + ind.getDelivered(ind.getRawMaterial());
        } else if (site instanceof City city) {
            h = 31L * h + city.getStock();
            for (Cargo c : City.CONSUMED_GOODS) {
                h = 31L * h + city.getDelivered(c);
            }
        }
        return h;
    }

    private long computeTerrainSignature() {
        if (!game.isLevelLoaded() || game.gameLevel == null) {
            return 0L;
        }
        int cols = game.getLevelCols();
        int rows = game.getLevelRows();
        long h = 17L;
        h = 31L * h + System.identityHashCode(game.gameLevel);
        h = 31L * h + tileW;
        h = 31L * h + tileH;
        h = 31L * h + System.identityHashCode(selectedSite);
        h = 31L * h + game.gameLevel.getBridges().size();
        List<ChangingObject> objs = game.gameLevel.getChangingObjects();
        h = 31L * h + objs.size();

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                h = 31L * h + game.getItem(y, x).ordinal();
            }
        }
        for (ChangingObject obj : objs) {
            if (obj instanceof City city) {
                h = 31L * h + city.getBuildingTypes().size();
            } else if (obj instanceof com.team1.mini_transport_tycoon.model.Forest forest) {
                Map<Position, com.team1.mini_transport_tycoon.model.Forest.ForestField> fields = forest.getForestFields();
                h = 31L * h + fields.size();
                for (com.team1.mini_transport_tycoon.model.Forest.ForestField ff : fields.values()) {
                    h = 31L * h + ff.getTreeCount();
                }
            }
        }
        return h;
    }

    private void ensureScaledSprites() {
        if (scaledForTileW == tileW && scaledForTileH == tileH) {
            return;
        }
        scaledGarageImg = prescaleImage(
                garage_img,
                (int) Math.round(tileW * GARAGE_HEIGHT_SCALE),
                (int) Math.round(tileH * GARAGE_HEIGHT_SCALE)
        );
        scaledCityImages.clear();
        int cityW = (int) (tileW * 3.0);
        int cityH = (int) (tileH * 3.0);
        for (int type = 1; type <= City.MAX_BUILDING_TYPE; type++) {
            Image img = citySpriteManager.getBuildingImage(type);
            if (img != null) {
                scaledCityImages.put(type, prescaleImage(img, cityW, cityH));
            }
        }

        scaledTreeImages.clear();
        int subW = tileW / 3;
        int subH = tileH / 3;
        int treeW = subW * 2;
        int treeH = subH * 2;
        for (int type = 1; type <= com.team1.mini_transport_tycoon.model.Forest.ForestField.TREE_TYPE_COUNT; type++) {
            Image img = forestSpriteManager.getTreeImage(type);
            if (img != null) {
                scaledTreeImages.put(type, prescaleImage(img, treeW, treeH));
            }
        }

        scaledIndustryImages.clear();
        int indW = (int) Math.round(tileW * 2 * INDUSTRY_HEIGHT_SCALE);
        int indH = (int) Math.round(tileH * 2 * INDUSTRY_HEIGHT_SCALE);
        for (Industry.IndustryRecipe recipe : Industry.RECIPES) {
            Cargo produced = recipe.producedCargo();
            Image img = industrySpriteManager.getIndustryImage(produced);
            if (img != null) {
                scaledIndustryImages.put(produced, prescaleImage(img, indW, indH));
            }
        }

        scaledForTileW = tileW;
        scaledForTileH = tileH;
        terrainDirty = true;
    }

    private static BufferedImage prescaleImage(Image src, int w, int h) {
        if (src == null || w <= 0 || h <= 0) return null;
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return dst;
    }

    private void ensureTerrainCache() {
        int cols = game.getLevelCols();
        int rows = game.getLevelRows();
        int fullW = cols * tileW;
        int fullH = rows * tileH;
        if (fullW <= 0 || fullH <= 0) return;

        ensureScaledSprites();
        long sig = computeTerrainSignature();
        if (!terrainDirty && terrainCache != null
                && terrainCache.getWidth() == fullW
                && terrainCache.getHeight() == fullH
                && cachedTerrainSignature == sig) {
            return;
        }

        if (terrainCache == null || terrainCache.getWidth() != fullW || terrainCache.getHeight() != fullH) {
            terrainCache = new BufferedImage(fullW, fullH, BufferedImage.TYPE_INT_RGB);
        }

        Graphics2D tg = terrainCache.createGraphics();
        try {
            tg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            paintTerrainAndBuildings(tg, cols, rows, fullW, fullH);
        } finally {
            tg.dispose();
        }
        cachedTerrainSignature = sig;
        terrainDirty = false;
    }

    private void paintTerrainAndBuildings(Graphics2D gr, int cols, int rows, int fullW, int fullH) {
        Color grassColor = new Color(145, 195, 85);
        Color cityColor = new Color(180, 180, 180);
        Color roadColor = new Color(65, 65, 65);
        Color roadLineColor = new Color(240, 240, 240);
        Color waterColor = new Color(85, 145, 195);
        Color forestColor = new Color(34, 139, 34);

        gr.setColor(grassColor);
        gr.fillRect(0, 0, fullW, fullH);

        // Ha a híd vízre épült, alatta vizet rajzolunk, hogy a híd széleinél látszódjon
        if (game.gameLevel != null) {
            gr.setColor(waterColor);
            for (Bridge bridge : game.gameLevel.getBridges()) {
                for (Position p : bridge.getWaterPositions()) {
                    gr.fillRect(p.x * tileW, p.y * tileH, tileW, tileH);
                }
            }
        }

        // Háttér kiszínezése
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                LevelItem li = game.getItem(y, x);
                if (li == LevelItem.EMPTY) continue;

                int drawX = x * tileW;
                int drawY = y * tileH;
                int cx = drawX + tileW / 2;
                int cy = drawY + tileH / 2;

                if (li == LevelItem.CITY || li == LevelItem.INDUSTRY || li == LevelItem.GARAGE) {
                    gr.setColor(cityColor);
                    gr.fillRect(drawX, drawY, tileW, tileH);
                } else if (li == LevelItem.WATER) {
                    gr.setColor(waterColor);
                    gr.fillRect(drawX, drawY, tileW, tileH);
                } else if (li == LevelItem.FOREST) {
                    gr.setColor(forestColor);
                    gr.fillRect(drawX, drawY, tileW, tileH);
                } else if (li == LevelItem.ROAD || li == LevelItem.STATION) {
                    gr.setColor(roadColor);

                    int rw = (tileW * 3) / 8;
                    gr.fillRect(cx - rw, cy - rw, rw * 2, rw * 2);

                    if (isConnectedRoad(x, y, x + 1, y)) gr.fillRect(cx, cy - rw, tileW / 2, rw * 2);
                    if (isConnectedRoad(x, y, x - 1, y)) gr.fillRect(drawX, cy - rw, tileW / 2, rw * 2);
                    if (isConnectedRoad(x, y, x, y + 1)) gr.fillRect(cx - rw, cy, rw * 2, tileH / 2);
                    if (isConnectedRoad(x, y, x, y - 1)) gr.fillRect(cx - rw, drawY, rw * 2, tileH / 2);

                    gr.setColor(roadLineColor);
                    int lw = Math.max(1, tileW / 32);
                    if (isConnectedRoad(x, y, x + 1, y)) gr.fillRect(cx + tileW / 4, cy - lw, tileW / 4, lw * 2);
                    if (isConnectedRoad(x, y, x - 1, y)) gr.fillRect(drawX, cy - lw, tileW / 4, lw * 2);
                    if (isConnectedRoad(x, y, x, y + 1)) gr.fillRect(cx - lw, cy + tileH / 4, lw * 2, tileH / 4);
                    if (isConnectedRoad(x, y, x, y - 1)) gr.fillRect(cx - lw, drawY, lw * 2, tileH / 4);

                    if (li == LevelItem.STATION) {
                        gr.setColor(new Color(220, 180, 50));
                        boolean hasWest = isConnectedRoad(x, y, x - 1, y);
                        boolean hasEast = isConnectedRoad(x, y, x + 1, y);
                        boolean hasNorth = isConnectedRoad(x, y, x, y - 1);
                        boolean hasSouth = isConnectedRoad(x, y, x, y + 1);
                        boolean isVertical = (hasNorth || hasSouth) && !hasWest && !hasEast;

                        if (isVertical) {
                            int platformWidth = tileW / 2 - rw;
                            gr.fillRect(drawX, drawY, platformWidth, tileH);
                            gr.fillRect(cx + rw, drawY, platformWidth, tileH);
                        } else {
                            int platformHeight = tileH / 2 - rw;
                            gr.fillRect(drawX, drawY, tileW, platformHeight);
                            gr.fillRect(drawX, cy + rw, tileW, platformHeight);
                        }

                        gr.setColor(Color.DARK_GRAY);
                        if (isVertical) {
                            gr.drawRect(drawX, drawY, tileW / 2 - rw, tileH);
                            gr.drawRect(cx + rw, drawY, tileW / 2 - rw, tileH);
                        } else {
                            gr.drawRect(drawX, drawY, tileW, tileH / 2 - rw);
                            gr.drawRect(drawX, cy + rw, tileW, tileH / 2 - rw);
                        }
                    }
                }
            }
        }

        // Megépített hidak kirajzolása a BridgeVisual osztállyal
        if (game.gameLevel != null) {
            for (Bridge bridge : game.gameLevel.getBridges()) {
                bridgeVisual.drawBridge(gr, bridge, tileW, tileH);
            }
        }

        // Egységes 2.5D mélységi sorrend: minden magasabb struktúrát (garázs, város, erdő, üzem)
        // felülről lefelé (bottomY, majd sortX) gyűjtünk össze és rajzolunk ki.
        List<StructureSprite> structures = new ArrayList<>();

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                LevelItem li = game.getItem(y, x);
                if (li == LevelItem.GARAGE && scaledGarageImg != null) {
                    int drawX = x * tileW;
                    int drawY = y * tileH;
                    int cx = drawX + tileW / 2;
                    int imgW = scaledGarageImg.getWidth();
                    int imgH = scaledGarageImg.getHeight();
                    Rectangle bounds = new Rectangle(cx - imgW / 2, drawY + tileH - imgH, imgW, imgH);
                    Position gPos = new Position(x, y);
                    Object garageTarget = game.gameLevel != null
                            ? game.gameLevel.getGarageAt(gPos).orElse(null)
                            : null;
                    structures.add(new StructureSprite(y, x, bounds, garageTarget, scaledGarageImg, garage_img, null, gPos));
                }
            }
        }

        if (game.gameLevel != null) {
            int subW = tileW / 3;
            int subH = tileH / 3;
            int treeW = subW * 2;
            int treeH = subH * 2;

            for (ChangingObject obj : game.gameLevel.getChangingObjects()) {
                if (obj instanceof City city) {
                    if (city == selectedSite) {
                        drawCitySelectionHighlight(gr, city);
                    }
                    Map<Position, Integer> buildingTypes = city.getBuildingTypes();
                    for (Map.Entry<Position, Integer> entry : buildingTypes.entrySet()) {
                        Position p = entry.getKey();
                        BufferedImage img = scaledCityImages.get(entry.getValue());
                        if (img != null) {
                            int cx = p.x * tileW + tileW / 2;
                            int cy = p.y * tileH + tileH / 2;
                            Rectangle bounds = new Rectangle(cx - img.getWidth() / 2, cy + tileH / 2 - img.getHeight(),
                                    img.getWidth(), img.getHeight());
                            structures.add(new StructureSprite(p.y, p.x, bounds, city, img, null, null, p));
                        }
                    }
                } else if (obj instanceof com.team1.mini_transport_tycoon.model.Forest forest) {
                    Map<Position, com.team1.mini_transport_tycoon.model.Forest.ForestField> fields = forest.getForestFields();
                    for (Map.Entry<Position, com.team1.mini_transport_tycoon.model.Forest.ForestField> entry : fields.entrySet()) {
                        Position p = entry.getKey();
                        if (game.gameLevel.map.levelItemAt(p) != LevelItem.FOREST) continue;
                        int left = p.x * tileW + subW / 2 - treeW / 2;
                        int top = p.y * tileH + subH / 2 - treeH / 2;
                        int right = p.x * tileW + 2 * subW + subW / 2 + treeW / 2;
                        int bottom = p.y * tileH + 2 * subH + subH / 2 + treeH / 2;
                        Rectangle bounds = new Rectangle(left, top, Math.max(1, right - left), Math.max(1, bottom - top));
                        structures.add(new StructureSprite(p.y, p.x, bounds, null, null, null, entry.getValue(), p));
                    }
                } else if (obj instanceof Industry ind) {
                    List<Position> posList = ind.getPositions();
                    if (!posList.isEmpty()) {
                        int minX = posList.stream().mapToInt(p -> p.x).min().orElse(0);
                        int minY = posList.stream().mapToInt(p -> p.y).min().orElse(0);
                        int maxX = posList.stream().mapToInt(p -> p.x).max().orElse(minX);
                        int maxY = posList.stream().mapToInt(p -> p.y).max().orElse(minY);
                        int w = (maxX - minX + 1) * tileW;
                        int h = (maxY - minY + 1) * tileH;
                        int drawX = minX * tileW;
                        int drawY = minY * tileH;

                        gr.setColor(new Color(125, 130, 136));
                        gr.drawRect(drawX, drawY, w - 1, h - 1);

                        if (ind == selectedSite) {
                            Stroke prevStroke = gr.getStroke();
                            gr.setStroke(new BasicStroke(2.0f));
                            gr.setColor(new Color(255, 210, 45));
                            gr.drawRect(drawX + 1, drawY + 1, w - 3, h - 3);
                            gr.setStroke(prevStroke);
                        }

                        int spriteW = (int) Math.round(w * INDUSTRY_HEIGHT_SCALE);
                        int spriteH = (int) Math.round(h * INDUSTRY_HEIGHT_SCALE);
                        int spriteX = drawX + (w - spriteW) / 2;
                        int spriteY = drawY + h - spriteH;
                        BufferedImage cachedSprite = scaledIndustryImages.get(ind.getProducedCargo());
                        BufferedImage usableCached = (cachedSprite != null
                                && cachedSprite.getWidth() == spriteW
                                && cachedSprite.getHeight() == spriteH) ? cachedSprite : null;
                        Image fallback = usableCached == null ? industrySpriteManager.getIndustryImage(ind) : null;
                        Rectangle bounds = new Rectangle(spriteX, spriteY, spriteW, spriteH);
                        structures.add(new StructureSprite(maxY, minX, bounds, ind, usableCached, fallback, null, new Position(minX, maxY)));
                    }
                }
            }
        }

        structures.sort(Comparator.comparingInt(StructureSprite::bottomY).thenComparingInt(StructureSprite::sortX));
        Map<Integer, List<StructureSprite>> byRow = new HashMap<>();
        for (StructureSprite s : structures) {
            drawStructureSprite(gr, s);
            byRow.computeIfAbsent(s.bottomY(), k -> new ArrayList<>()).add(s);
        }
        this.sortedStructures = structures;
        this.structuresByBottomRow = byRow;
    }

    private void drawStructureSprite(Graphics2D gr, StructureSprite s) {
        if (s.forestField() != null) {
            int subW = tileW / 3;
            int subH = tileH / 3;
            int[][] trees = s.forestField().getTrees();
            Position p = s.tilePos();
            for (int ty = 0; ty < 3; ty++) {
                for (int tx = 0; tx < 3; tx++) {
                    int treeType = trees[tx][ty];
                    if (treeType > 0) {
                        BufferedImage img = scaledTreeImages.get(treeType);
                        if (img != null) {
                            int subCx = p.x * tileW + (tx * subW) + subW / 2;
                            int subCy = p.y * tileH + (ty * subH) + subH / 2;
                            gr.drawImage(img, subCx - img.getWidth() / 2, subCy - img.getHeight() / 2, null);
                        }
                    }
                }
            }
        } else if (s.cachedImg() != null) {
            gr.drawImage(s.cachedImg(), s.bounds().x, s.bounds().y, null);
        } else if (s.fallbackImg() != null) {
            gr.drawImage(s.fallbackImg(), s.bounds().x, s.bounds().y, s.bounds().width, s.bounds().height, null);
        }
    }

    public Optional<Object> getStructureAtPixel(int mouseX, int mouseY) {
        if (!game.isLevelLoaded()) return Optional.empty();
        if (terrainDirty || sortedStructures.isEmpty()) {
            ensureTerrainCache();
        }
        for (int i = sortedStructures.size() - 1; i >= 0; i--) {
            StructureSprite s = sortedStructures.get(i);
            if (s.target() == null || !s.bounds().contains(mouseX, mouseY)) {
                continue;
            }
            if (s.cachedImg() != null) {
                int lx = mouseX - s.bounds().x;
                int ly = mouseY - s.bounds().y;
                if (lx >= 0 && ly >= 0 && lx < s.cachedImg().getWidth() && ly < s.cachedImg().getHeight()) {
                    int alpha = (s.cachedImg().getRGB(lx, ly) >>> 24) & 0xFF;
                    if (alpha > 20) {
                        return Optional.of(s.target());
                    }
                }
            } else {
                return Optional.of(s.target());
            }
        }
        return Optional.empty();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (!game.isLevelLoaded()) return;
        Graphics2D gr = (Graphics2D) g;

        gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gr.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        ensureTerrainCache();

        int fullW = game.getLevelCols() * tileW;
        int fullH = game.getLevelRows() * tileH;
        Rectangle clip = g.getClipBounds();
        if (clip == null) {
            clip = new Rectangle(0, 0, fullW, fullH);
        }

        if (terrainCache != null) {
            int x1 = Math.max(0, clip.x);
            int y1 = Math.max(0, clip.y);
            int x2 = Math.min(terrainCache.getWidth(), clip.x + clip.width);
            int y2 = Math.min(terrainCache.getHeight(), clip.y + clip.height);
            if (x2 > x1 && y2 > y1) {
                gr.drawImage(terrainCache, x1, y1, x2, y2, x1, y1, x2, y2, null);
            }
        }

        // Pass 2.5: Draw itinerary highlights for selected vehicle
        List<Position> highlightedStops = routePreview != null ? routePreview
                : selectedVehicle != null ? selectedVehicle.itinerary : null;
        if (highlightedStops != null) {
            gr.setColor(new Color(128, 0, 128, 128)); // Semitransparent purple
            int markerW = tileW / 2; // Car-sized
            int markerH = tileH / 2;

            for (Position p : highlightedStops) {
                int px = p.x * tileW + tileW / 2;
                int py = p.y * tileH + tileH / 2;
                if (clip.intersects(px - markerW / 2, py - markerH / 2, markerW, markerH)) {
                    gr.fillOval(px - markerW / 2, py - markerH / 2, markerW, markerH);
                }
            }
        }

        // Pass 3: Draw vehicles sorted top-to-bottom, then re-draw any taller south structures overlapping them
        if (game.gameLevel != null) {
            List<Vehicle> vehicles = new ArrayList<>(game.gameLevel.getVehicles());
            vehicles.sort(Comparator.comparingDouble(v -> vehicleTracker.getRenderPosition(v)[1]));
            int rows = game.getLevelRows();

            for (Vehicle v : vehicles) {
                Position pos = v.getPosition();
                if (isInsideGarage(v, pos)) {
                    continue;
                }
                double[] renderPos = vehicleTracker.getRenderPosition(v);
                double vx = renderPos[0];
                double vy = renderPos[1];
                Rectangle bounds = computeVehicleBounds(vx, vy);
                if (!clip.intersects(bounds)) {
                    continue;
                }

                Point center = computeVehicleCenter(vx, vy);
                int cx = center.x;
                int cy = center.y;
                int carW = tileW / 2;
                int carH = tileH / 2;

                if (v == selectedVehicle) {
                    gr.setColor(new Color(255, 255, 0, 128)); // Semitransparent yellow
                    int highlightW = (int) (carW * 1.5);
                    int highlightH = (int) (carH * 1.5);
                    gr.fillOval(cx - highlightW / 2, cy - highlightH / 2, highlightW, highlightH);
                }
                Direction visualDir = vehicleTracker.getVisualDirection(v);
                Image imgToDraw = spriteManager.getVehicleImage(v, visualDir, v == selectedVehicle);
                gr.drawImage(imgToDraw, cx - carW / 2, cy - carH / 2, carW, carH, null);

                int vRow = (int) Math.floor(vy + 0.5);
                for (int row = vRow + 1; row <= Math.min(rows - 1, vRow + 3); row++) {
                    List<StructureSprite> rowStructures = structuresByBottomRow.get(row);
                    if (rowStructures != null) {
                        for (StructureSprite s : rowStructures) {
                            if (s.bounds().intersects(bounds)) {
                                drawStructureSprite(gr, s);
                            }
                        }
                    }
                }
            }
        }

        // Pass 3.5: Egyszerűsített, ikon-alapú termelés/fogyasztás sávok minden jármű és épület felett
        siteHudBounds.clear();
        if (game.gameLevel != null) {
            for (ChangingObject obj : game.gameLevel.getChangingObjects()) {
                if (obj instanceof Industry ind) {
                    drawIndustryStatusPill(gr, ind, clip);
                } else if (obj instanceof City city) {
                    drawCityStatusPill(gr, city, clip);
                }
            }
        }

        // Hídépítés előnézet: sárga áttetsző híd-árnyék a jelenlegi egérpozíciónál
        if (bridgePreviewActive && bridgePreviewPos != null) {
            bridgeVisual.drawShadowBridge(gr, bridgePreviewPos, bridgePreviewLength, bridgePreviewHorizontal, tileW, tileH);
        }

        drawBuildPreview(gr);
        drawIncomeLabels(gr);
        if (message != null && messageAt != null) {
            drawLabel(gr, message, new Color(255, 120, 120), messageAt.x + 16, messageAt.y + 40);
        }
    }

    private boolean isInsideGarage(Vehicle v, Position pos) {
        return game.gameLevel != null
                && v.getUnderMaintenance() && v.stopped
                && game.gameLevel.map.isValidPosition(pos)
                && game.gameLevel.map.levelItemAt(pos) == LevelItem.GARAGE;
    }

    private Point computeVehicleCenter(double vx, double vy) {
        int cx = (int) Math.round(vx * tileW + tileW / 2.0);
        int cy = (int) Math.round(vy * tileH + tileH / 2.0);
        return new Point(cx, cy);
    }

    private Rectangle computeVehicleBounds(double vx, double vy) {
        Point center = computeVehicleCenter(vx, vy);
        int carW = tileW / 2;
        int carH = tileH / 2;
        int halfW = (int) Math.ceil(carW * 0.85) + 2;
        int halfH = (int) Math.ceil(carH * 0.85) + 2;
        return new Rectangle(center.x - halfW, center.y - halfH, halfW * 2, halfH * 2);
    }

    // A felirat a mező fölött indul, és az élettartama alatt másfél mezőnyit emelkedik
    private Rectangle incomeLabelBounds(IncomeLabel label, long now) {
        double progress = Math.min(1.0, (now - label.createdAt()) / (double) INCOME_LABEL_MILLIS);
        int x = label.position().x * tileW + tileW / 2 - 40;
        int y = label.position().y * tileH - (int) (progress * tileH * 1.5) - 24;
        return new Rectangle(x, y, 80, 36); // alul ráhagyás, hogy az előző képkocka nyoma is törlődjön
    }

    private void drawIncomeLabels(Graphics2D gr) {
        if (incomeLabels.isEmpty()) return;
        long now = System.currentTimeMillis();
        java.awt.Font oldFont = gr.getFont();
        gr.setFont(oldFont.deriveFont(java.awt.Font.BOLD, 14f));
        FontMetrics fm = gr.getFontMetrics();
        for (IncomeLabel label : incomeLabels) {
            long age = now - label.createdAt();
            if (age > INCOME_LABEL_MILLIS) continue;
            int alpha = (int) (255 * (1.0 - age / (double) INCOME_LABEL_MILLIS));
            String text = "+$" + label.amount();
            Rectangle b = incomeLabelBounds(label, now);
            int x = b.x + (b.width - fm.stringWidth(text)) / 2;
            int y = b.y + 22;
            gr.setColor(new Color(0, 0, 0, alpha / 2));
            gr.drawString(text, x + 1, y + 1);
            gr.setColor(new Color(90, 230, 90, alpha));
            gr.drawString(text, x, y);
        }
        gr.setFont(oldFont);
    }

    private void drawBuildPreview(Graphics2D gr) {
        for (Position p : previewOk) {
            gr.setColor(previewAsRoad ? PREVIEW_ROAD : PREVIEW_OK);
            gr.fillRect(p.x * tileW, p.y * tileH, tileW, tileH);
            gr.setColor(previewAsRoad ? Color.WHITE : new Color(40, 160, 40));
            gr.drawRect(p.x * tileW, p.y * tileH, tileW - 1, tileH - 1);
        }
        for (Position p : previewBad) {
            gr.setColor(PREVIEW_BAD);
            gr.fillRect(p.x * tileW, p.y * tileH, tileW, tileH);
            gr.setColor(new Color(200, 0, 0));
            gr.drawRect(p.x * tileW, p.y * tileH, tileW - 1, tileH - 1);
        }
        if (previewLabel != null && previewLabelAt != null) {
            drawLabel(gr, previewLabel, previewLabelColor, previewLabelAt.x + 16, previewLabelAt.y + 16);
        }
    }

    private void drawCitySelectionHighlight(Graphics2D gr, City city) {
        Stroke prevStroke = gr.getStroke();
        gr.setStroke(new BasicStroke(2.0f));
        gr.setColor(new Color(255, 210, 45));
        for (Position p : city.getBuildingTypes().keySet()) {
            gr.drawRect(p.x * tileW + 1, p.y * tileH + 1, tileW - 3, tileH - 3);
        }
        gr.setStroke(prevStroke);
    }

    private void drawIndustryStatusPill(Graphics2D gr, Industry ind, Rectangle clip) {
        List<Position> posList = ind.getPositions();
        if (posList.isEmpty()) return;
        int minX = posList.stream().mapToInt(p -> p.x).min().orElse(0);
        int minY = posList.stream().mapToInt(p -> p.y).min().orElse(0);
        int maxX = posList.stream().mapToInt(p -> p.x).max().orElse(minX);
        int maxY = posList.stream().mapToInt(p -> p.y).max().orElse(minY);
        int w = (maxX - minX + 1) * tileW;
        int h = (maxY - minY + 1) * tileH;
        int drawX = minX * tileW;
        int drawY = minY * tileH;

        int spriteH = (int) Math.round(h * INDUSTRY_HEIGHT_SCALE);
        int anchorTopY = drawY + h - spriteH + (int) Math.round(spriteH * 0.05);
        int pillW = Math.max(w + Math.max(8, tileW / 3), 72);
        List<Cargo> consumers = List.of(Cargo.PASSENGER, ind.getRawMaterial());
        drawSiteStatusPill(gr, ind, ind, ind, consumers, drawX + w / 2, anchorTopY, pillW, clip);
    }

    private void drawCityStatusPill(Graphics2D gr, City city, Rectangle clip) {
        List<Position> posList = city.getPositions();
        if (posList.isEmpty()) return;
        int minX = posList.stream().mapToInt(p -> p.x).min().orElse(0);
        int maxX = posList.stream().mapToInt(p -> p.x).max().orElse(minX);
        int minY = posList.stream().mapToInt(p -> p.y).min().orElse(0);
        int centerX = (minX + maxX + 1) * tileW / 2;

        int pillW = Math.max(tileW * 3 + Math.max(4, tileW / 4), 100);
        drawSiteStatusPill(gr, city, city, city, City.CONSUMED_GOODS, centerX, minY * tileH, pillW, clip);
    }

    private void drawSiteStatusPill(Graphics2D gr, Site site, Producer producer, Consumer consumer,
                                    List<Cargo> consumerCargos, int anchorCenterX, int anchorTopY,
                                    int pillW, Rectangle clip) {
        int iconSize = Math.max(9, Math.min(14, tileH / 3 + 1));
        int barHeight = Math.max(4, tileH / 6);
        int rowHeight = Math.max(iconSize, barHeight);
        int padX = 5;
        int padY = 3;
        int dividerGap = 3;
        int pillH = padY + rowHeight + dividerGap + rowHeight + padY;

        int boardW = getWidth() > 0 ? getWidth() : game.getLevelCols() * tileW;
        int px = Math.max(2, Math.min(boardW - pillW - 2, anchorCenterX - pillW / 2));
        int py = Math.max(2, anchorTopY - pillH - 2);

        Rectangle pillBounds = new Rectangle(px, py, pillW, pillH);
        siteHudBounds.put(site, pillBounds);
        if (clip != null && !clip.intersects(pillBounds)) {
            return;
        }

        boolean selected = (site == selectedSite);
        gr.setColor(new Color(18, 22, 28, 200));
        gr.fillRoundRect(px, py, pillW, pillH, 8, 8);
        gr.setColor(selected ? new Color(255, 210, 45) : new Color(255, 255, 255, 60));
        gr.drawRoundRect(px, py, pillW - 1, pillH - 1, 8, 8);

        // Felső sor: Termelt termék (ikon + zöld sáv)
        int topRowY = py + padY;
        Cargo produced = producer.getProducedCargo();
        int topIconY = topRowY + (rowHeight - iconSize) / 2;
        CargoVisuals.drawCargoIcon(gr, produced, px + padX, topIconY, iconSize);

        int prodBarX = px + padX + iconSize + 3;
        int prodBarW = Math.max(10, pillW - (prodBarX - px) - padX);
        int prodBarY = topRowY + (rowHeight - barHeight) / 2;
        double prodRatio = (double) producer.getStock() / Math.max(1, producer.getMaxStock());
        drawStatusBar(gr, prodBarX, prodBarY, prodBarW, barHeight, prodRatio,
                CargoVisuals.PRODUCER_BAR_COLOR, Color.BLACK);

        // Elválasztó vonal
        int divY = topRowY + rowHeight + 1;
        gr.setColor(new Color(255, 255, 255, 45));
        gr.drawLine(px + 4, divY, px + pillW - 5, divY);

        // Alsó sor: Fogyasztott alapanyagok / áruk (ikon + színezett sávok egymás mellett)
        int botRowY = divY + 2;
        int count = Math.max(1, consumerCargos.size());
        int innerW = pillW - padX * 2;
        int slotGap = 4;
        int slotW = Math.max(12, (innerW - slotGap * (count - 1)) / count);
        int botIconY = botRowY + (rowHeight - iconSize) / 2;
        int botBarY = botRowY + (rowHeight - barHeight) / 2;

        for (int i = 0; i < consumerCargos.size(); i++) {
            Cargo c = consumerCargos.get(i);
            int sx = px + padX + i * (slotW + slotGap);
            CargoVisuals.drawCargoIcon(gr, c, sx, botIconY, iconSize);

            int cBarX = sx + iconSize + 2;
            int cBarW = Math.max(6, sx + slotW - cBarX);
            int cur = consumer.getDelivered(c);
            int cap = Math.max(1, consumer.getMaxCapacity(c));
            double ratio = (double) cur / cap;
            Color borderColor = (site instanceof Industry && cur == 0)
                    ? new Color(235, 70, 70)
                    : Color.BLACK;
            drawStatusBar(gr, cBarX, botBarY, cBarW, barHeight, ratio,
                    CargoVisuals.getConsumerBarColor(c), borderColor);
        }
    }

    private void drawStatusBar(Graphics2D gr, int x, int y, int width, int height, double ratio,
                               Color fillColor, Color borderColor) {
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        gr.setColor(new Color(45, 48, 54, 210));
        gr.fillRect(x, y, width, height);

        int filledWidth = (int) Math.round(width * ratio);
        if (filledWidth > 0) {
            gr.setColor(fillColor);
            gr.fillRect(x, y, filledWidth, height);
        }

        gr.setColor(borderColor);
        gr.drawRect(x, y, width, height);
    }

    // Felirat sötét, áttetsző háttéren
    private void drawLabel(Graphics2D gr, String text, Color color, int x, int y) {
        FontMetrics fm = gr.getFontMetrics();
        int w = fm.stringWidth(text) + 10;
        int h = fm.getHeight() + 4;
        gr.setColor(new Color(0, 0, 0, 170));
        gr.fillRoundRect(x, y - fm.getAscent() - 2, w, h, 8, 8);
        gr.setColor(color);
        gr.drawString(text, x + 5, y);
    }

    @Override
    public Dimension getPreferredSize() {
        int cols, rows;
        if(game.gameLevel == null) {
            cols = 60;
            rows = 80;
        }
        else {
            cols = game.getLevelCols();
            rows = game.getLevelRows();
        }

        int width = cols * tileW;
        int height = rows * tileH;
        return new Dimension(width, height);
    }
}
