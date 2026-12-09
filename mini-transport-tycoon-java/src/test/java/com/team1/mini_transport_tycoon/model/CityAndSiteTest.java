package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.timer.GameTimer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class CityAndSiteTest {

    @Test
    void testCityDescriptionAndName() {
        GameMap map = new GameMap(10, 10);
        Position cityPos = new Position(2, 2);
        map.setLevelItemAt(cityPos, LevelItem.CITY);
        City city = new City(map, Map.of(cityPos, LevelItem.CITY), Map.of(cityPos, 1));

        assertEquals("Város", city.getName());
        assertTrue(city.getDescription().contains("utasokat"));
        assertTrue(city.getDescription().contains("szerszámokat"));
        assertTrue(city.getDescription().contains("papírt"));
        assertTrue(city.getDescription().contains("acélt"));
    }

    @Test
    void testCityProductionRateBySuppliedGoodsAndFullStock() {
        GameMap map = new GameMap(10, 10);
        Position cityPos = new Position(2, 2);
        map.setLevelItemAt(cityPos, LevelItem.CITY);
        City city = new City(map, Map.of(cityPos, LevelItem.CITY), Map.of(cityPos, 1));

        double baseExpected = City.BASE_PASSENGER_CHANCE_PER_TICK * GameTimer.TICKS_PER_SECOND;
        double step = City.GOODS_CONSUMPTION_CHANCE_PER_TICK * GameTimer.TICKS_PER_SECOND;

        assertEquals(baseExpected, city.getProductionRate(), 1e-6);
        assertEquals("Alap termelés (nincs áruellátás)", city.getProductionStatusText());

        city.deliverCargo(Cargo.TOOLS, 5);
        assertEquals(baseExpected + step, city.getProductionRate(), 1e-6);
        assertEquals("Aktív (1/3 árufajta ellátva)", city.getProductionStatusText());

        city.deliverCargo(Cargo.PAPER, 3);
        assertEquals(baseExpected + 2 * step, city.getProductionRate(), 1e-6);
        assertEquals("Aktív (2/3 árufajta ellátva)", city.getProductionStatusText());

        city.deliverCargo(Cargo.STEEL, 2);
        assertEquals(baseExpected + 3 * step, city.getProductionRate(), 1e-6);
        assertEquals(city.getMaxProductionRate(), city.getProductionRate(), 1e-6);
        assertEquals("Aktív (3/3 árufajta ellátva)", city.getProductionStatusText());

        city.produce(City.DEFAULT_PASSENGER_CAPACITY);
        assertEquals(0.0, city.getProductionRate(), 1e-6);
        assertEquals("Áll (megtelt)", city.getProductionStatusText());
    }

    @Test
    void testGetSiteAtIndustryCityRoadAndEmpty() {
        GameMap map = new GameMap(12, 12);
        Position[][] cityPositions = new Position[3][3];
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                cityPositions[x][y] = new Position(1 + x, 1 + y);
            }
        }
        City city = new City(cityPositions, map);

        Position indPos1 = new Position(7, 7);
        Position indPos2 = new Position(8, 7);
        map.setLevelItemAt(indPos1, LevelItem.INDUSTRY);
        map.setLevelItemAt(indPos2, LevelItem.INDUSTRY);
        Industry industry = new Industry(List.of(indPos1, indPos2), "Fűrésztelep", Cargo.TOOLS, Cargo.WOOD);

        GameLevel level = new GameLevel(map, new Budget(1000), List.of(city, industry), List.of(), List.of(), List.of());
        try {
            // Building tile inside city returns the City
            Optional<Site> hitCity = level.getSiteAt(new Position(1, 1));
            assertTrue(hitCity.isPresent());
            assertSame(city, hitCity.get());

            // Internal ROAD tile inside city blueprint must NOT return City
            Optional<Site> hitCityRoad = level.getSiteAt(new Position(2, 1));
            assertTrue(hitCityRoad.isEmpty(), "A városon belüli útmezőre ne adja vissza a várost");

            // Industry tile returns the Industry
            Optional<Site> hitIndustry = level.getSiteAt(indPos2);
            assertTrue(hitIndustry.isPresent());
            assertSame(industry, hitIndustry.get());

            // Empty and out-of-bounds tiles return empty
            assertTrue(level.getSiteAt(new Position(0, 0)).isEmpty());
            assertTrue(level.getSiteAt(new Position(-1, 5)).isEmpty());
        } finally {
            level.dispose();
        }
    }

    @Test
    void testCityEdgeGrowthSafeAndNoRoadBlobs() {
        GameMap map = new GameMap(10, 10);
        Position[][] edgeGrid = new Position[3][3];
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                edgeGrid[x][y] = new Position(x, y);
            }
        }
        City city = new City(edgeGrid, map);

        assertDoesNotThrow(() -> {
            for (int i = 0; i < 600; i++) {
                city.update();
            }
        });

        for (int y = 0; y < map.getRows() - 1; y++) {
            for (int x = 0; x < map.getCols() - 1; x++) {
                boolean allRoad = map.levelItemAt(y, x) == LevelItem.ROAD
                        && map.levelItemAt(y, x + 1) == LevelItem.ROAD
                        && map.levelItemAt(y + 1, x) == LevelItem.ROAD
                        && map.levelItemAt(y + 1, x + 1) == LevelItem.ROAD;
                assertFalse(allRoad, "Nem alakulhat ki 2x2-es útblokk a városban (" + x + "," + y + ")");
            }
        }
    }
}
