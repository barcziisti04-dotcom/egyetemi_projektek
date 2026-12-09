package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;

public class Station {
    public static final int STATION_COST = 200;
    public final Position pos;
    public final String name;

    public Station(Position pos, String name) {
        this.pos = pos;
        this.name = name;
    }
    public void repair(Vehicle vehicle) {

    }
}
