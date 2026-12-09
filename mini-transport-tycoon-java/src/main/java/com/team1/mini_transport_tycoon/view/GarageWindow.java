package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.Garage;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.Arrays;
import java.util.List;

// A garázsra kattintva megnyíló ablak, innen lehet járművet vásárolni
public class GarageWindow extends JDialog {
    private final GameLevel level;
    private final Garage garage;
    private final Runnable onPurchased;
    private final JPanel purchasePanel;
    private final JTabbedPane tabs;
    private final JTable passengerTable;
    private final JTable cargoTable;
    private final JButton btnBuy;
    private final JLabel lblInfo;

    public GarageWindow(JFrame parent, GameLevel level, Garage garage, Runnable onPurchased) {
        super(parent, "Garázs", true);
        this.level = level;
        this.garage = garage;
        this.onPurchased = onPurchased;

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        header.add(new JLabel(garage.name));
        JButton btnShowPurchase = new JButton("Jármű vásárlása");
        header.add(btnShowPurchase);
        content.add(header, BorderLayout.NORTH);

        passengerTable = createTable(Arrays.stream(VehicleType.values()).filter(VehicleType::isPassenger).toList());
        cargoTable = createTable(Arrays.stream(VehicleType.values()).filter(t -> !t.isPassenger()).toList());

        tabs = new JTabbedPane();
        tabs.addTab("Személyszállítás", new JScrollPane(passengerTable));
        tabs.addTab("Áruszállítás", new JScrollPane(cargoTable));
        tabs.addChangeListener(e -> {
            passengerTable.clearSelection();
            cargoTable.clearSelection();
            updateBuyButton();
        });

        btnBuy = new JButton("Vásárlás");
        btnBuy.addActionListener(e -> buySelected());
        lblInfo = new JLabel(" ");

        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.add(lblInfo, BorderLayout.CENTER);
        bottom.add(btnBuy, BorderLayout.EAST);

        purchasePanel = new JPanel(new BorderLayout(0, 5));
        purchasePanel.add(tabs, BorderLayout.CENTER);
        purchasePanel.add(bottom, BorderLayout.SOUTH);
        purchasePanel.setPreferredSize(new Dimension(520, 200));
        purchasePanel.setVisible(false);
        content.add(purchasePanel, BorderLayout.CENTER);

        btnShowPurchase.addActionListener(e -> {
            purchasePanel.setVisible(true);
            updateBuyButton();
            pack();
            setLocationRelativeTo(parent);
        });

        setContentPane(content);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(parent);
    }

    private JTable createTable(List<VehicleType> types) {
        JTable table = new JTable(new VehicleTypeTableModel(types));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getSelectionModel().addListSelectionListener(e -> updateBuyButton());
        return table;
    }

    private VehicleType getSelectedType() {
        JTable table = tabs.getSelectedIndex() == 0 ? passengerTable : cargoTable;
        int row = table.getSelectedRow();
        if (row == -1) return null;
        return ((VehicleTypeTableModel) table.getModel()).getType(row);
    }

    private void updateBuyButton() {
        VehicleType type = getSelectedType();
        boolean hasExit = level.getGarageExit(garage).isPresent();
        btnBuy.setEnabled(type != null && hasExit && level.canAfford(type.price));
        if (!hasExit) {
            lblInfo.setText("A garázs nincs úthoz kötve");
        } else if (type != null && !level.canAfford(type.price)) {
            lblInfo.setText("Nincs elég pénz");
        } else {
            lblInfo.setText(" ");
        }
    }

    private void buySelected() {
        VehicleType type = getSelectedType();
        if (type != null && level.buyVehicle(type, garage)) {
            onPurchased.run();
            dispose();
        } else {
            updateBuyButton();
        }
    }

    private static class VehicleTypeTableModel extends AbstractTableModel {
        private final String[] colName = { "Típus", "Sebesség", "Kapacitás", "Fenntartás", "Vételár" };
        private final List<VehicleType> types;

        VehicleTypeTableModel(List<VehicleType> types) {
            this.types = types;
        }

        VehicleType getType(int row) { return types.get(row); }

        @Override
        public int getRowCount() { return types.size(); }

        @Override
        public int getColumnCount() { return colName.length; }

        @Override
        public String getColumnName(int i) { return colName[i]; }

        @Override
        public Object getValueAt(int r, int c) {
            VehicleType t = types.get(r);
            return switch (c) {
                case 0 -> t.displayName;
                case 1 -> t.speed + " km/h";
                case 2 -> t.capacity + (t.isPassenger() ? " utas" : " egység");
                case 3 -> "$" + t.consumption + " / 100 mező + $" + t.getDailyUpkeep() + " / nap";
                default -> "$" + t.price;
            };
        }
    }
}
