package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class CargoTransferTest {

    @Test
    void testVehicleLoadsFromProducerAtStation() {
        Budget budget = new Budget(10000);
        GameMap map = new GameMap(10, 10);

        Position indPos = new Position(5, 5);
        map.setLevelItemAt(indPos, LevelItem.INDUSTRY);
        Industry industry = new Industry(List.of(indPos), "Acélmű", Cargobay.Cargo.IRON, Cargobay.Cargo.STEEL);
        industry.produce(10); // Készlet feltöltése

        Position stationPos = new Position(4, 5);
        map.setLevelItemAt(stationPos, LevelItem.STATION);
        Station station = new Station(stationPos, "Ipartelep megálló");

        // Teherautó a megállónál
        Vehicle truck = new Vehicle(stationPos, VehicleType.TRUCK);
        truck.itinerary.add(stationPos);

        GameLevel level = new GameLevel(map, budget, List.of(industry), List.of(station), List.of(), List.of(truck));

        int initialStock = industry.getStock();

        // Jármű megáll a megállónál és árut cserél
        truck.stopped = true;
        level.stepVehicles();

        int loadedSteel = truck.getCargobay().getCargos().getOrDefault(Cargobay.Cargo.STEEL, 0);
        assertTrue(loadedSteel > 0, "A teherautónak fel kellett vennie acélt a gyárból");
        assertEquals(loadedSteel, initialStock - industry.getStock(), "A jármű által felvett mennyiségnek meg kell egyeznie a gyár készletcsökkenésével");
    }

    @Test
    void testVehicleDeliversToConsumerAtStationAndEarnsMoney() {
        Budget budget = new Budget(1000);
        GameMap map = new GameMap(10, 10);

        Position cityPos = new Position(3, 3);
        map.setLevelItemAt(cityPos, LevelItem.CITY);
        City city = new City(map, Map.of(cityPos, LevelItem.CITY), Map.of(cityPos, 1));

        Position stationPos = new Position(4, 3);
        map.setLevelItemAt(stationPos, LevelItem.STATION);
        Station station = new Station(stationPos, "Városközpont megálló");

        // Kisteherautó, ami TOOLS-t szállít a városba
        Vehicle van = new Vehicle(stationPos, VehicleType.VAN);
        van.getCargobay().load(List.of(Cargobay.Cargo.TOOLS, Cargobay.Cargo.TOOLS, Cargobay.Cargo.TOOLS));
        van.itinerary.add(stationPos);

        GameLevel level = new GameLevel(map, budget, List.of(city), List.of(station), List.of(), List.of(van));

        int initialBalance = budget.getBalance();
        van.stopped = true;
        level.stepVehicles();

        // A teherautó leadta a termékeket
        int remainingTools = van.getCargobay().getCargos().getOrDefault(Cargobay.Cargo.TOOLS, 0);
        assertEquals(0, remainingTools, "A rakománynak ki kellett ürülnie a városban");
        assertEquals(3, city.getDelivered(Cargobay.Cargo.TOOLS), "A városnak meg kellett kapnia a 3 szerszámot");
        assertTrue(budget.getBalance() > initialBalance, "A játékosnak pénzt kellett keresnie az áru leszállításával");
    }

    @Test
    void testBusTransportsPassengersFromCityToIndustry() {
        Budget budget = new Budget(1000);
        GameMap map = new GameMap(10, 10);

        Position cityPos = new Position(2, 2);
        map.setLevelItemAt(cityPos, LevelItem.CITY);
        City city = new City(map, Map.of(cityPos, LevelItem.CITY), Map.of(cityPos, 1));
        city.produce(5); // Utasok várnak

        Position stationPos = new Position(2, 3);
        map.setLevelItemAt(stationPos, LevelItem.STATION);
        Station station = new Station(stationPos, "Belváros megálló");

        Vehicle bus = new Vehicle(stationPos, VehicleType.BUS);
        bus.itinerary.add(stationPos);

        GameLevel level = new GameLevel(map, budget, List.of(city), List.of(station), List.of(), List.of(bus));

        bus.stopped = true;
        level.stepVehicles();

        int busPassengers = bus.getCargobay().getCargos().getOrDefault(Cargobay.Cargo.PASSENGER, 0);
        assertTrue(busPassengers > 0, "A busznak fel kellett vennie az utasokat a városból");
    }
}
