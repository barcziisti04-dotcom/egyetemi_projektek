package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class GameLevelTest {

    @Test
    void testStationPlacementValidationAndBuilding() {
        GameMap map = new GameMap(10, 10);
        Position indPos = new Position(4, 4);
        map.setLevelItemAt(indPos, LevelItem.INDUSTRY);
        Industry industry = new Industry(List.of(indPos), "Vasbánya", Cargo.TOOLS, Cargo.IRON);

        map.setLevelItemAt(3, 4, LevelItem.ROAD);
        map.setLevelItemAt(1, 1, LevelItem.ROAD);
        map.setLevelItemAt(2, 6, LevelItem.WATER);
        map.setLevelItemAt(3, 6, LevelItem.WATER);
        map.setLevelItemAt(4, 6, LevelItem.WATER);

        Budget budget = new Budget(500);
        GameLevel level = new GameLevel(map, budget, List.of(industry), List.of(), List.of(), List.of());
        try {
            assertTrue(level.buildBridge(2, 6, Bridge.SHORT_LENGTH, true));

            assertEquals(Optional.of("A pályán kívül van"), level.getStationPlacementError(new Position(-1, 0)));
            assertEquals(Optional.of("Nincs úthoz kötve"), level.getStationPlacementError(new Position(0, 0)));
            assertEquals(Optional.of("Hídra nem építhető megálló"), level.getStationPlacementError(new Position(2, 6)));
            assertEquals(Optional.of("Nincs város vagy üzem a közelben"), level.getStationPlacementError(new Position(1, 1)));
            assertTrue(level.getStationPlacementError(new Position(4, 3)).isEmpty());

            assertTrue(level.buildStation(4, 3));
            assertEquals(LevelItem.STATION, map.levelItemAt(3, 4));
            assertTrue(level.getStationAt(new Position(4, 3)).isPresent());
            assertEquals(Optional.of("Itt már van megálló"), level.getStationPlacementError(new Position(4, 3)));
            assertFalse(level.buildStation(4, 3));
        } finally {
            level.dispose();
        }
    }

    @Test
    void testBuildGarageExitAndBuyVehicle() {
        GameMap map = new GameMap(10, 10);
        map.setLevelItemAt(5, 5, LevelItem.ROAD);

        Budget budget = new Budget(Garage.GARAGE_COST + VehicleType.TAXI.price);
        GameLevel level = new GameLevel(map, budget, List.of(), List.of(), List.of(), List.of());
        try {
            // Foglalt mezőre nem épülhet garázs
            assertFalse(level.buildGarage(5, 5));
            assertTrue(level.buildGarage(4, 5));
            assertEquals(LevelItem.GARAGE, map.levelItemAt(5, 4));

            Garage garage = level.getGarageAt(new Position(4, 5)).orElseThrow();
            assertEquals(Optional.of(new Position(5, 5)), level.getGarageExit(garage));
            assertTrue(level.canAfford(VehicleType.TAXI.price));
            assertTrue(level.buyVehicle(VehicleType.TAXI, garage));
            assertFalse(level.buyVehicle(VehicleType.TAXI, garage));

            // Elfogyott a pénz (0 maradt) -> nem épülhet újabb garázs, és a mező üres marad
            assertFalse(level.buildGarage(4, 4));
            assertEquals(LevelItem.EMPTY, map.levelItemAt(4, 4));

            Optional<Vehicle> spawned = level.getVehicleAt(new Position(5, 5));
            assertTrue(spawned.isPresent());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testBuildRoadsClearsForestAndRouteSetting() {
        GameMap map = new GameMap(10, 10);
        Position fPos = new Position(2, 1);
        map.setLevelItemAt(fPos, LevelItem.FOREST);
        Forest forest = new Forest(map, Map.of(fPos, new int[][]{{1, 2, 0}, {0, 0, 0}, {0, 0, 0}}));

        List<Position> roadLine = List.of(new Position(1, 1), fPos, new Position(3, 1));
        int expectedCost = 3 * GameMap.ROAD_COST + 2 * GameMap.FOREST_CLEAR_COST;

        GameLevel level = new GameLevel(map, new Budget(1000), List.of(forest), List.of(), List.of(), List.of());
        try {
            assertEquals(expectedCost, level.getRoadCost(roadLine));
            assertTrue(level.buildRoads(roadLine));
            assertTrue(level.isRoadAt(fPos));
            assertFalse(forest.getForestFields().containsKey(fPos), "Az útépítésnek el kell távolítania a kivágott erdőmezőt");

            assertTrue(level.hasPath(new Position(1, 1), new Position(3, 1)));
            assertFalse(level.hasPath(new Position(1, 1), new Position(9, 9)));

            // Útvonal beállítása normál és karbantartási állapotban
            Position garagePos = new Position(1, 2);
            map.setLevelItemAt(garagePos, LevelItem.GARAGE);
            Vehicle v = new Vehicle(new Position(1, 1), VehicleType.BUS);
            v.itinerary.add(garagePos);
            v.setUnderMaintenance(true);

            List<Position> stops = List.of(new Position(1, 1), new Position(3, 1));
            level.setRoute(v, stops);
            assertEquals(3, v.itinerary.size());
            assertEquals(garagePos, v.itinerary.get(2));
            assertEquals(2, v.currentItineraryIndex);
        } finally {
            level.dispose();
        }
    }

    @Test
    void testGaragePlacementValidation() {
        GameMap map = new GameMap(8, 8);
        map.setLevelItemAt(4, 4, LevelItem.ROAD);
        map.setLevelItemAt(4, 3, LevelItem.GARAGE);
        GameLevel level = new GameLevel(map, new Budget(1000), List.of(), List.of(), List.of(), List.of());
        try {
            assertEquals(Optional.of("A pályán kívül van"), level.getGaragePlacementError(new Position(-1, 0)));
            assertEquals(Optional.of("Itt már van garázs"), level.getGaragePlacementError(new Position(3, 4)));
            assertEquals(Optional.of("Csak üres mezőre építhető"), level.getGaragePlacementError(new Position(4, 4)));
            assertEquals(Optional.of("Csak út mellé építhető"), level.getGaragePlacementError(new Position(1, 1)));
            assertTrue(level.getGaragePlacementError(new Position(5, 4)).isEmpty());
        } finally {
            level.dispose();
        }
    }
}
