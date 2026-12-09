package com.team1.mini_transport_tycoon.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class Forest implements ChangingObject {
    private static final double GROWTH_PROBABILITY = 0.0005;

    public static class ForestField {
        public static final int TREE_TYPE_COUNT = 7; // Number of different tree types
        private final int[][] trees = new int[3][3];
        private int treeCount;
        public ForestField() {
            this.treeCount = 0;
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    trees[i][j] = 0;
                }
            }
            int initialTreeCount = (int) (Math.random() * 4) + 1; // 1-4 random trees
            int k = 0;
            while (k < initialTreeCount) {
                int x = (int) (Math.random() * 3);
                int y = (int) (Math.random() * 3);
                if  (trees[x][y] == 0) {
                    trees[x][y] = (int) (Math.random() * TREE_TYPE_COUNT) + 1; // Random tree type
                    k++;
                    treeCount++;
                }
            }
        }
        // Mentett állásból
        public ForestField(int[][] savedTrees) {
            this.treeCount = 0;
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    trees[i][j] = savedTrees[i][j];
                    if (trees[i][j] != 0) treeCount++;
                }
            }
        }
        public void grow() {
            if (treeCount < 9 && Math.random() > 1 - GROWTH_PROBABILITY) {
                int x = (int) (Math.random() * 3);
                int y = (int) (Math.random() * 3);
                if (trees[x][y] == 0) {
                    trees[x][y] = (int) (Math.random() * TREE_TYPE_COUNT) + 1; // Random tree type
                    treeCount++;
                }
            }
        }
        public int getTreeCount() {
            return treeCount;
        }
        public int[][] getTrees() {
            return trees;
        }
    }
    private final Map<Position, ForestField> forestFields;
    private final GameMap map;
    public Forest(List<Position> positions, GameMap map) {
        this.map = map;
        forestFields = new ConcurrentHashMap<>(positions.size());
        for (Position pos : positions) {
            forestFields.put(pos, new ForestField());
        }

    }
    // Mentett állásból: mezőnként a 3x3-as fatípus-tömb
    public Forest(GameMap map, Map<Position, int[][]> savedFields) {
        this.map = map;
        forestFields = new ConcurrentHashMap<>(savedFields.size());
        for (Map.Entry<Position, int[][]> entry : savedFields.entrySet()) {
            forestFields.put(entry.getKey(), new ForestField(entry.getValue()));
        }
    }
    public List<Position> getPositions() {
        return List.copyOf(forestFields.keySet());
    }
    public Map<Position, ForestField> getForestFields() {
        return forestFields;
    }
    public void removeForestField(Position p) {
        forestFields.remove(p);
    }
    @Override
    public void update() {
        Map<Position, ForestField> newForestFields = new HashMap<>();
        for (Position fieldPosition : forestFields.keySet()) {
            ForestField field = forestFields.get(fieldPosition);
            field.grow();

            if (field.getTreeCount() >= 3 && Math.random() > 1 - GROWTH_PROBABILITY) {
                Optional<Position> pos = map.tryToGrow(fieldPosition, LevelItem.FOREST);
                if (pos.isPresent()) {
                    Position newFieldPos = pos.get();
                    newForestFields.put(newFieldPos, new ForestField());
                    map.setLevelItemAt(newFieldPos.y, newFieldPos.x, LevelItem.FOREST);
                }
            }
        }
        forestFields.putAll(newForestFields);

    }
}
