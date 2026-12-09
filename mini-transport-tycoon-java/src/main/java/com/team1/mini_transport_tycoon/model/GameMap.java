package com.team1.mini_transport_tycoon.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class GameMap {
    public static final int ROAD_COST = 10;
    public static final int FOREST_CLEAR_COST = 100;
    private final LevelItem [][] map;
    private final int rows;
    private final int cols;
    public GameMap(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        map = new LevelItem[rows][cols];
        Arrays.stream(map).forEach(item -> Arrays.fill(item, LevelItem.EMPTY));
    }

    public LevelItem[][] getMap() {
        return map;
    }
    public int getRows() {
        return rows;
    }
    public int getCols() {
        return cols;
    }
    public LevelItem levelItemAt(Position pos) {
        return map[pos.y][pos.x];
    }
    public LevelItem levelItemAt(int y, int x) {
        return map[y][x];
    }
    public void setLevelItemAt(Position pos, LevelItem item) {
        map[pos.y][pos.x] = item;
    }
    public void setLevelItemAt(int y, int x, LevelItem item) {
        map[y][x] = item;
    }
    public Optional<Position> tryToGrow(Position fieldPosition, LevelItem item) {
        List<Position> randomNeighbours = fieldPosition.getNeighbours();
        Collections.shuffle(randomNeighbours);
        Optional<Position> newPosition = randomNeighbours.stream()
                .filter(this::isValidPosition)
                .filter(pos -> map[pos.y][pos.x] == LevelItem.EMPTY)
                .findFirst();
        newPosition.ifPresent(position -> map[position.y][position.x] = item);
        return newPosition;
    }

    public boolean isValidPosition(Position position) {
        return (position.x >= 0 && position.y >= 0 && position.x < cols && position.y < rows);
    }
}
