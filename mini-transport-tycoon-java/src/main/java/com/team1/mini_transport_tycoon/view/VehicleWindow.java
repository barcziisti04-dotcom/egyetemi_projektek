package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

// A járműre kattintva megnyíló ablak: a jármű adatai és az útvonal szerkesztése
public class VehicleWindow extends JDialog {
    private static final Color ERROR_COLOR = new Color(200, 30, 30);

    private final GameLevel level;
    private final Vehicle vehicle;
    private final Board board;
    private final JPanel stopsPanel;
    private final JButton btnEdit;
    private final JButton btnSave;
    private final JButton btnCancel;
    private final JLabel lblHint;
    private final JLabel lblCargo;

    private List<Position> draft = null; // szerkesztés alatt álló útvonal, null ha nem szerkesztünk
    private int shownIndex = -1;
    private int shownSize = -1;

    public VehicleWindow(JFrame parent, GameLevel level, Vehicle vehicle, Board board) {
        super(parent, "Jármű", false);
        this.level = level;
        this.vehicle = vehicle;
        this.board = board;

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel info = new JPanel(new GridLayout(0, 1));
        info.add(new JLabel("Azonosító: #" + vehicle.id));
        info.add(new JLabel("Típus: " + vehicle.type.displayName));
        lblCargo = new JLabel(formatCargoText());
        info.add(lblCargo);
        info.add(new JLabel("Útvonal:"));
        content.add(info, BorderLayout.NORTH);

        stopsPanel = new JPanel();
        stopsPanel.setLayout(new BoxLayout(stopsPanel, BoxLayout.Y_AXIS));
        JPanel stopsWrapper = new JPanel(new BorderLayout());
        stopsWrapper.add(stopsPanel, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(stopsWrapper);
        scroll.setPreferredSize(new Dimension(260, 200));
        content.add(scroll, BorderLayout.CENTER);

        btnEdit = new JButton("Útvonal szerkesztése");
        btnSave = new JButton("Mentés");
        btnCancel = new JButton("Mégsem");
        lblHint = new JLabel(" ");

        btnEdit.addActionListener(e -> startEditing());
        btnSave.addActionListener(e -> save());
        btnCancel.addActionListener(e -> stopEditing());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        buttons.add(btnEdit);
        buttons.add(btnSave);
        buttons.add(btnCancel);

        JPanel bottom = new JPanel(new BorderLayout(0, 5));
        bottom.add(lblHint, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);
        content.add(bottom, BorderLayout.SOUTH);

        setContentPane(content);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                board.setSelectedVehicle(null);
                board.setRoutePreview(null);
                board.repaint();
            }
        });

        board.setSelectedVehicle(vehicle);
        refresh();
        pack();
        // A térkép jobb felső részére tesszük, hogy ne takarja ki a pálya közepét
        Rectangle pb = parent.getBounds();
        setLocation(pb.x + pb.width - getWidth() - 180, pb.y + 100);
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public boolean isEditingRoute() {
        return draft != null;
    }

    // Szerkesztés közben a térképen kattintott megálló az útvonal végére kerül
    public void addStop(Position p) {
        if (draft == null || level.map.levelItemAt(p) != LevelItem.STATION) return;
        if (!draft.isEmpty() && draft.get(draft.size() - 1).equals(p)) return; // ugyanaz a megálló kétszer egymás után értelmetlen
        draft.add(p);
        refresh();
    }

    // A játék tickjeinél hívódik: csak akkor rajzoljuk újra a listát, ha a jármű új célpont felé indult
    public void onGameTick() {
        if (lblCargo != null) {
            lblCargo.setText(formatCargoText());
        }
        if (draft == null && (shownIndex != vehicle.currentItineraryIndex || shownSize != vehicle.itinerary.size())) {
            refresh();
        }
    }

    private String formatCargoText() {
        java.util.Map<com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo, Integer> cargos = vehicle.getCargobay().getCargos();
        if (cargos.isEmpty()) {
            return "Raktér: üres (" + vehicle.type.capacity + ")";
        }
        StringBuilder sb = new StringBuilder("Raktér: ");
        int total = 0;
        for (java.util.Map.Entry<com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo, Integer> entry : cargos.entrySet()) {
            if (entry.getValue() > 0) {
                sb.append(entry.getKey()).append(": ").append(entry.getValue()).append(" ");
                total += entry.getValue();
            }
        }
        sb.append("(").append(total).append("/").append(vehicle.type.capacity).append(")");
        return sb.toString();
    }

    private void startEditing() {
        draft = new ArrayList<>();
        for (Position p : vehicle.itinerary) {
            if (level.map.levelItemAt(p) == LevelItem.STATION) draft.add(p); // a karbantartás miatti garázs nem része az útvonalnak
        }
        refresh();
    }

    private void stopEditing() {
        draft = null;
        refresh();
    }

    private void save() {
        if (!canSave()) return;
        level.setRoute(vehicle, draft);
        stopEditing();
    }

    private boolean canSave() {
        if (draft == null || draft.size() < 2) return false;
        for (int i = 0; i < draft.size(); i++) {
            if (!isSegmentConnected(i)) return false;
        }
        return true;
    }

    // Az i. megállóba vezető szakasz (az előző megállótól; az elsőbe az utolsótól, mert körjárat) járható-e
    private boolean isSegmentConnected(int i) {
        if (draft.size() < 2) return true;
        Position from = draft.get((i - 1 + draft.size()) % draft.size());
        return level.hasPath(from, draft.get(i));
    }

    private void refresh() {
        boolean editing = draft != null;
        List<Position> stops = editing ? draft : vehicle.itinerary;
        shownIndex = vehicle.currentItineraryIndex;
        shownSize = vehicle.itinerary.size();

        stopsPanel.removeAll();
        if (stops.isEmpty()) {
            stopsPanel.add(new JLabel(editing ? "Kattints a térképen a megállókra!" : "Nincs útvonal megadva"));
        }
        for (int i = 0; i < stops.size(); i++) {
            stopsPanel.add(createStopRow(stops, i, editing));
        }

        btnEdit.setVisible(!editing);
        btnSave.setVisible(editing);
        btnCancel.setVisible(editing);
        btnSave.setEnabled(canSave());

        if (!editing) {
            lblHint.setText(" ");
        } else if (draft.size() < 2) {
            lblHint.setText("Legalább 2 megálló kell");
        } else if (!canSave()) {
            lblHint.setText("Van útkapcsolat nélküli szakasz");
        } else {
            lblHint.setText(" ");
        }

        board.setRoutePreview(editing ? new ArrayList<>(draft) : null);
        board.repaint();
        stopsPanel.revalidate();
        stopsPanel.repaint();
    }

    private JPanel createStopRow(List<Position> stops, int i, boolean editing) {
        Position p = stops.get(i);
        String letter = String.valueOf((char) ('A' + i % 26));
        String name = level.getStationAt(p).map(s -> s.name)
                .orElse(level.map.levelItemAt(p) == LevelItem.GARAGE ? "Garázs (karbantartás)" : "Megálló");
        boolean current = !editing && i == vehicle.currentItineraryIndex;
        String text = (current ? "→ " : "   ") + letter + ": " + name + " (" + p.x + ", " + p.y + ")";

        JPanel row = new JPanel(new BorderLayout(5, 0));
        row.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        JLabel label = new JLabel(text);
        row.add(label, BorderLayout.CENTER);

        if (editing) {
            if (!isSegmentConnected(i)) {
                label.setForeground(ERROR_COLOR);
                label.setText(text + " – nincs útkapcsolat");
            }
            JButton btnRemove = new JButton("X");
            btnRemove.setMargin(new Insets(0, 6, 0, 6));
            btnRemove.addActionListener(e -> {
                draft.remove(i);
                refresh();
            });
            row.add(btnRemove, BorderLayout.EAST);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
