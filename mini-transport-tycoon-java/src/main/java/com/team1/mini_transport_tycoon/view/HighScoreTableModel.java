package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.persistence.HighScore;

import java.util.ArrayList;
import javax.swing.table.AbstractTableModel;


public class HighScoreTableModel extends AbstractTableModel{
    private final ArrayList<HighScore> highScores;
    private final String[] colName = new String[]{ "Helyezés", "Név", "Pontszám" };
    
    public HighScoreTableModel(ArrayList<HighScore> highScores){
        this.highScores = highScores;
    }

    @Override
    public int getRowCount() { return highScores.size(); }

    @Override
    public int getColumnCount() { return 3; }

    @Override
    public Object getValueAt(int r, int c) {
        HighScore h = highScores.get(r);
        if      (c == 0) return r+1;
        else if (c == 1) return h.name;
        return h.score;
    }

    @Override
    public String getColumnName(int i) { return colName[i]; }    

}
