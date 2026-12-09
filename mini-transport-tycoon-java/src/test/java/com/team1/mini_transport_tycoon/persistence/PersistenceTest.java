package com.team1.mini_transport_tycoon.persistence;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.team1.mini_transport_tycoon.model.Bridge;
import com.team1.mini_transport_tycoon.model.Budget;
import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.GameMap;
import com.team1.mini_transport_tycoon.model.Garage;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

// Mentés (hidak, garázsjavítás, hibás fájlok), ranglista-adatbázis és HighScore
public class PersistenceTest {

    // ---------- Mentés és betöltés ----------

    @Test
    void testBridgeSurvivesSaveAndLoad(@TempDir Path dir) throws IOException {
        GameMap map = new GameMap(4, 6);
        map.setLevelItemAt(new Position(0, 1), LevelItem.ROAD);
        map.setLevelItemAt(new Position(1, 1), LevelItem.WATER);
        map.setLevelItemAt(new Position(2, 1), LevelItem.ROAD);
        GameLevel level = new GameLevel(map, new Budget(1000), List.of(), List.of(), List.of(), List.of());
        Path file = dir.resolve("bridge.json");
        GameLevel loaded = null;
        try {
            assertTrue(level.buildBridge(1, 1, Bridge.SHORT_LENGTH, true));
            GameSaver.save(level, 980, 12_345, file);

            GameSaver.LoadedGame result = GameSaver.load(file);
            loaded = result.level();
            assertEquals(980, result.budget().getBalance());
            assertEquals(12_345, result.elapsedMillis());
            assertEquals(1, loaded.getBridges().size());
            Bridge bridge = loaded.getBridges().get(0);
            assertEquals(new Position(1, 1), bridge.getStartPosition());
            assertEquals(Bridge.SHORT_LENGTH, bridge.getLength());
            assertTrue(bridge.isHorizontal());
            assertTrue(bridge.getWaterPositions().contains(new Position(1, 1)), "A híd alatti víz megmarad");
            assertTrue(loaded.hasPath(new Position(0, 1), new Position(2, 1)), "Betöltés után is át lehet kelni");
        } finally {
            level.dispose();
            if (loaded != null) loaded.dispose();
        }
    }

    @Test
    void testGarageRepairSurvivesSaveAndLoad(@TempDir Path dir) throws IOException {
        GameMap map = new GameMap(4, 4);
        map.setLevelItemAt(new Position(1, 1), LevelItem.GARAGE);
        Garage garage = new Garage(new Position(1, 1), "Garázs #1");
        Vehicle vehicle = new Vehicle(new Position(1, 1), VehicleType.BUS);
        vehicle.setUnderMaintenance(true);
        garage.restoreRepair(vehicle, 17);
        GameLevel level = new GameLevel(map, new Budget(100), List.of(garage), List.of(), List.of(), List.of(vehicle));
        Path file = dir.resolve("repair.json");
        GameLevel loaded = null;
        try {
            GameSaver.save(level, 100, 0, file);
            loaded = GameSaver.load(file).level();
            Garage loadedGarage = loaded.getGarageAt(new Position(1, 1)).orElseThrow();
            Vehicle loadedVehicle = loaded.getVehicles().get(0);
            assertEquals(vehicle.id, loadedVehicle.id);
            assertEquals(Map.of(loadedVehicle, 17), loadedGarage.getRepairProgress(), "A javítás állása megmarad");
        } finally {
            level.dispose();
            if (loaded != null) loaded.dispose();
        }
    }

    @Test
    void testCorruptSaveFilesAreRejected(@TempDir Path dir) throws IOException {
        Path garbage = dir.resolve("garbage.json");
        Files.writeString(garbage, "ez nem json {{{", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> GameSaver.load(garbage));

        Path empty = dir.resolve("empty.json");
        Files.writeString(empty, "", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> GameSaver.load(empty));

        assertThrows(IOException.class, () -> GameSaver.load(dir.resolve("nincs-ilyen.json")));

        assertThrows(IOException.class, () -> GameSaver.load(modifiedSave(dir, "version.json",
                json -> json.addProperty("version", 99))), "Ismeretlen verzió");
        assertThrows(IOException.class, () -> GameSaver.load(modifiedSave(dir, "rows.json",
                json -> json.addProperty("rows", 5))), "A sorok száma nem egyezik a térképpel");
        assertThrows(IOException.class, () -> GameSaver.load(modifiedSave(dir, "tile.json", json -> {
            JsonArray rows = json.getAsJsonArray("map");
            String first = rows.get(0).getAsString();
            rows.set(0, new com.google.gson.JsonPrimitive("X" + first.substring(1)));
        })), "Ismeretlen mezőtípus");
    }

    // Érvényes mentés, amelynek JSON-ját a teszt elrontja
    private static Path modifiedSave(Path dir, String name, Consumer<JsonObject> change) throws IOException {
        GameMap map = new GameMap(3, 3);
        map.setLevelItemAt(new Position(1, 1), LevelItem.ROAD);
        GameLevel level = new GameLevel(map, new Budget(50), List.of(), List.of(), List.of(), List.of());
        Path file = dir.resolve(name);
        try {
            GameSaver.save(level, 50, 0, file);
        } finally {
            level.dispose();
        }
        JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        change.accept(json);
        Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        return file;
    }

    @Test
    void testSaveCreatesMissingDirectories(@TempDir Path dir) throws IOException {
        GameLevel level = new GameLevel(new GameMap(2, 2), new Budget(1), List.of(), List.of(), List.of(), List.of());
        Path nested = dir.resolve("a").resolve("b").resolve("save.json");
        try {
            GameSaver.save(level, 1, 0, nested);
            assertTrue(Files.exists(nested));
        } finally {
            level.dispose();
        }
    }

    // ---------- Ranglista-adatbázis ----------

    @Test
    void testTop10IsOrderedLimitedAndFilteredByDifficulty() {
        Database db = new Database("jdbc:sqlite::memory:");
        try {
            for (int i = 1; i <= 12; i++) {
                assertTrue(db.storeHighScore("Játékos " + i, "normál", i * 100));
            }
            db.storeHighScore("Másik", "nehéz", 99_999);

            List<HighScore> top = db.getTop10ByDifficulty("normál");
            assertEquals(10, top.size(), "Legfeljebb 10 eredmény");
            assertEquals(new HighScore("Játékos 12", "normál", 1200), top.get(0));
            assertEquals(new HighScore("Játékos 3", "normál", 300), top.get(9));
            assertTrue(top.stream().noneMatch(h -> h.name.equals("Másik")), "Más nehézség nem keveredik bele");
            assertTrue(db.getTop10ByDifficulty("könnyű").isEmpty());
        } finally {
            db.close();
        }
    }

    @Test
    void testNullNameAndDifficultyStoredAsEmpty() {
        Database db = new Database("jdbc:sqlite::memory:");
        try {
            assertTrue(db.storeHighScore(null, null, 42));
            assertEquals(List.of(new HighScore("", "", 42)), db.getTop10ByDifficulty(null));
        } finally {
            db.close();
        }
    }

    @Test
    void testClosedDatabaseFailsGracefully() {
        Database db = new Database("jdbc:sqlite::memory:");
        db.close();
        db.close(); // kétszeri bezárás sem hiba
        assertFalse(db.storeHighScore("Valaki", "", 1));
        assertTrue(db.getTop10ByDifficulty("").isEmpty());
    }

    @Test
    void testInvalidJdbcUrlThrows() {
        assertThrows(RuntimeException.class, () -> new Database("jdbc:nincsilyen:valami"));
    }

    // ---------- HighScore ----------

    @Test
    void testHighScoreEqualityAndText() {
        HighScore a = new HighScore("Anna", "normál", 500);
        HighScore same = new HighScore("Anna", "normál", 500);
        assertEquals(a, a);
        assertEquals(a, same);
        assertEquals(a.hashCode(), same.hashCode());
        assertNotEquals(a, new HighScore("Anna", "normál", 501));
        assertNotEquals(a, new HighScore("Béla", "normál", 500));
        assertNotEquals(a, new HighScore("Anna", "nehéz", 500));
        assertNotEquals(a, null);
        assertNotEquals(a, "Anna");
        assertEquals("Anna (normál) 500", a.toString());
    }
}
