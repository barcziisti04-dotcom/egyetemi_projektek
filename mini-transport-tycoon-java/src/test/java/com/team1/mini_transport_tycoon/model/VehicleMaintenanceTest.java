package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class VehicleMaintenanceTest {

    @Test
    void testVehicleRoutesDirectlyToGarageAndCompletesRepair() {
        Budget budget = new Budget(10000);
        GameMap map = new GameMap(10, 10);

        // Garázs (1, 1)
        Position garagePos = new Position(1, 1);
        map.setLevelItemAt(garagePos, LevelItem.GARAGE);
        Garage garage = new Garage(garagePos, "Teszt Garázs");

        // Úthálózat:
        // (1, 2) garázs kijárat
        // (2, 2) Megálló A
        // (3, 2), (4, 2) Út
        // (5, 2) Megálló B
        map.setLevelItemAt(new Position(1, 2), LevelItem.ROAD);
        map.setLevelItemAt(new Position(3, 2), LevelItem.ROAD);
        map.setLevelItemAt(new Position(4, 2), LevelItem.ROAD);

        Position stationA = new Position(2, 2);
        map.setLevelItemAt(stationA, LevelItem.STATION);
        Station statA = new Station(stationA, "A");

        Position stationB = new Position(5, 2);
        map.setLevelItemAt(stationB, LevelItem.STATION);
        Station statB = new Station(stationB, "B");

        Vehicle vehicle = new Vehicle(stationA, VehicleType.TAXI);
        vehicle.itinerary.add(stationA);
        vehicle.itinerary.add(stationB);

        // Szolgáltatási intervallum = 500
        // Állítsuk a futásteljesítményt 498-ra
        vehicle.setMileage(498);

        GameLevel level = new GameLevel(map, budget, List.of(garage), List.of(statA, statB), List.of(), List.of(vehicle));

        int initialBudget = budget.getBalance();
        boolean wasUnderMaintenanceInGarage = false;
        boolean repairCompletedAndLeft = false;

        for (int tick = 0; tick < 120; tick++) {
            level.stepVehicles();
            level.updateChangingObjects();

            if (vehicle.getPosition().equals(garagePos) && vehicle.getUnderMaintenance()) {
                wasUnderMaintenanceInGarage = true;
            }

            if (wasUnderMaintenanceInGarage && !vehicle.getUnderMaintenance() && !vehicle.getPosition().equals(garagePos)) {
                repairCompletedAndLeft = true;
                break;
            }
        }

        assertTrue(wasUnderMaintenanceInGarage, "A járműnek karbantartás alatt kellett lennie a garázsban");
        assertTrue(repairCompletedAndLeft, "A karbantartásnak sikeresen be kellett fejeződnie, és a járműnek el kellett hagynia a garázst");
        assertTrue(budget.getBalance() < initialBudget, "A javítás költségét le kellett vonni a kasszából");
    }

    @Test
    void testReachableGarageIsChosenOverUnreachableGarage() {
        Budget budget = new Budget(10000);
        GameMap map = new GameMap(10, 10);

        // Elérhetetlen garázs a pálya sarkában (8, 8), nincs út hozzá
        Position unreachableGaragePos = new Position(8, 8);
        map.setLevelItemAt(unreachableGaragePos, LevelItem.GARAGE);
        Garage unreachableGarage = new Garage(unreachableGaragePos, "Elszigetelt Garázs");

        // Elérhető garázs (1, 1)
        Position reachableGaragePos = new Position(1, 1);
        map.setLevelItemAt(reachableGaragePos, LevelItem.GARAGE);
        Garage reachableGarage = new Garage(reachableGaragePos, "Elérhető Garázs");

        map.setLevelItemAt(new Position(1, 2), LevelItem.ROAD);
        map.setLevelItemAt(new Position(2, 2), LevelItem.ROAD);
        map.setLevelItemAt(new Position(3, 2), LevelItem.ROAD);

        Position stationA = new Position(2, 2);
        map.setLevelItemAt(stationA, LevelItem.STATION);
        Station statA = new Station(stationA, "A");

        Position stationB = new Position(3, 2);
        map.setLevelItemAt(stationB, LevelItem.STATION);
        Station statB = new Station(stationB, "B");

        Vehicle vehicle = new Vehicle(stationA, VehicleType.TAXI);
        vehicle.itinerary.add(stationA);
        vehicle.itinerary.add(stationB);
        vehicle.setMileage(499);

        GameLevel level = new GameLevel(map, budget, List.of(unreachableGarage, reachableGarage), List.of(statA, statB), List.of(), List.of(vehicle));

        boolean reachedReachableGarage = false;

        for (int tick = 0; tick < 50; tick++) {
            level.stepVehicles();
            level.updateChangingObjects();

            if (vehicle.getPosition().equals(reachableGaragePos)) {
                reachedReachableGarage = true;
                break;
            }
        }

        assertTrue(reachedReachableGarage, "A járműnek az elérhető garázst kellett választania, nem az elszigeteltet");
    }
}
