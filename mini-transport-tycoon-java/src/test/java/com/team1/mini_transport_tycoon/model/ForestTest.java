package com.team1.mini_transport_tycoon.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ForestTest {

    @Test
    void testRandomForestCreationAndRemoval() {
        GameMap map = new GameMap(8, 8);
        Position p1 = new Position(2, 2);
        Position p2 = new Position(3, 2);
        map.setLevelItemAt(p1, LevelItem.FOREST);
        map.setLevelItemAt(p2, LevelItem.FOREST);

        Forest forest = new Forest(List.of(p1, p2), map);
        assertEquals(2, forest.getPositions().size());
        assertTrue(forest.getPositions().containsAll(List.of(p1, p2)));

        for (Forest.ForestField field : forest.getForestFields().values()) {
            assertTrue(field.getTreeCount() >= 1 && field.getTreeCount() <= 4);
            int nonZero = 0;
            int[][] trees = field.getTrees();
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    if (trees[x][y] > 0) {
                        nonZero++;
                        assertTrue(trees[x][y] <= Forest.ForestField.TREE_TYPE_COUNT);
                    }
                }
            }
            assertEquals(field.getTreeCount(), nonZero);
        }

        forest.removeForestField(p1);
        assertEquals(1, forest.getPositions().size());
        assertNull(forest.getForestFields().get(p1));
    }

    @Test
    void testSavedForestFieldConstructorAndGrowth() {
        GameMap map = new GameMap(6, 6);
        Position origin = new Position(2, 2);
        map.setLevelItemAt(origin, LevelItem.FOREST);
        int[][] saved = {
                {1, 2, 0},
                {3, 0, 0},
                {0, 0, 0}
        };

        Forest forest = new Forest(map, Map.of(origin, saved));
        Forest.ForestField field = forest.getForestFields().get(origin);
        assertNotNull(field);
        assertEquals(3, field.getTreeCount());
        assertEquals(2, field.getTrees()[0][1]);

        for (int i = 0; i < 50_000; i++) {
            forest.update();
            if (field.getTreeCount() > 3 && forest.getPositions().size() > 1) {
                break;
            }
        }
        assertTrue(field.getTreeCount() > 3 && field.getTreeCount() <= 9,
                "A fák számának növekednie kellett az update során");
        assertTrue(forest.getPositions().size() > 1, "Az erdőnek át kellett terjednie szomszédos üres mezőre");
    }
}
