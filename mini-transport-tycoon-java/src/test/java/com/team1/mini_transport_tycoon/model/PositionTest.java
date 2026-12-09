package com.team1.mini_transport_tycoon.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

public class PositionTest {

    @Test
    public void testPositionEquality() {
        Position p1 = new Position(5, 8);
        Position p2 = new Position(5, 8);
        Position p3 = new Position(6, 8);

        assertEquals(p1, p2, "Két azonos X, Y koordinátájú pozíciónak egyenlőnek kell lennie.");
        assertNotEquals(p1, p3, "Eltérő koordináták esetén nem lehetnek egyenlőek.");
        assertEquals(p1.hashCode(), p2.hashCode(), "Azonos objektumok hash kódjának egyeznie kell.");
    }

    @Test
    public void testGetNeighbours() {
        Position center = new Position(10, 10);

        List<Position> neighbours = center.getNeighbours();

        assertEquals(4, neighbours.size(), "Minden belső mezőnek 4 szomszédja van.");
        assertTrue(neighbours.contains(new Position(11, 10)), "Tartalmaznia kell a jobb oldali szomszédot.");
        assertTrue(neighbours.contains(new Position(9, 10)), "Tartalmaznia kell a bal oldali szomszédot.");
        assertTrue(neighbours.contains(new Position(10, 11)), "Tartalmaznia kell az alsó szomszédot.");
        assertTrue(neighbours.contains(new Position(10, 9)), "Tartalmaznia kell a felső szomszédot.");
    }
}