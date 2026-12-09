package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import com.team1.mini_transport_tycoon.persistence.Database;
import com.team1.mini_transport_tycoon.persistence.HighScore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class GameTest {

    @Test
    void testInitialStateAndSaveThrowsWhenUnloaded(@TempDir Path tempDir) {
        Database db = new Database("jdbc:sqlite::memory:");
        try {
            Game game = new Game(db);
            assertFalse(game.isLevelLoaded());
            assertEquals(Budget.STARTING_MONEY, game.getBalance());
            assertFalse(game.isGameEnded());
            assertThrows(IllegalStateException.class, () -> game.saveGame(tempDir.resolve("unloaded.json")));
        } finally {
            db.close();
        }
    }

    @Test
    void testSaveAndLoadSavedGameRoundTrip(@TempDir Path tempDir) throws IOException {
        Database db = new Database("jdbc:sqlite::memory:");
        Budget budget = new Budget(4321);
        Game game = new Game(db, budget);
        GameMap map = new GameMap(8, 10);
        map.setLevelItemAt(2, 3, LevelItem.ROAD);
        map.setLevelItemAt(2, 4, LevelItem.STATION);
        map.setLevelItemAt(1, 3, LevelItem.GARAGE);
        map.setLevelItemAt(5, 5, LevelItem.INDUSTRY);
        map.setLevelItemAt(6, 6, LevelItem.CITY);
        map.setLevelItemAt(0, 0, LevelItem.FOREST);

        Industry industry = new Industry(List.of(new Position(5, 5)), "Acélmű", Cargobay.Cargo.IRON, Cargobay.Cargo.STEEL);
        industry.restoreState(12, 8, 9);
        City city = new City(map, Map.of(new Position(6, 6), LevelItem.CITY), Map.of(new Position(6, 6), 2));
        city.produce(15);
        city.deliverCargo(Cargobay.Cargo.TOOLS, 7);
        city.deliverCargo(Cargobay.Cargo.PAPER, 4);
        Forest forest = new Forest(map, Map.of(new Position(0, 0), new int[][]{{1, 0, 0}, {0, 2, 0}, {0, 0, 0}}));
        Garage garage = new Garage(new Position(1, 3), "Garázs #1");
        Station station = new Station(new Position(4, 2), "Megálló #1");
        Vehicle vehicle = new Vehicle(new Position(3, 2), VehicleType.TRUCK);
        vehicle.getCargobay().load(List.of(Cargobay.Cargo.STEEL, Cargobay.Cargo.STEEL));

        GameLevel level = new GameLevel(map, budget, List.of(industry, city, forest, garage),
                List.of(station), List.of(), List.of(vehicle));
        game.gameLevel = level;

        Path saveFile = tempDir.resolve("save.json");
        try {
            game.saveGame(saveFile);

            Game reloaded = new Game(db);
            reloaded.loadSavedGame(saveFile);
            try {
                assertTrue(reloaded.isLevelLoaded());
                assertEquals(8, reloaded.getLevelRows());
                assertEquals(10, reloaded.getLevelCols());
                assertEquals(LevelItem.ROAD, reloaded.getItem(2, 3));
                assertEquals(LevelItem.STATION, reloaded.getItem(2, 4));
                assertEquals(4321, reloaded.getBalance());
                assertFalse(reloaded.isGameEnded());
                assertEquals(1, reloaded.gameLevel.getVehicles().size());
                assertEquals(2, reloaded.gameLevel.getVehicles().get(0).getCargobay().getCargos().get(Cargobay.Cargo.STEEL));

                City reloadedCity = reloaded.gameLevel.getChangingObjects().stream()
                        .filter(o -> o instanceof City)
                        .map(o -> (City) o)
                        .findFirst()
                        .orElseThrow();
                assertEquals(25, reloadedCity.getStock());
                assertEquals(7, reloadedCity.getDelivered(Cargobay.Cargo.TOOLS));
                assertEquals(4, reloadedCity.getDelivered(Cargobay.Cargo.PAPER));
            } finally {
                if (reloaded.gameLevel != null) {
                    reloaded.gameLevel.dispose();
                }
            }
        } finally {
            level.dispose();
            db.close();
        }
    }

    @Test
    void testSaveResultTop10AndGameEndedWhenZeroBalance(@TempDir Path tempDir) throws IOException {
        Database db = new Database("jdbc:sqlite::memory:");
        Budget zeroBudget = new Budget(0);
        Game game = new Game(db, zeroBudget);
        GameLevel level = new GameLevel(new GameMap(6, 6), zeroBudget, List.of(), List.of(), List.of(), List.of());
        game.gameLevel = level;
        Path saveFile = tempDir.resolve("zero.json");
        try {
            game.saveGame(saveFile);
            game.loadSavedGame(saveFile);
            assertTrue(game.isGameEnded());

            game.saveResult("O'Connor Teszt", 7500);
            game.saveResult("Második", 3200);
            List<HighScore> top = game.getTop10("");
            assertEquals(2, top.size());
            assertEquals("O'Connor Teszt", top.get(0).name);
            assertEquals(7500, top.get(0).score);
        } finally {
            if (game.gameLevel != null) {
                game.gameLevel.dispose();
            }
            level.dispose();
            db.close();
        }
    }
}
