package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class Garage implements ChangingObject {
    public static final int GARAGE_COST = 150;
    private static int REPAIR_COST = 100;
    private static int REPAIR_TIME = 50;
    private Map<Vehicle, Integer> underRepair = new HashMap<>();
    public final Position pos;
    public final String name;

    public Garage(Position pos, String name) {
        this.pos = pos;this.name = name;
    }
    public int repair(Vehicle vehicle) {
        underRepair.put(vehicle, 0);
        return REPAIR_COST;

    }
    public Position getPosition() {
        return pos;
    }

    // Javítás alatt álló járművek és az eltelt tickek száma (mentéshez)
    public Map<Vehicle, Integer> getRepairProgress() {
        return Collections.unmodifiableMap(underRepair);
    }

    // Mentett állásból
    public void restoreRepair(Vehicle vehicle, int ticks) {
        underRepair.put(vehicle, ticks);
    }

    @Override
    public void update() {
        for (Map.Entry<Vehicle, Integer> entry : underRepair.entrySet()) {
            entry.setValue(entry.getValue() + 1);
        }
        checkCompletedRepairs();
    }

    private void checkCompletedRepairs() {
        java.util.Iterator<Map.Entry<Vehicle, Integer>> iterator = underRepair.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Vehicle, Integer> entry = iterator.next();
            if (entry.getValue() >= REPAIR_TIME) {
                Vehicle vehicle = entry.getKey();
                vehicle.setUnderMaintenance(false);
                vehicle.stopped = false;
                iterator.remove();
            }
        }
    }


}

