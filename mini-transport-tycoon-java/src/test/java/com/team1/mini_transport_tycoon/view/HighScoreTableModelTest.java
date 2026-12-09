package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.persistence.HighScore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class HighScoreTableModelTest {

    @Test
    void testColumnsAndRows() {
        HighScoreTableModel model = new HighScoreTableModel(new ArrayList<>(List.of(
                new HighScore("Anna", "", 900),
                new HighScore("Béla", "", 400))));

        assertEquals(3, model.getColumnCount());
        assertEquals("Helyezés", model.getColumnName(0));
        assertEquals("Név", model.getColumnName(1));
        assertEquals("Pontszám", model.getColumnName(2));

        assertEquals(2, model.getRowCount());
        assertEquals(1, model.getValueAt(0, 0), "A helyezés 1-től számozódik");
        assertEquals("Anna", model.getValueAt(0, 1));
        assertEquals(900, model.getValueAt(0, 2));
        assertEquals(2, model.getValueAt(1, 0));
        assertEquals("Béla", model.getValueAt(1, 1));
    }

    @Test
    void testEmptyTable() {
        assertEquals(0, new HighScoreTableModel(new ArrayList<>()).getRowCount());
    }
}
