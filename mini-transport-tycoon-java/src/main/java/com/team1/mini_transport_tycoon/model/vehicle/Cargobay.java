package com.team1.mini_transport_tycoon.model.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class Cargobay {
    public enum Cargo {
        PASSENGER,
        IRON,
        STEEL,
        PAPER,
        WOOD,
        TOOLS
    }
    private int capacity;
    private int currentLoad;
    private final Map<Cargo, Integer> cargos;
    private final Function<Cargo, Boolean> validator;

    public Cargobay(int capacity, Function<Cargo, Boolean> validator) {
        this.capacity = capacity;
        this.currentLoad = 0;
        this.cargos = new ConcurrentHashMap<>(); // Konkurrens adatszerkezet kell (?)
        this.validator = validator;
    }

    public void load(List<Cargo> depo) {
        for(Cargo c : depo) {
            if (availableSlots()  && validator.apply(c)) {
                cargos.put(c, cargos.getOrDefault(c, 0) + 1);
                currentLoad++;
            }
        }
    }

    // A raktér tartalma (mentéshez)
    public Map<Cargo, Integer> getCargos() {
        return Map.copyOf(cargos);
    }

    // Mentett állásból
    public void restore(Map<Cargo, Integer> saved) {
        cargos.clear();
        currentLoad = 0;
        for (Map.Entry<Cargo, Integer> entry : saved.entrySet()) {
            if (entry.getValue() > 0) {
                cargos.put(entry.getKey(), entry.getValue());
                currentLoad += entry.getValue();
            }
        }
    }

    public boolean availableSlots() {
        return capacity > currentLoad;
    }

    public int getFreeSlots() {
        return Math.max(0, capacity - currentLoad);
    }

    public List<Cargo> unload(Cargo cargo, int maxAmount){
        List<Cargo> unloaded = new ArrayList<>();
        int available = cargos.getOrDefault(cargo, 0);
        int toUnload = Math.min(available, maxAmount);
        if (toUnload > 0) {
            cargos.put(cargo, available - toUnload);
            currentLoad -= toUnload;
            for (int i = 0; i < toUnload; i++) {
                unloaded.add(cargo);
            }
        }

        return unloaded;
    }
}

