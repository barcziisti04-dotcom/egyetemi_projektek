package com.team1.mini_transport_tycoon.model.vehicle;

import java.util.function.Function;

public enum VehicleType {
    VAN("Kisteherautó", 80, 4, 10, 1000, 1000, cargo -> cargo != Cargobay.Cargo.PASSENGER),
    TRUCK("Teherautó", 50, 30, 30, 5000, 700, cargo -> cargo != Cargobay.Cargo.PASSENGER),
    TAXI("Taxi", 90, 4, 6, 800, 500, cargo -> cargo == Cargobay.Cargo.PASSENGER),
    BUS("Busz", 60, 20, 20, 3000, 700, cargo -> cargo == Cargobay.Cargo.PASSENGER);

    public final String displayName;
    public final int speed; // km/h, egyelőre csak kijelzésre //TODO: a mozgásnál is figyelembe venni
    public final int capacity;
    public final int consumption; // fenntartási költség 100 megtett mezőnként
    public final int price;
    public final int serviceInterval;
    public final Function<Cargobay.Cargo, Boolean> validator;

    VehicleType(String displayName, int speed, int capacity, int consumption, int price, int serviceInterval, Function<Cargobay.Cargo, Boolean> validator) {
        this.displayName = displayName;
        this.speed = speed;
        this.capacity = capacity;
        this.consumption = consumption;
        this.price = price;
        this.serviceInterval = serviceInterval;
        this.validator = validator;
    }

    // Napi fenntartási díj: a vételár 2%-a
    public int getDailyUpkeep() {
        return price * 2 / 100;
    }

    // Személyszállító-e a jármű (különben áruszállító)
    public boolean isPassenger() {
        return validator.apply(Cargobay.Cargo.PASSENGER);
    }
}
