package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.view.BridgeVisual;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Image;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BridgeTest {

    private Budget budget;
    private GameMap map;
    private GameLevel level;

    @BeforeEach
    void setUp() {
        budget = new Budget(500);
        map = new GameMap(20, 20);
        level = new GameLevel(map, budget, List.of(), List.of(), List.of(), List.of());
    }

    @AfterEach
    void tearDown() {
        if (level != null) {
            level.dispose();
        }
    }

    @Test
    void testShortMiddleLongBridgeMetadataPositionsAndCosts() {
        Bridge shortHoriz = new Bridge(new Position(2, 3), Bridge.SHORT_LENGTH, true);
        Bridge middleHoriz = new Bridge(new Position(4, 5), Bridge.MIDDLE_LENGTH, true);
        Bridge middleVert = new Bridge(new Position(6, 2), Bridge.MIDDLE_LENGTH, false);
        Bridge longVert = new Bridge(new Position(10, 1), Bridge.LONG_LENGTH, false);

        assertAll(
                () -> assertEquals(1, Bridge.SHORT_LENGTH),
                () -> assertEquals(3, Bridge.MIDDLE_LENGTH),
                () -> assertEquals(5, Bridge.LONG_LENGTH),
                () -> assertEquals(20, Bridge.SHORT_COST),
                () -> assertEquals(50, Bridge.MIDDLE_COST),
                () -> assertEquals(100, Bridge.LONG_COST),
                () -> assertTrue(Bridge.getCost(Bridge.SHORT_LENGTH) < Bridge.getCost(Bridge.MIDDLE_LENGTH)),
                () -> assertTrue(Bridge.getCost(Bridge.MIDDLE_LENGTH) < Bridge.getCost(Bridge.LONG_LENGTH)),

                () -> assertEquals(new Position(2, 3), shortHoriz.getStartPosition()),
                () -> assertEquals(new Position(2, 3), shortHoriz.getEndPosition()),
                () -> assertTrue(shortHoriz.isHorizontal()),
                () -> assertEquals(List.of(new Position(2, 3)), shortHoriz.getPositions()),
                () -> assertEquals(Bridge.SHORT_COST, shortHoriz.getCost()),

                () -> assertEquals(new Position(4, 5), middleHoriz.getStartPosition()),
                () -> assertEquals(new Position(6, 5), middleHoriz.getEndPosition()),
                () -> assertEquals(List.of(
                        new Position(4, 5),
                        new Position(5, 5),
                        new Position(6, 5)
                ), middleHoriz.getPositions()),
                () -> assertEquals(Bridge.MIDDLE_COST, middleHoriz.getCost()),

                () -> assertFalse(middleVert.isHorizontal()),
                () -> assertEquals(new Position(6, 4), middleVert.getEndPosition()),
                () -> assertEquals(List.of(
                        new Position(6, 2),
                        new Position(6, 3),
                        new Position(6, 4)
                ), middleVert.getPositions()),

                () -> assertEquals(5, longVert.getLength()),
                () -> assertFalse(longVert.isHorizontal()),
                () -> assertEquals(new Position(10, 5), longVert.getEndPosition()),
                () -> assertEquals(List.of(
                        new Position(10, 1),
                        new Position(10, 2),
                        new Position(10, 3),
                        new Position(10, 4),
                        new Position(10, 5)
                ), longVert.getPositions()),
                () -> assertEquals(Bridge.LONG_COST, longVert.getCost())
        );
    }

    @Test
    void testInvalidBridgeLengthAndNullStartThrowException() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new Bridge(new Position(0, 0), 0, true)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Bridge(new Position(0, 0), -1, true)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Bridge(new Position(0, 0), 2, true)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Bridge(new Position(0, 0), 4, false)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Bridge(new Position(0, 0), 6, true)),
                () -> assertThrows(IllegalArgumentException.class, () -> Bridge.getCost(0)),
                () -> assertThrows(IllegalArgumentException.class, () -> Bridge.getCost(2)),
                () -> assertThrows(IllegalArgumentException.class, () -> Bridge.getCost(4)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Bridge(null, Bridge.SHORT_LENGTH, true))
        );
    }

    @Test
    void testWaterPositionTrackingOnlyAcceptsBridgeTiles() {
        Bridge bridge = new Bridge(new Position(4, 5), Bridge.MIDDLE_LENGTH, true);
        bridge.addWaterPosition(new Position(5, 5));
        bridge.addWaterPosition(new Position(4, 6)); // nem része a hídnak

        assertEquals(Set.of(new Position(5, 5)), bridge.getWaterPositions());
        assertThrows(UnsupportedOperationException.class,
                () -> bridge.getWaterPositions().add(new Position(4, 5)));
    }

    @Test
    void testDefaultBuildBridgeCreatesShortHorizontalBridge() {
        map.setLevelItemAt(4, 3, LevelItem.WATER);

        assertTrue(level.buildBridge(3, 4));
        assertEquals(1, level.getBridges().size());
        Bridge created = level.getBridges().get(0);
        assertAll(
                () -> assertEquals(Bridge.SHORT_LENGTH, created.getLength()),
                () -> assertTrue(created.isHorizontal()),
                () -> assertEquals(new Position(3, 4), created.getStartPosition()),
                () -> assertEquals(500 - Bridge.SHORT_COST, budget.getBalance()),
                () -> assertEquals(LevelItem.ROAD, map.levelItemAt(4, 3)),
                () -> assertTrue(level.isBridgeAt(new Position(3, 4))),
                () -> assertFalse(level.isBridgeAt(new Position(4, 4))),
                () -> assertEquals(Set.of(new Position(3, 4)), created.getWaterPositions())
        );
    }

    @Test
    void testBuildShortMiddleAndLongBridgesOnWaterPlaceRoadsAndTrackWater() {
        // 1 hosszú vízszintes
        map.setLevelItemAt(2, 2, LevelItem.WATER);
        assertTrue(level.buildBridge(2, 2, Bridge.SHORT_LENGTH, true));

        // 3 hosszú vízszintes
        for (int x = 5; x <= 7; x++) {
            map.setLevelItemAt(4, x, LevelItem.WATER);
        }
        assertTrue(level.buildBridge(5, 4, Bridge.MIDDLE_LENGTH, true));

        // 3 hosszú függőleges
        for (int y = 3; y <= 5; y++) {
            map.setLevelItemAt(y, 12, LevelItem.WATER);
        }
        assertTrue(level.buildBridge(12, 3, Bridge.MIDDLE_LENGTH, false));

        // 5 hosszú függőleges
        for (int y = 10; y <= 14; y++) {
            map.setLevelItemAt(y, 15, LevelItem.WATER);
        }
        assertTrue(level.buildBridge(15, 10, Bridge.LONG_LENGTH, false));

        int expectedBalance = 500 - Bridge.SHORT_COST - (2 * Bridge.MIDDLE_COST) - Bridge.LONG_COST;
        assertEquals(4, level.getBridges().size());
        assertEquals(expectedBalance, budget.getBalance());

        for (Bridge bridge : level.getBridges()) {
            for (Position p : bridge.getPositions()) {
                assertEquals(LevelItem.ROAD, map.levelItemAt(p));
                assertTrue(level.isBridgeAt(p));
                assertTrue(bridge.getWaterPositions().contains(p));
            }
        }
    }

    @Test
    void testBuildBridgeAllowedOnMixedRoadWaterAndEmptyTerrain() {
        map.setLevelItemAt(6, 2, LevelItem.ROAD);
        map.setLevelItemAt(6, 3, LevelItem.WATER);
        map.setLevelItemAt(6, 4, LevelItem.EMPTY);

        assertTrue(level.buildBridge(2, 6, Bridge.MIDDLE_LENGTH, true));
        assertEquals(500 - Bridge.MIDDLE_COST, budget.getBalance());
        assertEquals(LevelItem.ROAD, map.levelItemAt(6, 2));
        assertEquals(LevelItem.ROAD, map.levelItemAt(6, 3));
        assertEquals(LevelItem.ROAD, map.levelItemAt(6, 4));
        assertEquals(Set.of(new Position(3, 6)), level.getBridges().get(0).getWaterPositions());
    }

    @Test
    void testBuildBridgeRejectsInvalidLengthOutOfBoundsOverlapAndForbiddenTerrain() {
        // Érvénytelen hosszak
        assertFalse(level.buildBridge(2, 2, 0, true));
        assertFalse(level.buildBridge(2, 2, 2, true));
        assertFalse(level.buildBridge(2, 2, 4, false));
        assertFalse(level.buildBridge(2, 2, 6, true));

        // Pályahatáron kívül
        assertFalse(level.buildBridge(-1, 5, Bridge.SHORT_LENGTH, true));
        assertFalse(level.buildBridge(18, 5, Bridge.MIDDLE_LENGTH, true));
        assertFalse(level.buildBridge(16, 5, Bridge.LONG_LENGTH, true));
        assertFalse(level.buildBridge(5, 18, Bridge.MIDDLE_LENGTH, false));
        assertFalse(level.buildBridge(5, 16, Bridge.LONG_LENGTH, false));
        assertEquals(500, budget.getBalance());
        assertTrue(level.getBridges().isEmpty());

        // Átfedő hidak elutasítása (ugyanabban az irányban és keresztezve is)
        assertTrue(level.buildBridge(4, 8, Bridge.MIDDLE_LENGTH, true));
        assertFalse(level.buildBridge(3, 8, Bridge.MIDDLE_LENGTH, true));
        assertFalse(level.buildBridge(5, 8, Bridge.SHORT_LENGTH, true));
        assertFalse(level.buildBridge(5, 7, Bridge.MIDDLE_LENGTH, false));
        assertEquals(1, level.getBridges().size());

        // Tiltott tereptípusok (város, ipar, erdő, garázs, megálló)
        List<LevelItem> forbidden = List.of(
                LevelItem.CITY, LevelItem.INDUSTRY, LevelItem.FOREST, LevelItem.GARAGE, LevelItem.STATION
        );
        int row = 12;
        for (int i = 0; i < forbidden.size(); i++) {
            LevelItem blocker = forbidden.get(i);
            int col = 2 + i * 2;
            map.setLevelItemAt(row, col, LevelItem.WATER);
            map.setLevelItemAt(row, col + 1, blocker);
            int balanceBefore = budget.getBalance();
            assertFalse(level.buildBridge(col, row, Bridge.MIDDLE_LENGTH, true),
                    "Híd nem épülhet rá erre a tereptípusra: " + blocker);
            assertEquals(balanceBefore, budget.getBalance());
            assertEquals(LevelItem.WATER, map.levelItemAt(row, col));
            assertEquals(blocker, map.levelItemAt(row, col + 1));
        }
    }

    @Test
    void testBuildBridgeRejectsInsufficientFundsWithoutMutatingMap() {
        // 19 < SHORT_COST (20)
        budget.charge(budget.getBalance() - 19);
        map.setLevelItemAt(1, 1, LevelItem.WATER);
        assertFalse(level.buildBridge(1, 1, Bridge.SHORT_LENGTH, true));
        assertEquals(LevelItem.WATER, map.levelItemAt(1, 1));
        assertEquals(19, budget.getBalance());

        // 49 < MIDDLE_COST (50), de 1 hosszú még belefér
        budget.earn(30); // 49
        map.setLevelItemAt(3, 2, LevelItem.WATER);
        map.setLevelItemAt(3, 3, LevelItem.WATER);
        assertFalse(level.buildBridge(1, 3, Bridge.MIDDLE_LENGTH, true));
        assertEquals(LevelItem.WATER, map.levelItemAt(3, 2));
        assertEquals(49, budget.getBalance());
        assertTrue(level.buildBridge(1, 3, Bridge.SHORT_LENGTH, true));
        assertEquals(29, budget.getBalance());

        // 99 < LONG_COST (100)
        budget.earn(70); // 99
        for (int x = 5; x <= 9; x++) {
            map.setLevelItemAt(7, x, LevelItem.WATER);
        }
        assertFalse(level.buildBridge(5, 7, Bridge.LONG_LENGTH, true));
        assertEquals(LevelItem.WATER, map.levelItemAt(7, 5));
        assertEquals(99, budget.getBalance());
    }

    @Test
    void testCanConnectAndPathfindingRestrictBridgeEntryToEndpointsAlongAxis() {
        // 1. 1 hosszú vízszintes híd: (2, 2)
        assertTrue(level.buildBridge(2, 2, Bridge.SHORT_LENGTH, true));
        level.buildRoad(1, 2);
        level.buildRoad(3, 2);
        level.buildRoad(2, 1);
        level.buildRoad(2, 3);

        assertEquals(2, level.findPath(new Position(1, 2), new Position(3, 2)).size());
        assertTrue(level.findPath(new Position(2, 1), new Position(2, 3)).isEmpty());
        assertTrue(level.findPath(new Position(2, 1), new Position(3, 2)).isEmpty());

        // 2. 3 hosszú vízszintes híd: (2, 6), (3, 6), (4, 6)
        assertTrue(level.buildBridge(2, 6, Bridge.MIDDLE_LENGTH, true));
        level.buildRoad(1, 6);
        level.buildRoad(5, 6);
        level.buildRoad(3, 5); // középső elemhez oldalról
        level.buildRoad(2, 5); // végponthoz rossz irányból

        assertEquals(4, level.findPath(new Position(1, 6), new Position(5, 6)).size());
        assertTrue(level.findPath(new Position(3, 5), new Position(5, 6)).isEmpty());
        assertTrue(level.findPath(new Position(2, 5), new Position(5, 6)).isEmpty());

        // 3. 3 hosszú függőleges híd: (9, 2), (9, 3), (9, 4)
        assertTrue(level.buildBridge(9, 2, Bridge.MIDDLE_LENGTH, false));
        level.buildRoad(9, 1);
        level.buildRoad(9, 5);
        level.buildRoad(8, 2); // oldalról a felső végponthoz

        assertEquals(4, level.findPath(new Position(9, 1), new Position(9, 5)).size());
        assertTrue(level.findPath(new Position(8, 2), new Position(9, 5)).isEmpty());

        // 4. 5 hosszú függőleges híd: (14, 2)..(14, 6)
        assertTrue(level.buildBridge(14, 2, Bridge.LONG_LENGTH, false));
        level.buildRoad(14, 1);
        level.buildRoad(14, 7);
        level.buildRoad(13, 4); // középső mező mellé
        level.buildRoad(13, 2); // végpont mellé oldalról

        assertEquals(6, level.findPath(new Position(14, 1), new Position(14, 7)).size());
        assertTrue(level.findPath(new Position(13, 4), new Position(14, 7)).isEmpty());
        assertTrue(level.findPath(new Position(13, 2), new Position(14, 7)).isEmpty());
    }

    @Test
    void testBridgeVisualGeneratesBuiltAndShadowSpritesForAllThreeLengths() {
        BridgeVisual visual = new BridgeVisual();
        int[] lengths = {Bridge.SHORT_LENGTH, Bridge.MIDDLE_LENGTH, Bridge.LONG_LENGTH};

        for (int len : lengths) {
            for (boolean horizontal : new boolean[]{true, false}) {
                int expectedW = horizontal ? len * 32 : 32;
                int expectedH = horizontal ? 32 : len * 32;

                Bridge bridge = new Bridge(new Position(1, 1), len, horizontal);
                Image built = visual.getBridgeImage(bridge, 32, 32);
                Image builtCached = visual.getBridgeImage(bridge, 32, 32);
                assertNotNull(built);
                assertSame(built, builtCached);
                assertEquals(expectedW, built.getWidth(null));
                assertEquals(expectedH, built.getHeight(null));

                Image shadow = visual.getShadowBridgeImage(len, horizontal, 32, 32);
                Image shadowCached = visual.getShadowBridgeImage(len, horizontal, 32, 32);
                assertNotNull(shadow);
                assertSame(shadow, shadowCached);
                assertEquals(expectedW, shadow.getWidth(null));
                assertEquals(expectedH, shadow.getHeight(null));
            }
        }
    }
}
