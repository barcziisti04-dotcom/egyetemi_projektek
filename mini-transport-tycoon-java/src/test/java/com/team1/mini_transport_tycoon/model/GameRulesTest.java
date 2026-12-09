package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import com.team1.mini_transport_tycoon.timer.GameTimer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Útkeresés, napi fenntartási díj, bevételi események és a kereszteződések érkezési sorrendje
public class GameRulesTest {

    private static final int MILLIS_PER_DAY = 144 * GameTimer.BASE_DELAY_MS; // 144 tick = 1 játéknap

    private static GameLevel level(GameMap map, Budget budget, List<ChangingObject> objects, List<Vehicle> vehicles) {
        return new GameLevel(map, budget, objects, List.of(), List.of(), vehicles);
    }

    @Test
    void testFindPathShortestAndUnreachable() {
        GameMap map = new GameMap(6, 6);
        // L alakú út (0,0) -> (3,0) -> (3,3), és egy elszigetelt útmező
        for (int x = 0; x <= 3; x++) map.setLevelItemAt(new Position(x, 0), LevelItem.ROAD);
        for (int y = 1; y <= 3; y++) map.setLevelItemAt(new Position(3, y), LevelItem.ROAD);
        map.setLevelItemAt(new Position(0, 5), LevelItem.ROAD);

        GameLevel level = level(map, new Budget(0), List.of(), List.of());
        try {
            List<Position> path = level.findPath(new Position(0, 0), new Position(3, 3));
            assertEquals(6, path.size(), "A legrövidebb út 6 lépés");
            assertEquals(new Position(3, 3), path.get(path.size() - 1));
            for (int i = 1; i < path.size(); i++) {
                Position a = path.get(i - 1), b = path.get(i);
                assertEquals(1, Math.abs(a.x - b.x) + Math.abs(a.y - b.y), "Csak szomszédos mezőre lehet lépni");
            }
            assertTrue(level.findPath(new Position(0, 0), new Position(0, 5)).isEmpty());
            assertFalse(level.hasPath(new Position(0, 0), new Position(0, 5)));
        } finally {
            level.dispose();
        }
    }

    @Test
    void testFindPathAcrossBridge() {
        GameMap map = new GameMap(5, 8);
        for (int x = 0; x <= 2; x++) map.setLevelItemAt(new Position(x, 1), LevelItem.ROAD);
        map.setLevelItemAt(new Position(3, 1), LevelItem.WATER);
        for (int x = 4; x <= 5; x++) map.setLevelItemAt(new Position(x, 1), LevelItem.ROAD);

        GameLevel level = level(map, new Budget(1000), List.of(), List.of());
        try {
            assertTrue(level.findPath(new Position(0, 1), new Position(5, 1)).isEmpty(), "Híd nélkül nincs átjárás");
            assertTrue(level.buildBridge(3, 1, Bridge.SHORT_LENGTH, true));
            List<Position> path = level.findPath(new Position(0, 1), new Position(5, 1));
            assertEquals(5, path.size());
            assertTrue(path.contains(new Position(3, 1)), "Az útnak a hídon kell átvezetnie");
        } finally {
            level.dispose();
        }
    }

    @Test
    void testDailyUpkeepChargedOncePerNewDay() {
        Vehicle bus = new Vehicle(new Position(0, 0), VehicleType.BUS);
        Vehicle taxi = new Vehicle(new Position(1, 0), VehicleType.TAXI);
        int dailyUpkeep = VehicleType.BUS.getDailyUpkeep() + VehicleType.TAXI.getDailyUpkeep();
        assertEquals(60 + 16, dailyUpkeep, "A napi díj a vételár 2%-a");

        Budget budget = new Budget(10_000);
        GameLevel level = level(new GameMap(3, 3), budget, List.of(), List.of(bus, taxi));
        try {
            level.chargeDailyUpkeep(0);                    // 1. nap eleje: a játék most indult
            level.chargeDailyUpkeep(MILLIS_PER_DAY / 2);   // még az 1. nap
            assertEquals(10_000, budget.getBalance());

            level.chargeDailyUpkeep(MILLIS_PER_DAY);       // 2. nap eleje
            assertEquals(10_000 - dailyUpkeep, budget.getBalance());
            level.chargeDailyUpkeep(MILLIS_PER_DAY + 1000); // ugyanaz a nap: nincs újabb levonás
            assertEquals(10_000 - dailyUpkeep, budget.getBalance());

            level.chargeDailyUpkeep(3 * MILLIS_PER_DAY);   // 4. nap
            assertEquals(10_000 - 2 * dailyUpkeep, budget.getBalance());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testNoDoubleUpkeepAfterLoadingSavedGame() {
        Budget budget = new Budget(5_000);
        Vehicle van = new Vehicle(new Position(0, 0), VehicleType.VAN);
        // Betöltött pálya: az első tick már a 3. napon van, erre a napra nem vonunk le újra
        GameLevel loaded = level(new GameMap(3, 3), budget, List.of(), List.of(van));
        try {
            loaded.chargeDailyUpkeep(2 * MILLIS_PER_DAY + 500);
            assertEquals(5_000, budget.getBalance());
            loaded.chargeDailyUpkeep(3 * MILLIS_PER_DAY);
            assertEquals(5_000 - VehicleType.VAN.getDailyUpkeep(), budget.getBalance());
        } finally {
            loaded.dispose();
        }
    }

    @Test
    void testDeliveryCreatesSingleMoneyEvent() {
        GameMap map = new GameMap(10, 10);
        // A megálló két városmező mellett áll: a két leadás egyetlen felirat legyen
        Position cityA = new Position(3, 3);
        Position cityB = new Position(4, 2);
        map.setLevelItemAt(cityA, LevelItem.CITY);
        map.setLevelItemAt(cityB, LevelItem.CITY);
        City city = new City(map, Map.of(cityA, LevelItem.CITY, cityB, LevelItem.CITY), Map.of(cityA, 1, cityB, 1));

        Position stationPos = new Position(4, 3);
        map.setLevelItemAt(stationPos, LevelItem.STATION);
        Vehicle van = new Vehicle(stationPos, VehicleType.VAN);
        van.getCargobay().load(List.of(Cargobay.Cargo.TOOLS, Cargobay.Cargo.TOOLS, Cargobay.Cargo.TOOLS));
        van.itinerary.add(stationPos);

        Budget budget = new Budget(1000);
        GameLevel level = level(map, budget, List.of(city), List.of(van));
        try {
            assertTrue(level.takeMoneyEvents().isEmpty());
            van.stopped = true;
            level.stepVehicles();

            int earned = budget.getBalance() - 1000;
            assertTrue(earned > 0);
            List<MoneyEvent> events = level.takeMoneyEvents();
            assertEquals(1, events.size(), "Egy megállásnál egy bevételi felirat keletkezik");
            assertEquals(earned, events.get(0).amount());
            assertEquals(stationPos, events.get(0).position());
            assertTrue(level.takeMoneyEvents().isEmpty(), "A lekérdezés kiüríti a listát");
        } finally {
            level.dispose();
        }
    }

    @Test
    void testIntersectionDetection() {
        GameMap map = crossroadMap();
        GameLevel level = level(map, new Budget(0), List.of(), List.of());
        try {
            assertTrue(level.isIntersection(new Position(5, 5)));
            assertFalse(level.isIntersection(new Position(4, 5)), "Egyenes útszakasz nem kereszteződés");
            assertFalse(level.isIntersection(new Position(0, 0)), "Üres mező nem kereszteződés");
        } finally {
            level.dispose();
        }
    }

    @Test
    void testIntersectionEnteredInArrivalOrderOneAtATime() {
        GameMap map = crossroadMap();
        Position center = new Position(5, 5);
        // Mindketten a kereszteződés előtt állnak; A érkezett előbb (előbb lép a listában)
        Vehicle a = new Vehicle(new Position(4, 5), VehicleType.TAXI);
        a.itinerary.add(new Position(7, 5));
        Vehicle b = new Vehicle(new Position(5, 4), VehicleType.TAXI);
        b.itinerary.add(new Position(5, 7));

        GameLevel level = level(map, new Budget(100_000), List.of(), List.of(a, b));
        try {
            List<Vehicle> enteredOrder = new ArrayList<>();
            for (int tick = 0; tick < 100; tick++) {
                level.stepVehicles();
                boolean aIn = a.getPosition().equals(center);
                boolean bIn = b.getPosition().equals(center);
                assertFalse(aIn && bIn, "Egyszerre csak egy jármű lehet a kereszteződésben");
                if (aIn && !enteredOrder.contains(a)) enteredOrder.add(a);
                if (bIn && !enteredOrder.contains(b)) enteredOrder.add(b);
                if (tick == 0) {
                    assertEquals(List.of(a, b), level.getIntersectionQueue(center).subList(0, 2),
                            "A várakozók érkezési sorrendben állnak sorba");
                }
            }
            assertEquals(List.of(a, b), enteredOrder, "Előbb az előbb érkezett hajt be");
            assertEquals(new Position(7, 5), a.getPosition());
            assertEquals(new Position(5, 7), b.getPosition());
            assertTrue(level.getIntersectionQueue(center).isEmpty());
        } finally {
            level.dispose();
        }
    }

    // Kereszt alakú útkereszteződés a (5,5) mezőben, 2-2 mezős ágakkal
    private static GameMap crossroadMap() {
        GameMap map = new GameMap(10, 10);
        for (int i = 3; i <= 7; i++) {
            map.setLevelItemAt(new Position(i, 5), LevelItem.ROAD);
            map.setLevelItemAt(new Position(5, i), LevelItem.ROAD);
        }
        return map;
    }
}
