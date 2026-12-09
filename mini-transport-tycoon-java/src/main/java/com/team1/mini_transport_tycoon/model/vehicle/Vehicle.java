package com.team1.mini_transport_tycoon.model.vehicle;

import com.team1.mini_transport_tycoon.model.Position;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Vehicle {
    private static int nextId = 1; // Automatikusan növekvő számláló
    public final int id;
    public VehicleType type;
    private boolean underMaintenance = false;
    public boolean stopped = false;
    private Position pos;
    public Position lastPos;
    public Direction direction;
    public List<Position> itinerary; // A főbb célpontok (A, B, C)
    public int currentItineraryIndex;
    public List<Position> currentPath; // A kiszámolt útvonal lépésről lépésre a következő célpontig
    private final Cargobay cargobay;
    private long mileage =0;
    private int distanceAccumulator = 0;
    private static final int DISTANCE_THRESHOLD = 100;
    public double visualX = -1;
    public double visualY = -1;
    private final Deque<Position> recentSteps = new ArrayDeque<>();

    public Vehicle(Position pos) {
        this(pos, VehicleType.TAXI);
    }
    public Vehicle(Position pos, VehicleType type) {
        this(nextId, pos, type);
    }
    // Mentett állásból: az azonosító megmarad, az új járművek a legnagyobb utáni számot kapják
    public Vehicle(int id, Position pos, VehicleType type) {
        this.id = id;
        nextId = Math.max(nextId, id + 1);
        this.type = type;
        this.pos = pos;
        this.itinerary = new ArrayList<>();
        this.currentPath = new ArrayList<>();
        this.currentItineraryIndex = 0;
        this.direction = Direction.LEFT;
        this.cargobay = new Cargobay(type.capacity, type.validator);
    }
    public void setUnderMaintenance(boolean underMaintenance) {
        this.underMaintenance = underMaintenance;
    }
    public boolean getUnderMaintenance() {
        return underMaintenance;
    }
    // A pozíciónak privatenek kell lennie, hogy a jármű iránya is automatikusan frissüljön
    public Position getPosition() {
        return pos;
    }

    public void updatePosition(Position pos) {
        this.lastPos = this.pos;
        this.pos = pos;
        setDirection();
        mileage++;
        if (recentSteps.size() >= 16) {
            recentSteps.removeFirst();
        }
        recentSteps.addLast(pos);
    }

    public List<Position> drainRecentSteps() {
        if (recentSteps.isEmpty()) {
            return List.of();
        }
        List<Position> drained = new ArrayList<>(recentSteps);
        recentSteps.clear();
        return drained;
    }

    public boolean canMoveThisTick() {
        distanceAccumulator += type.speed;
        if (distanceAccumulator >= DISTANCE_THRESHOLD) {
            distanceAccumulator -= DISTANCE_THRESHOLD;
            return true;
        }
        return false;
    }

    public double getMoveProgress() {
        return (double) distanceAccumulator / DISTANCE_THRESHOLD;
    }

    public int returnConsumption() {
        checkMaintenance();
        if (mileage % 100 == 0) {
            return type.consumption;
        }
        return 0;
    }
    public boolean checkMaintenance() {
        return mileage % type.serviceInterval == 0 && mileage != 0;

    }
    public Cargobay getCargobay() {
        return cargobay;
    }
    public long getMileage() {
        return mileage;
    }
    public void setMileage(long mileage) {
        this.mileage = mileage;
    }

    private void setDirection() {
        this.direction = Direction.getDirection(pos.x - lastPos.x, pos.y - lastPos.y);
    }

    public VehicleType getType() {
        return type;
    }
}