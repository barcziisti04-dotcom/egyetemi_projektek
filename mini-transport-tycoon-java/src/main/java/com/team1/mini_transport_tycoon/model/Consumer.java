package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import java.util.Map;

public interface Consumer {
    boolean acceptsCargo (Cargo cargo);
    int getDemand (Cargo cargo);
    int getDelivered (Cargo cargo);
    int getMaxCapacity (Cargo cargo);
    int deliverCargo (Cargo cargo, int amount);
    Map<Cargo,Integer> getRequiredCargos ();
    
}
