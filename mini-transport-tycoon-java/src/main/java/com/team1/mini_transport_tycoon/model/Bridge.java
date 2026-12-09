package com.team1.mini_transport_tycoon.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Bridge {
    public static final int SHORT_LENGTH = 1;
    public static final int MIDDLE_LENGTH = 3;
    public static final int LONG_LENGTH = 5;
    public static final int SHORT_COST = 20;
    public static final int MIDDLE_COST = 50;
    public static final int LONG_COST = 100;

    private final Position startPosition;
    private final int length;
    private final boolean horizontal;
    private final List<Position> positions;
    private final Set<Position> waterPositions = new HashSet<>();

    public Bridge(Position startPosition, int length, boolean horizontal) {
        if (startPosition == null) {
            throw new IllegalArgumentException("Start position cannot be null");
        }
        if (length != SHORT_LENGTH && length != LONG_LENGTH && length != MIDDLE_LENGTH) {
            throw new IllegalArgumentException("Bridge length must be 1 or 3 or 5");
        }
        this.startPosition = startPosition;
        this.length = length;
        this.horizontal = horizontal;
        this.positions = Collections.unmodifiableList(computePositions(startPosition.x, startPosition.y, length, horizontal));
    }

    public static List<Position> computePositions(int startX, int startY, int length, boolean horizontal) {
        List<Position> result = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            int x = horizontal ? startX + i : startX;
            int y = horizontal ? startY : startY + i;
            result.add(new Position(x, y));
        }
        return result;
    }

    public static int getCost(int length) {
        if (length == SHORT_LENGTH) {
            return SHORT_COST;
        } else if (length == LONG_LENGTH) {
            return LONG_COST;
        } else if (length == MIDDLE_LENGTH)
            return MIDDLE_COST;
        throw new IllegalArgumentException("Bridge length must be 1 or 3 or 5");
    }

    public int getCost() {
        return getCost(length);
    }

    public Position getStartPosition() {
        return startPosition;
    }

    public Position getEndPosition() {
        return positions.get(positions.size() - 1);
    }

    public int getLength() {
        return length;
    }

    public boolean isHorizontal() {
        return horizontal;
    }

    public List<Position> getPositions() {
        return positions;
    }

    public void addWaterPosition(Position pos) {
        if (positions.contains(pos)) {
            waterPositions.add(pos);
        }
    }

    public Set<Position> getWaterPositions() {
        return Collections.unmodifiableSet(waterPositions);
    }

    /**
     * Ellenőrzi, hogy két szomszédos mező között engedélyezett-e az áthaladás a híd szabályai szerint.
     * A hídra felhajtani és onnan lehajtani kizárólag a két végpontján (első és utolsó mező),
     * a híd irányának megfelelő irányból lehet.
     */
    public boolean canConnect(Position from, Position to) {
        boolean fromIn = positions.contains(from);
        boolean toIn = positions.contains(to);
        if (!fromIn && !toIn) {
            return true;
        }
        if (fromIn && toIn) {
            return horizontal ? (from.y == to.y && Math.abs(from.x - to.x) == 1)
                              : (from.x == to.x && Math.abs(from.y - to.y) == 1);
        }

        Position bridgeTile = fromIn ? from : to;
        Position outsideTile = fromIn ? to : from;
        Position first = positions.get(0);
        Position last = positions.get(positions.size() - 1);

        if (horizontal) {
            if (bridgeTile.equals(first) && outsideTile.equals(new Position(first.x - 1, first.y))) {
                return true;
            }
            if (bridgeTile.equals(last) && outsideTile.equals(new Position(last.x + 1, last.y))) {
                return true;
            }
        } else {
            if (bridgeTile.equals(first) && outsideTile.equals(new Position(first.x, first.y - 1))) {
                return true;
            }
            if (bridgeTile.equals(last) && outsideTile.equals(new Position(last.x, last.y + 1))) {
                return true;
            }
        }
        return false;
    }
}
