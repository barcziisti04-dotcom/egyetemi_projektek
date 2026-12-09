package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;

public interface Producer {
    Cargo getProducedCargo();
    int getStock();
    int getMaxStock();
    void produce(int amount);
    int takeCargo(int maxAmount);

    default double getProductionRate() {
        return 0.0;
    }

    default double getMaxProductionRate() {
        return getProductionRate();
    }
}
