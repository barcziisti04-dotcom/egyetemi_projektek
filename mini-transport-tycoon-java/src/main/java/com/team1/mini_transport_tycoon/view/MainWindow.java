package com.team1.mini_transport_tycoon.view;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.net.URL;

import com.team1.mini_transport_tycoon.model.Bridge;
import com.team1.mini_transport_tycoon.model.Game;
import com.team1.mini_transport_tycoon.model.GameMap;
import com.team1.mini_transport_tycoon.model.Garage;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.Site;
import com.team1.mini_transport_tycoon.model.Station;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.timer.GameTime;
import com.team1.mini_transport_tycoon.timer.Timer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;


public class MainWindow extends JFrame {
    private final Game game;
    private Board board;
    private final JLabel gameStatLabel;
    private final Timer timer;
    private final JCheckBox cbBridgeHorizontal;
    
    // Hídelemek hosszát kiválasztó radio gombok
    
    private final JRadioButton rbBridgeLong;
    private final JRadioButton rbBridgeMiddle;
    private final JRadioButton rbBridgeShort;    
    
    private static final double[] ZOOM_LEVELS = { 0.5, 0.75, 1.0, 1.25, 1.5, 2.0 };
    private int zoomIndex = 2; // 1.0x alapértelmezett nagyítás
    private final JLabel lblZoom = new JLabel("100%");
    private final JScrollPane scrollPane;
    private VehicleWindow vehicleWindow = null;
    private SiteWindow siteWindow = null;
    private static final File SAVE_DIR = new File("data", "saves");

    enum ToolMode { NONE, BUILD_ROAD, BUILD_STATION, BUILD_GARAGE, BUILD_BRIDGE }
    private ToolMode currentToolMode = ToolMode.NONE;
    private final ButtonGroup toolGroup;
    private List<Position> roadPath = null; // húzás közben bejárt mezők útépítéskor

    private boolean spaceHeld = false;
    private final JToggleButton btnPause =new JToggleButton("||");
    private final JToggleButton btnNormal = new JToggleButton(">");
    private final JToggleButton btnFast = new JToggleButton(">>");
    private final JToggleButton btnUltraFast = new JToggleButton(">>>");

    private static final Color LABEL_OK = Color.WHITE;
    private static final Color LABEL_BAD = new Color(255, 120, 120);

    public MainWindow() throws IOException {
        game = new Game();

        setTitle("Transport Tycoon Prototype");
        setSize(1024, 768);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        URL url = MainWindow.class.getClassLoader().getResource("transport_tycoon.png");
        if (url == null) {
            throw new IOException("Missing resource: transport_tycoon.png");
        }
        setIconImage(Toolkit.getDefaultToolkit().getImage(url));
        JMenuBar menuBar = new JMenuBar();
        JMenu menuGame = new JMenu("Menü");

        JMenuItem menuGameExit = new JMenuItem(new AbstractAction("Kilépés") {
            @Override
            public void actionPerformed(ActionEvent e) {
                System.exit(0);
            }
        });
        menuGame.add(menuGameExit);

        JButton startButton = new JButton(new AbstractAction("Új játék") {
            @Override
            public void actionPerformed(ActionEvent e) {
                startNewGame();
            }
        });
        
        // Remove focus painting for a cleaner look in the menu bar
        startButton.setFocusPainted(false); 
        // Optional: Make it look a bit more flat to fit the menu bar style
        // startButton.setContentAreaFilled(false); 

        JButton saveButton = new JButton("Játék mentése");
        saveButton.setFocusPainted(false);
        saveButton.addActionListener(e -> saveGame());
        JButton loadButton = new JButton("Betöltés");
        loadButton.setFocusPainted(false);
        loadButton.addActionListener(e -> loadSavedGame());

        menuBar.add(menuGame);
        menuBar.add(startButton);
        menuBar.add(saveButton);
        menuBar.add(loadButton);
        setJMenuBar(menuBar);


        timer = Timer.getInstance();
        timer.addTickFunction(this::handleGameTick);

        JPanel topPanel = new JPanel(new BorderLayout());
        
        gameStatLabel = new JLabel();
        gameStatLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        topPanel.add(gameStatLabel, BorderLayout.CENTER);

        JPanel zoomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        JButton btnZoomOut = new JButton("-");
        JButton btnZoomIn = new JButton("+");
        btnZoomOut.setMargin(new Insets(2, 6, 2, 6));
        btnZoomIn.setMargin(new Insets(2, 6, 2, 6));
        btnZoomOut.addActionListener(e -> setZoomIndex(zoomIndex - 1, null));
        btnZoomIn.addActionListener(e -> setZoomIndex(zoomIndex + 1, null));
        zoomPanel.add(btnZoomOut);
        zoomPanel.add(lblZoom);
        zoomPanel.add(btnZoomIn);

        // Idővezérlés: külön szünet gomb, a sebességgombok szünetből is elindítják az időt
        JPanel timePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        btnPause.setToolTipText("Szünet (szóköz)");
        btnNormal.setToolTipText("Normál sebesség");
        btnFast.setToolTipText("2× sebesség");
        btnUltraFast.setToolTipText("4× sebesség");
        ButtonGroup timeGroup = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[] { btnPause, btnNormal, btnFast, btnUltraFast }) {
            b.setFocusable(false);
            timeGroup.add(b);
            timePanel.add(b);
        }

        btnPause.addActionListener(e -> pauseGame());
        btnNormal.addActionListener(e -> runAtSpeed(1.0));
        btnFast.addActionListener(e -> runAtSpeed(2.0));
        btnUltraFast.addActionListener(e -> runAtSpeed(4.0));

        JPanel eastControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        eastControls.add(zoomPanel);
        eastControls.add(timePanel);
        topPanel.add(eastControls, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        scrollPane = new JScrollPane();
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(16);

        try {
            board = new Board(game);
            scrollPane.setViewportView(board);
            board.addMouseWheelListener(e -> {
                if (e.isControlDown() || e.isMetaDown()) {
                    int step = e.getWheelRotation() < 0 ? 1 : -1;
                    setZoomIndex(zoomIndex + step, e.getPoint());
                    e.consume();
                } else {
                    scrollPane.dispatchEvent(SwingUtilities.convertMouseEvent(board, e, scrollPane));
                }
            });


            // Térkép húzása és eszközök kezelése
            MouseAdapter mouseHandler = new MouseAdapter() {
                private Point origin;
                private boolean panned; // jobb gombbal görgettünk-e (különben a jobb kattintás kilép az építési módból)

                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e) || SwingUtilities.isMiddleMouseButton(e)) {
                        origin = e.getPoint(); // Görgetés kezdete
                        panned = false;
                    } else if (SwingUtilities.isLeftMouseButton(e) && !handleObjectClick(e)) {
                        if (currentToolMode == ToolMode.BUILD_ROAD) {
                            if (game.gameLevel != null) {
                                Position p = board.getGridPosition(e.getX(), e.getY());
                                if (game.gameLevel.map.isValidPosition(p)) {
                                    roadPath = new ArrayList<>(List.of(p)); // Elengedés és jóváhagyás után épül meg
                                    showRoadPreview(roadPath, e.getPoint());
                                }
                            }
                        } else if (currentToolMode == ToolMode.BUILD_STATION) {
                            if (game.gameLevel != null) {
                                Position p = board.getGridPosition(e.getX(), e.getY());
                                Optional<String> error = game.gameLevel.getStationPlacementError(p);
                                if (error.isPresent()) {
                                    board.showMessage(error.get(), e.getPoint());
                                } else if (!game.gameLevel.canAfford(Station.STATION_COST)) {
                                    board.showMessage("Nincs elég pénz", e.getPoint());
                                } else if (game.gameLevel.buildStation(p.x, p.y)) {
                                    updateGameStat();
                                    showStationPreview(p, e.getPoint());
                                }
                            }
                        } else if (currentToolMode == ToolMode.BUILD_GARAGE) {
                            if (game.gameLevel != null) {
                                Position p = board.getGridPosition(e.getX(), e.getY());
                                Optional<String> error = game.gameLevel.getGaragePlacementError(p);
                                if (error.isPresent()) {
                                    board.showMessage(error.get(), e.getPoint());
                                } else if (!game.gameLevel.canAfford(Garage.GARAGE_COST)) {
                                    board.showMessage("Nincs elég pénz", e.getPoint());
                                } else if (game.gameLevel.buildGarage(p.x, p.y)) {
                                    updateGameStat();
                                    showGaragePreview(p, e.getPoint());
                                    board.repaint();
                                }
                            }
                        } else if (currentToolMode == ToolMode.BUILD_BRIDGE) {
                            if (game.gameLevel != null) {
                                Position p = board.getGridPosition(e.getX(), e.getY());
                                int length = (rbBridgeLong != null && rbBridgeLong.isSelected())
                                        ? Bridge.LONG_LENGTH : (rbBridgeMiddle.isSelected () ? Bridge.MIDDLE_LENGTH : Bridge.SHORT_LENGTH);
                                boolean horizontal = cbBridgeHorizontal == null || cbBridgeHorizontal.isSelected();
                                if (game.gameLevel.buildBridge(p.x, p.y, length, horizontal)) {
                                    updateGameStat();
                                    board.repaint();
                                }
                            }
                        }
                    }
                }

                // Útvonal-szerkesztés közben a megállókat adja hozzá, egyébként garázsra/járműre/termelőre kattintva megnyitja az ablakukat
                private boolean handleObjectClick(MouseEvent e) {
                    if (game.gameLevel == null) return false;
                    Position p = board.getGridPosition(e.getX(), e.getY());
                    boolean validPos = game.gameLevel.map.isValidPosition(p);

                    if (validPos && vehicleWindow != null && vehicleWindow.isDisplayable() && vehicleWindow.isEditingRoute()) {
                        vehicleWindow.addStop(p);
                        return true;
                    }
                    if (currentToolMode == ToolMode.NONE) {
                        Optional<Site> hudSite = board.getSiteHudAt(e.getX(), e.getY());
                        if (hudSite.isPresent()) {
                            openSiteWindow(hudSite.get());
                            return true;
                        }
                        if (validPos) {
                            Optional<Vehicle> vehicle = game.gameLevel.getVehicleAt(p);
                            if (vehicle.isPresent()) {
                                openVehicleWindow(vehicle.get());
                                return true;
                            }
                        }
                        Optional<Object> hitStructure = board.getStructureAtPixel(e.getX(), e.getY());
                        if (hitStructure.isPresent()) {
                            Object target = hitStructure.get();
                            if (target instanceof Garage garage) {
                                openGarageWindow(garage);
                                return true;
                            }
                            if (target instanceof Site site) {
                                openSiteWindow(site);
                                return true;
                            }
                        }
                    }
                    if (validPos) {
                        Optional<Garage> garage = game.gameLevel.getGarageAt(p);
                        if (garage.isPresent()) {
                            openGarageWindow(garage.get());
                            return true;
                        }
                        Optional<Vehicle> vehicle = game.gameLevel.getVehicleAt(p);
                        if (vehicle.isPresent()) {
                            openVehicleWindow(vehicle.get());
                            return true;
                        }
                        Optional<Site> site = game.gameLevel.getSiteAt(p);
                        if (site.isPresent()) {
                            openSiteWindow(site.get());
                            return true;
                        }
                    }
                    return false;
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    if (game.gameLevel == null) return;
                    Position p = board.getGridPosition(e.getX(), e.getY());
                    if (currentToolMode == ToolMode.BUILD_BRIDGE) {
                        board.setBridgePreviewPos(p);
                        board.repaint();
                    } else if (currentToolMode == ToolMode.BUILD_ROAD) {
                        showRoadPreview(List.of(p), e.getPoint());
                    } else if (currentToolMode == ToolMode.BUILD_STATION) {
                        showStationPreview(p, e.getPoint());
                    } else if (currentToolMode == ToolMode.BUILD_GARAGE) {
                        showGaragePreview(p, e.getPoint());
                    } else if (currentToolMode == ToolMode.NONE) {
                        boolean clickable = board.getSiteHudAt(e.getX(), e.getY()).isPresent()
                                || (game.gameLevel.map.isValidPosition(p)
                                && (game.gameLevel.getGarageAt(p).isPresent()
                                || game.gameLevel.getVehicleAt(p).isPresent()
                                || game.gameLevel.getSiteAt(p).isPresent()))
                                || board.getStructureAtPixel(e.getX(), e.getY()).isPresent();
                        board.setCursor(clickable
                                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                                : Cursor.getDefaultCursor());
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    board.setCursor(Cursor.getDefaultCursor());
                    if (currentToolMode == ToolMode.BUILD_BRIDGE) {
                        board.setBridgePreviewPos(null);
                        board.repaint();
                    }
                    if (roadPath == null) {
                        board.clearBuildPreview();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) {
                        if (!panned) exitBuildMode();
                    } else if (SwingUtilities.isLeftMouseButton(e) && roadPath != null) {
                        buildRoadLine(e);
                    }
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e) || SwingUtilities.isMiddleMouseButton(e)) {
                        panned = true;
                        if (origin != null) {
                            JViewport viewPort = scrollPane.getViewport();
                            if (viewPort != null) {
                                int deltaX = origin.x - e.getX();
                                int deltaY = origin.y - e.getY();
                                Rectangle view = viewPort.getViewRect();
                                view.x += deltaX;
                                view.y += deltaY;
                                board.scrollRectToVisible(view);
                            }
                        }
                    } else if (SwingUtilities.isLeftMouseButton(e)) {
                        if (currentToolMode == ToolMode.BUILD_ROAD && roadPath != null && game.gameLevel != null) {
                            Position p = board.getGridPosition(e.getX(), e.getY());
                            extendRoadPath(roadPath, p);
                            showRoadPreview(roadPath, e.getPoint()); // Húzás közben csak előnézet
                        }
                    }
                }

                // Elengedéskor jóváhagyást kér az árral, és csak OK után épít
                private void buildRoadLine(MouseEvent e) {
                    List<Position> path = roadPath;
                    roadPath = null;
                    if (game.gameLevel == null || currentToolMode != ToolMode.BUILD_ROAD) return;
                    Position end = board.getGridPosition(e.getX(), e.getY());
                    int cost = game.gameLevel.getRoadCost(path);
                    if (cost == 0) {
                        board.showMessage("Itt nem építhető út", e.getPoint());
                    } else if (!game.gameLevel.canAfford(cost)) {
                        board.showMessage("Nincs elég pénz", e.getPoint());
                    } else {
                        long tiles = path.stream().filter(game.gameLevel::canBuildRoadAt).count();
                        Object[] options = { "OK", "Mégse" };
                        int answer = JOptionPane.showOptionDialog(MainWindow.this,
                                "Út építése: " + tiles + " mező\nÁr: $" + cost,
                                "Útépítés", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
                                null, options, options[0]);
                        if (answer == 0) {
                            if (game.gameLevel.buildRoads(path)) {
                                updateGameStat();
                            } else {
                                board.showMessage("Nincs elég pénz", e.getPoint());
                            }
                        }
                    }
                    if (currentToolMode == ToolMode.BUILD_ROAD) {
                        showRoadPreview(List.of(end), e.getPoint());
                    } else {
                        board.clearBuildPreview();
                    }
                }
            };
            board.addMouseListener(mouseHandler);
            board.addMouseMotionListener(mouseHandler);

            add(scrollPane, BorderLayout.CENTER);
        } catch (IOException ex) {
            System.out.println(ex.getClass() + " - " + ex.getMessage() + ": " + Arrays.toString(ex.getStackTrace()));
        }

        // Bal oldali panel: építési eszközök
        JPanel buildToolPanel = new JPanel();
        buildToolPanel.setLayout(new BoxLayout(buildToolPanel, BoxLayout.Y_AXIS));
        buildToolPanel.setPreferredSize(new Dimension(175, 0));

        // Jobb oldali panel
        JPanel toolPanel = new JPanel();
        toolPanel.setLayout(new BoxLayout(toolPanel, BoxLayout.Y_AXIS));
        toolPanel.setPreferredSize(new Dimension(175, 0));
        toolPanel.setBorder(BorderFactory.createTitledBorder("Eszközök"));

        JPanel buildingPanel = new JPanel();
        buildingPanel.setLayout(new BoxLayout(buildingPanel, BoxLayout.Y_AXIS));
        buildingPanel.setBorder(BorderFactory.createTitledBorder("Építkezés"));

        JToggleButton btnRoad = new JToggleButton("Út");
        JToggleButton btnStation = new JToggleButton("Megálló");
        JToggleButton btnGarage = new JToggleButton("Garázs");
        JToggleButton btnBridge = new JToggleButton("Hídépítés");
        
        // Hidelem beállításainak megjelenítése
        
        JLabel lblBridgePrice = new JLabel("$" + Bridge.SHORT_COST);
        cbBridgeHorizontal = new JCheckBox("Vízszintes", true);
        rbBridgeLong = new JRadioButton ("5 hosszú híd");
        rbBridgeMiddle = new JRadioButton ("3 hosszú híd");
        rbBridgeShort = new JRadioButton ("1 hosszú híd");
        
        JPanel bridgeRow = new JPanel(new BorderLayout(5, 0));
        bridgeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnBridge.getPreferredSize().height));
        bridgeRow.add(btnBridge, BorderLayout.CENTER);
        bridgeRow.add(lblBridgePrice, BorderLayout.EAST);

        JPanel bridgeOptionsPanel = new JPanel();
        bridgeOptionsPanel.setLayout(new BoxLayout(bridgeOptionsPanel, BoxLayout.Y_AXIS));
        bridgeOptionsPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cbBridgeHorizontal.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        rbBridgeLong.setAlignmentX(Component.LEFT_ALIGNMENT);
        rbBridgeMiddle.setAlignmentX(Component.LEFT_ALIGNMENT);
        rbBridgeShort.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        ButtonGroup bgBridgeSizes = new ButtonGroup ();
        bgBridgeSizes.add (rbBridgeLong);
        bgBridgeSizes.add (rbBridgeMiddle);
        bgBridgeSizes.add (rbBridgeShort);
        rbBridgeLong.setSelected (true);
        
        bridgeOptionsPanel.add(cbBridgeHorizontal);
        bridgeOptionsPanel.add (rbBridgeLong);
        bridgeOptionsPanel.add (rbBridgeMiddle);
        bridgeOptionsPanel.add (rbBridgeShort);
        
        buildingPanel.add(createToolRow(btnRoad, "$" + GameMap.ROAD_COST));
        buildingPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        buildingPanel.add(createToolRow(btnStation, "$" + Station.STATION_COST));
        buildingPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        buildingPanel.add(createToolRow(btnGarage, "$" + Garage.GARAGE_COST));
        buildingPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        buildingPanel.add(bridgeRow);
        buildingPanel.add(bridgeOptionsPanel);
        buildingPanel.add(Box.createRigidArea(new Dimension(0, 8)));

        JButton btnCancelTool = new JButton("Kijelölés (Esc)");
        btnCancelTool.addActionListener(e -> exitBuildMode());
        JPanel cancelRow = new JPanel(new BorderLayout());
        cancelRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnCancelTool.getPreferredSize().height));
        cancelRow.add(btnCancelTool, BorderLayout.CENTER);
        buildingPanel.add(cancelRow);

        toolGroup = new ButtonGroup();
        toolGroup.add(btnRoad);
        toolGroup.add(btnStation);
        toolGroup.add(btnGarage);
        toolGroup.add(btnBridge);

        Runnable syncBridgePreview = () -> {
            int length = rbBridgeLong.isSelected () ? Bridge.LONG_LENGTH : (rbBridgeMiddle.isSelected () ? Bridge.MIDDLE_LENGTH : Bridge.SHORT_LENGTH);
            lblBridgePrice.setText("$" + Bridge.getCost(length));
            board.setBridgePreview(currentToolMode == ToolMode.BUILD_BRIDGE, length, cbBridgeHorizontal.isSelected());
            board.repaint();
        };

        cbBridgeHorizontal.addActionListener(e -> syncBridgePreview.run());
        rbBridgeLong.addActionListener(e -> syncBridgePreview.run());
        rbBridgeMiddle.addActionListener(e -> syncBridgePreview.run());
        rbBridgeShort.addActionListener(e -> syncBridgePreview.run());

        btnRoad.addActionListener(e -> { currentToolMode = ToolMode.BUILD_ROAD; board.setCursor(Cursor.getDefaultCursor()); board.clearBuildPreview(); syncBridgePreview.run(); });
        btnStation.addActionListener(e -> { currentToolMode = ToolMode.BUILD_STATION; board.setCursor(Cursor.getDefaultCursor()); board.clearBuildPreview(); syncBridgePreview.run(); });
        btnGarage.addActionListener(e -> { currentToolMode = ToolMode.BUILD_GARAGE; board.setCursor(Cursor.getDefaultCursor()); board.clearBuildPreview(); syncBridgePreview.run(); });
        btnBridge.addActionListener(e -> { currentToolMode = ToolMode.BUILD_BRIDGE; board.setCursor(Cursor.getDefaultCursor()); board.clearBuildPreview(); syncBridgePreview.run(); });

        // Esc: kilépés az építési módból, bárhol is van a fókusz
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "exitBuildMode");
        getRootPane().getActionMap().put("exitBuildMode", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exitBuildMode();
            }
        });

        buildToolPanel.add(buildingPanel);
        add(buildToolPanel, BorderLayout.WEST);

        add(toolPanel, BorderLayout.EAST);

        // --- MINIMAP HOZZÁADÁSA ---
        toolPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        JPanel minimapWrapper = new JPanel(new BorderLayout());
        minimapWrapper.setBorder(BorderFactory.createTitledBorder("Minimap"));

        Minimap minimap = new Minimap(game, scrollPane);
        minimapWrapper.add(minimap, BorderLayout.CENTER);
        minimapWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, minimap.getPreferredSize().height + 30));

        toolPanel.add(minimapWrapper);

        // Szóköz: szünet be/ki. A gombok előtt kapjuk el, különben a fókuszban lévő gomb nyomódna meg tőle.
        // Szövegmezőben (pl. névmegadás) és más ablakokban a szóköz a megszokott módon működik.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getKeyCode() != KeyEvent.VK_SPACE || !isActive()
                    || e.getComponent() instanceof javax.swing.text.JTextComponent) {
                return false;
            }
            if (e.getID() == KeyEvent.KEY_RELEASED) {
                spaceHeld = false;
            } else if (e.getID() == KeyEvent.KEY_PRESSED && !spaceHeld) { // nyomva tartáskor ne kapcsolgasson
                spaceHeld = true;
                if (game.isLevelLoaded()) {
                    if (timer.isRunning()) pauseGame();
                    else runAtSpeed(timer.getSpeedMultiplier());
                }
            }
            return true; // a lenyomás és a felengedés se jusson el a gombokhoz
        });

        setLocationRelativeTo(null);
        board.setScale(1.0);
        syncTimeControls();

        // Lekérdezzük a tálca nélküli, ténylegesen használható képernyőméretet
        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();

        // Nem rábízzuk a Windowsra a maximalizálást, hanem manuálisan beállítjuk a méretet és a pozíciót:
        setBounds(bounds);

        setVisible(true);
    }


    private void updateGameStat() {
        String text = "<html><table width='100%'><tr>"
                + "<td align='left'>Egyenleg: " + game.getBalance() + "</td>"
                + "<td align='right'>Idő: " + GameTime.format(timer.getElapsedMillis())
                + (timer.isRunning() ? "" : " (szünet)") + "</td>"
                + "</tr></table></html>";

        gameStatLabel.setText(text);
    }

    private void pauseGame() {
        timer.pause();
        syncTimeControls();
    }

    // Sebesség beállítása és az idő elindítása (szünetből is)
    private void runAtSpeed(double multiplier) {
        timer.setSpeedMultiplier(multiplier);
        if (game.isLevelLoaded() && !game.isGameEnded()) {
            timer.start();
        }
        syncTimeControls();
    }

    // A gombok és a kijelző a timer tényleges állapotát mutatják
    private void syncTimeControls() {
        double speed = timer.getSpeedMultiplier();
        JToggleButton active = !timer.isRunning() ? btnPause
                : speed >= 4.0 ? btnUltraFast
                : speed >= 2.0 ? btnFast
                : btnNormal;
        active.setSelected(true);
        updateGameStat();
    }

    // Csőd: a játék megáll, és csak új játékkal vagy kilépéssel lehet továbblépni
    private void handleGameOver() {
        pauseGame();
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.add(new JLabel("<html><b style='font-size:13pt'>Csőd – a játék véget ért</b><br><br>"
                + "Egyenleg: " + game.getBalance() + "<br>"
                + "Játékidő: " + GameTime.format(timer.getElapsedMillis()) + "</html>"), BorderLayout.NORTH);
        JTextField nameField = new JTextField(15);
        JPanel namePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        namePanel.add(new JLabel("Név a ranglistához (nem kötelező): "));
        namePanel.add(nameField);
        panel.add(namePanel, BorderLayout.CENTER);

        Object[] options = { "Új játék", "Kilépés" };
        int answer;
        do {
            answer = JOptionPane.showOptionDialog(this, panel, "Csőd", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.ERROR_MESSAGE, null, options, options[0]);
        } while (answer == JOptionPane.CLOSED_OPTION); // Az ablak bezárása nem vezet vissza a játékba

        String name = nameField.getText().trim();
        if (!name.isEmpty()) {
            game.saveResult(name, game.getBalance());
        }
        if (answer == 0) {
            startNewGame();
        } else {
            System.exit(0);
        }
    }

    private void openGarageWindow(Garage garage) {
        new GarageWindow(this, game.gameLevel, garage, () -> {
            updateGameStat();
            board.repaint();
        }).setVisible(true);
    }

    private void openVehicleWindow(Vehicle v) {
        closeVehicleWindow();
        vehicleWindow = new VehicleWindow(this, game.gameLevel, v, board);
        vehicleWindow.setVisible(true);
    }

    private void closeVehicleWindow() {
        if (vehicleWindow != null) {
            vehicleWindow.dispose();
            vehicleWindow = null;
        }
    }

    private void openSiteWindow(Site site) {
        closeSiteWindow();
        siteWindow = new SiteWindow(this, site, board.getSitePreviewImage(site), board);
        siteWindow.setVisible(true);
    }

    private void closeSiteWindow() {
        if (siteWindow != null) {
            siteWindow.dispose();
            siteWindow = null;
        }
    }

    private void startNewGame() {
        closeVehicleWindow();
        closeSiteWindow();
        game.newGame();
        timer.reset();
        board.refresh();
        timer.start();
        syncTimeControls();
    }

    private JFileChooser createSaveFileChooser(String title) {
        boolean dirCreated = SAVE_DIR.mkdirs();
        if (!dirCreated && !SAVE_DIR.exists()) {
            saveFailed(new IOException("Can't save the directory"));
        }
        JFileChooser chooser = new JFileChooser(SAVE_DIR);
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("Mentett játék (*.json)", "json"));
        return chooser;
    }

    private void saveGame() {
        if (!game.isLevelLoaded()) {
            JOptionPane.showMessageDialog(this, "Nincs folyamatban lévő játék.", "Játék mentése", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser chooser = createSaveFileChooser("Játék mentése");
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".json")) {
            file = new File(file.getParentFile(), file.getName() + ".json");
        }
        if (file.exists() && JOptionPane.showConfirmDialog(this, "A(z) „" + file.getName() + "” már létezik. Felülírod?",
                "Játék mentése", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            game.saveGame(file.toPath());
            JOptionPane.showMessageDialog(this, "Sikeresen elmentve: " + file.getName(), "Játék mentése", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            saveFailed(ex);
        }
    }

    private void saveFailed(IOException ex) {
        JOptionPane.showMessageDialog(this, "A mentés nem sikerült: " + ex.getMessage(), "Hiba", JOptionPane.ERROR_MESSAGE);
    }

    private void loadSavedGame() {
        JFileChooser chooser = createSaveFileChooser("Játék betöltése");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            game.loadSavedGame(chooser.getSelectedFile().toPath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "A betöltés nem sikerült: " + ex.getMessage(), "Hiba", JOptionPane.ERROR_MESSAGE);
            return;
        }
        closeVehicleWindow();
        closeSiteWindow();
        timer.setSpeedMultiplier(1.0);
        board.refresh();
        timer.start();
        syncTimeControls();
    }

    private void handleGameTick() {
        if (vehicleWindow != null && vehicleWindow.isDisplayable()) {
            vehicleWindow.onGameTick();
        }
        if (siteWindow != null && siteWindow.isDisplayable()) {
            siteWindow.onGameTick();
        }
        if (game.isLevelLoaded() && !game.isGameEnded()) {
            updateGameStat();
            if (game.isGameEnded()) {
                timer.pause();
                // A párbeszédablak a tick után nyílik, ne a timer futása közben
                SwingUtilities.invokeLater(this::handleGameOver);
            }
        }
    }

    // Kilépés az építési módból: nincs kiválasztott eszköz, eltűnnek az előnézetek
    private void exitBuildMode() {
        currentToolMode = ToolMode.NONE;
        roadPath = null;
        if (toolGroup != null) toolGroup.clearSelection();
        board.setCursor(Cursor.getDefaultCursor());
        board.setBridgePreview(false, Bridge.SHORT_LENGTH, true);
        board.setBridgePreviewPos(null);
        board.clearBuildPreview();
    }

    // Szabad kézi húzás: az utolsó mezőtől mezőnként lép a kurzor felé, hogy gyors mozgásnál se legyen lyuk
    private static void extendRoadPath(List<Position> path, Position to) {
        Position last = path.get(path.size() - 1);
        int x = last.x;
        int y = last.y;
        while (x != to.x || y != to.y) {
            if (x != to.x) x += Integer.signum(to.x - x);
            else y += Integer.signum(to.y - y);
            Position next = new Position(x, y);
            if (!path.contains(next)) path.add(next);
        }
    }

    // Útépítés előnézete: szabad mező útszínnel, foglalt (város, üzem, ...) pirosan, meglévő út kimarad
    private void showRoadPreview(List<Position> line, Point mouse) {
        if (game.gameLevel == null) return;
        List<Position> ok = new ArrayList<>();
        List<Position> bad = new ArrayList<>();
        for (Position p : line) {
            if (game.gameLevel.canBuildRoadAt(p)) ok.add(p);
            else if (game.gameLevel.map.isValidPosition(p) && !game.gameLevel.isRoadAt(p)) bad.add(p);
        }
        int cost = game.gameLevel.getRoadCost(line);
        String label = null;
        Color color = LABEL_OK;
        if (cost > 0) {
            boolean affordable = game.gameLevel.canAfford(cost);
            label = "$" + cost + (affordable ? "" : " – nincs elég pénz");
            color = affordable ? LABEL_OK : LABEL_BAD;
        }
        board.setBuildPreview(ok, bad, true, label, color, mouse);
    }

    // Megálló előnézete: zöld, ha építhető, különben piros az okkal
    private void showStationPreview(Position p, Point mouse) {
        if (game.gameLevel == null || !game.gameLevel.map.isValidPosition(p)) {
            board.clearBuildPreview();
            return;
        }
        showSingleTilePlacementPreview(p, mouse, game.gameLevel.getStationPlacementError(p), Station.STATION_COST);
    }

    // Garázs előnézete: zöld, ha építhető, különben piros az okkal
    private void showGaragePreview(Position p, Point mouse) {
        if (game.gameLevel == null || !game.gameLevel.map.isValidPosition(p)) {
            board.clearBuildPreview();
            return;
        }
        showSingleTilePlacementPreview(p, mouse, game.gameLevel.getGaragePlacementError(p), Garage.GARAGE_COST);
    }

    private void showSingleTilePlacementPreview(Position p, Point mouse, Optional<String> error, int cost) {
        if (error.isPresent()) {
            board.setBuildPreview(List.of(), List.of(p), false, error.get(), LABEL_BAD, mouse);
        } else {
            boolean affordable = game.gameLevel.canAfford(cost);
            board.setBuildPreview(List.of(p), List.of(), false,
                    "$" + cost + (affordable ? "" : " – nincs elég pénz"),
                    affordable ? LABEL_OK : LABEL_BAD, mouse);
        }
    }

    private void setZoomIndex(int newIndex, Point anchorOnBoard) {
        int clamped = Math.max(0, Math.min(ZOOM_LEVELS.length - 1, newIndex));
        if (clamped == zoomIndex) return;

        double oldScale = ZOOM_LEVELS[zoomIndex];
        double newScale = ZOOM_LEVELS[clamped];
        JViewport vp = scrollPane.getViewport();
        Rectangle viewRect = vp.getViewRect();

        double focusX = anchorOnBoard != null ? anchorOnBoard.x : viewRect.getCenterX();
        double focusY = anchorOnBoard != null ? anchorOnBoard.y : viewRect.getCenterY();
        double offsetX = focusX - viewRect.x;
        double offsetY = focusY - viewRect.y;

        zoomIndex = clamped;
        lblZoom.setText(Math.round(newScale * 100) + "%");
        if (board.setScale(newScale)) {
            board.revalidate();
            double factor = newScale / oldScale;
            int newViewX = (int) Math.round(focusX * factor - offsetX);
            int newViewY = (int) Math.round(focusY * factor - offsetY);
            Dimension pref = board.getPreferredSize();
            int maxX = Math.max(0, pref.width - viewRect.width);
            int maxY = Math.max(0, pref.height - viewRect.height);
            vp.setViewPosition(new Point(
                    Math.max(0, Math.min(maxX, newViewX)),
                    Math.max(0, Math.min(maxY, newViewY))
            ));
        }
    }

    private JPanel createToolRow(JToggleButton button, String price) {
        JPanel row = new JPanel(new BorderLayout(5, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        row.add(button, BorderLayout.CENTER);
        row.add(new JLabel(price), BorderLayout.EAST);
        return row;
    }

    public static void main(String[] args) {
        try {
            new MainWindow();
        } catch (IOException ex) {
            System.out.println(ex.getClass() + " - " + ex.getMessage() + ": " + Arrays.toString(ex.getStackTrace()));
        }
    }
}