package com.team1.mini_transport_tycoon.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MapFactoryTest {
    private record TileCounts(int waterTiles, int forestTiles, int cityTiles, int industryTiles) {}

    private TileCounts countTiles(GameMap map) {
        int waterTiles = 0;
        int forestTiles = 0;
        int cityTiles = 0;
        int industryTiles = 0;

        for (int y = 0; y < map.getRows(); y++) {
            for (int x = 0; x < map.getCols(); x++) {
                LevelItem item = map.levelItemAt(y, x);
                if (item == LevelItem.WATER) waterTiles++;
                else if (item == LevelItem.FOREST) forestTiles++;
                else if (item == LevelItem.CITY) cityTiles++;
                else if (item == LevelItem.INDUSTRY) industryTiles++;
            }
        }

        return new TileCounts(waterTiles, forestTiles, cityTiles, industryTiles);
    }

    @Test
    public void createMapTest() {
        GameMap map = new GameMap(Game.ROWS, Game.COLS);
        MapFactory factory = new MapFactory(map);

        List<ChangingObject> changingObjects = factory.createMap();


        TileCounts tileCounts = countTiles(map);
        int cityObjects = (int) changingObjects.stream().filter(o -> o instanceof City).count();
        int forestObjects = (int) changingObjects.stream().filter(o -> o instanceof Forest).count();
        assertAll(
                () -> assertNotNull(changingObjects),
                () -> assertEquals(MapFactory.CITY_COUNT, cityObjects),
                () -> assertEquals(MapFactory.FOREST_COUNT, forestObjects),
                () -> assertTrue(tileCounts.waterTiles() > 20, "Map should contain rivers and lakes"),
                () -> assertTrue(tileCounts.forestTiles() >= MapFactory.FOREST_COUNT, "Map should contain forest clusters"),
                () -> assertEquals(MapFactory.CITY_COUNT * 4, tileCounts.cityTiles(), "7 cities with 4 building tiles each"),
                () -> assertEquals(MapFactory.INDUSTRY_COUNT * 4, tileCounts.industryTiles(), "Industries of 2x2 tiles each")
        );
    }

    @Test
    public void fallbackMapTest() {
        GameMap map = new GameMap(Game.ROWS, Game.COLS);
        MapFactory factory = new MapFactory(map);
        factory.clearModelPathForFallbackTesting();
        List<ChangingObject> changingObjects = factory.createMap();
        TileCounts tileCounts = countTiles(map);
        int cityObjects = (int) changingObjects.stream().filter(o -> o instanceof City).count();
        int forestObjects = (int) changingObjects.stream().filter(o -> o instanceof Forest).count();

        assertAll(
                () -> assertNotNull(changingObjects),
                () -> assertEquals(MapFactory.CITY_COUNT, cityObjects),
                () -> assertEquals(MapFactory.FOREST_COUNT, forestObjects),
                () -> assertTrue(tileCounts.waterTiles() > 20, "Map should contain rivers and lakes"),
                () -> assertTrue(tileCounts.forestTiles() >= MapFactory.FOREST_COUNT, "Map should contain forest clusters"),
                () -> assertEquals(MapFactory.CITY_COUNT * 4, tileCounts.cityTiles(), "7 cities with 4 building tiles each"),
                () -> assertEquals(MapFactory.INDUSTRY_COUNT * 4, tileCounts.industryTiles(), "Industries of 2x2 tiles each")
        );
    }

    @Test
    public void testAllIndustryTypesHaveAtLeastTwoSites() {
        GameMap map = new GameMap(Game.ROWS, Game.COLS);
        MapFactory factory = new MapFactory(map);
        factory.clearModelPathForFallbackTesting();
        List<ChangingObject> changingObjects = factory.createMap();

        List<Industry> industries = changingObjects.stream()
                .filter(o -> o instanceof Industry)
                .map(o -> (Industry) o)
                .toList();

        assertEquals(MapFactory.INDUSTRY_COUNT, industries.size(), "Összesen " + MapFactory.INDUSTRY_COUNT + " gyáregységnek kell létrejönnie");

        // Minden iparági típusból (receptből) legalább 2 telephelynek kell léteznie
        for (Industry.IndustryRecipe recipe : Industry.RECIPES) {
            long count = industries.stream()
                    .filter(ind -> ind.getName().equals(recipe.name()))
                    .count();
            assertTrue(count >= 2, "A(z) " + recipe.name() + " iparágból legalább 2 telephelynek kell léteznie, de csak " + count + " van");
        }
    }
}
