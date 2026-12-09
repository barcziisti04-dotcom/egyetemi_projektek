package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Építési szabályok határesetei (pénz, terep, híd) és a forgalom (előzés tilalma)
public class BuildAndTrafficRulesTest {

    private static GameLevel level(GameMap map, Budget budget, List<Vehicle> vehicles) {
        return new GameLevel(map, budget, List.of(), List.of(), List.of(), vehicles);
    }

    @Test
    void testRoadNotBuiltWithoutEnoughMoney() {
        GameMap map = new GameMap(5, 5);
        Budget budget = new Budget(2 * GameMap.ROAD_COST);
        GameLevel level = level(map, budget, List.of());
        try {
            List<Position> line = List.of(new Position(0, 0), new Position(1, 0), new Position(2, 0));
            assertFalse(level.buildRoads(line), "3 mezőhöz nincs elég pénz");
            assertEquals(2 * GameMap.ROAD_COST, budget.getBalance(), "Sikertelen építés nem von le pénzt");
            for (Position p : line) {
                assertEquals(LevelItem.EMPTY, map.levelItemAt(p), "Pénz nélkül egyetlen mező sem épül meg");
            }

            assertTrue(level.buildRoad(0, 0), "Egy mezőre még futja");
            assertEquals(LevelItem.ROAD, map.levelItemAt(new Position(0, 0)));
            assertEquals(GameMap.ROAD_COST, budget.getBalance());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testRoadSkipsOccupiedTilesAndFailsWhenNothingToBuild() {
        GameMap map = new GameMap(5, 5);
        map.setLevelItemAt(new Position(1, 0), LevelItem.CITY);
        map.setLevelItemAt(new Position(2, 0), LevelItem.ROAD);
        Budget budget = new Budget(1000);
        GameLevel level = level(map, budget, List.of());
        try {
            List<Position> line = List.of(new Position(0, 0), new Position(1, 0), new Position(2, 0), new Position(3, 0));
            assertEquals(2 * GameMap.ROAD_COST, level.getRoadCost(line), "Csak az üres mezők kerülnek pénzbe");
            assertTrue(level.buildRoads(line));
            assertEquals(LevelItem.CITY, map.levelItemAt(new Position(1, 0)), "Várost nem írhat felül az út");
            assertEquals(1000 - 2 * GameMap.ROAD_COST, budget.getBalance());

            assertFalse(level.buildRoads(List.of(new Position(1, 0), new Position(2, 0))), "Nincs építhető mező");
            assertFalse(level.canBuildRoadAt(new Position(-1, 0)), "Pályán kívülre nem építhető");
        } finally {
            level.dispose();
        }
    }

    @Test
    void testStationNotBuiltWithoutMoney() {
        GameMap map = new GameMap(5, 5);
        map.setLevelItemAt(new Position(2, 2), LevelItem.CITY);
        map.setLevelItemAt(new Position(2, 3), LevelItem.ROAD);
        Budget budget = new Budget(Station.STATION_COST - 1);
        GameLevel level = level(map, budget, List.of());
        try {
            assertTrue(level.getStationPlacementError(new Position(2, 3)).isEmpty(), "A hely érvényes");
            assertFalse(level.buildStation(2, 3));
            assertEquals(LevelItem.ROAD, map.levelItemAt(new Position(2, 3)));
            assertTrue(level.getStations().isEmpty());
            assertEquals(Station.STATION_COST - 1, budget.getBalance());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testBridgeBuildRejections() {
        GameMap map = new GameMap(6, 6);
        map.setLevelItemAt(new Position(1, 1), LevelItem.WATER);
        map.setLevelItemAt(new Position(3, 3), LevelItem.CITY);
        Budget budget = new Budget(Bridge.SHORT_COST);
        GameLevel level = level(map, budget, List.of());
        try {
            assertFalse(level.buildBridge(1, 1, 7, true), "Érvénytelen hossz");
            assertFalse(level.buildBridge(5, 0, Bridge.LONG_LENGTH, true), "Kilógna a pályáról");
            assertFalse(level.buildBridge(3, 3, Bridge.SHORT_LENGTH, true), "Városra nem építhető");
            assertFalse(level.buildBridge(0, 0, Bridge.LONG_LENGTH, true), "Nincs rá elég pénz");
            assertEquals(Bridge.SHORT_COST, budget.getBalance());

            assertTrue(level.buildBridge(1, 1), "Az alapértelmezett rövid híd megépül");
            assertEquals(0, budget.getBalance());
            assertTrue(level.isBridgeAt(new Position(1, 1)));
            assertEquals(LevelItem.ROAD, map.levelItemAt(new Position(1, 1)));
            assertTrue(level.getBridges().get(0).getWaterPositions().contains(new Position(1, 1)));

            budget.earn(1000);
            assertFalse(level.buildBridge(1, 1, Bridge.SHORT_LENGTH, false), "Hídra nem épülhet újabb híd");
        } finally {
            level.dispose();
        }
    }

    @Test
    void testBuyVehicleRequiresRoadExitAndMoney() {
        GameMap map = new GameMap(6, 6);
        Garage isolated = new Garage(new Position(0, 0), "Elszigetelt");
        map.setLevelItemAt(isolated.getPosition(), LevelItem.GARAGE);
        Garage connected = new Garage(new Position(3, 3), "Út mellett");
        map.setLevelItemAt(connected.getPosition(), LevelItem.GARAGE);
        map.setLevelItemAt(new Position(4, 3), LevelItem.ROAD);

        Budget budget = new Budget(VehicleType.TAXI.price - 1);
        GameLevel level = new GameLevel(map, budget, List.of(isolated, connected), List.of(), List.of(), List.of());
        try {
            assertTrue(level.getGarageExit(isolated).isEmpty());
            assertFalse(level.buyVehicle(VehicleType.TAXI, isolated), "Út nélkül nem lehet kiállni");
            assertFalse(level.buyVehicle(VehicleType.TAXI, connected), "Nincs elég pénz");
            assertTrue(level.getVehicles().isEmpty());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testNoOvertakingBehindVehicleGoingSameDirection() {
        GameMap map = new GameMap(3, 8);
        for (int x = 0; x < 8; x++) map.setLevelItemAt(new Position(x, 1), LevelItem.ROAD);

        Vehicle front = new Vehicle(new Position(3, 1), VehicleType.TAXI);
        front.direction = Direction.RIGHT; // ugyanabba az irányba néz, de nem halad (nincs útvonala)
        Vehicle behind = new Vehicle(new Position(2, 1), VehicleType.TAXI);
        behind.itinerary.add(new Position(6, 1));

        GameLevel level = level(map, new Budget(10_000), List.of(behind, front));
        try {
            for (int i = 0; i < 20; i++) level.stepVehicles();
            assertEquals(new Position(2, 1), behind.getPosition(), "Az azonos irányba néző jármű mögött várni kell");

            front.direction = Direction.LEFT; // szembejövő sávban áll: el lehet haladni mellette
            for (int i = 0; i < 20; i++) level.stepVehicles();
            assertEquals(new Position(6, 1), behind.getPosition());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testVehicleWithoutRouteStaysInPlace() {
        GameMap map = new GameMap(3, 3);
        map.setLevelItemAt(new Position(1, 1), LevelItem.ROAD);
        Vehicle idle = new Vehicle(new Position(1, 1), VehicleType.BUS);
        Budget budget = new Budget(500);
        GameLevel level = level(map, budget, List.of(idle));
        try {
            for (int i = 0; i < 5; i++) level.stepVehicles();
            assertEquals(new Position(1, 1), idle.getPosition());
            assertEquals(500, budget.getBalance(), "Álló jármű nem fogyaszt");
        } finally {
            level.dispose();
        }
    }
}
