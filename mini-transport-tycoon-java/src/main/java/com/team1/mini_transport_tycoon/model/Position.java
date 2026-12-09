package com.team1.mini_transport_tycoon.model;

import java.util.ArrayList;
import java.util.List;

public class Position {
    public int x, y; //TODO: nem lehetne private, csak getterei lehetnének?

    public Position(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Position position = (Position) obj;
        return x == position.x && y == position.y;
    }
    @Override
    public int hashCode() {
        return  101 * x + y;
    }
    public List<Position> getNeighbours() {
        List<Position> neighbours = new ArrayList<>();
        neighbours.add(new Position(x + 1, y)); // Right
        neighbours.add(new Position(x - 1, y)); // Left
        neighbours.add(new Position(x, y + 1)); // Down
        neighbours.add(new Position(x, y - 1)); // Up
        return neighbours;
    }

}
