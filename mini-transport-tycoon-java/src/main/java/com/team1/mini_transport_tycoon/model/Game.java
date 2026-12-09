package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.persistence.Database;
import com.team1.mini_transport_tycoon.persistence.GameSaver;
import com.team1.mini_transport_tycoon.persistence.HighScore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;

// A játék fő belépési pontja, amely összefogja a pályát, és eredetileg az adatbázist.
public class Game {
    public static final int ROWS = 60;
    public static final int COLS = 80;
    public GameLevel gameLevel = null;
    private final Database database;
    private Budget budget;

    public Game() {
        database = new Database();
        budget = new Budget(); // meg lehet adni kezdő összeget is. Az üres konstruktor az alapértelmezett értékere inicializál
        MapFactory.preloadModel();
    }

    public Game(Database database) {
        this(database, new Budget());
    }

    Game(Database database, Budget budget) {
        this.database = database;
        this.budget = budget;
    }

    public int getBalance() {
        return budget.getBalance();
    }

    // Új játék: új pálya a kezdő egyenleggel (csőd után is újra lehessen kezdeni)
    public void newGame() {
        budget = new Budget();
        loadGame();
    }

    public void loadGame(){
        if (gameLevel != null) gameLevel.dispose();
        gameLevel = new GameLevel(ROWS,COLS, budget);
    }

    // Játék mentése JSON fájlba
    public void saveGame(Path file) throws IOException {
        if (gameLevel == null) throw new IllegalStateException("Nincs betöltött pálya");
        GameSaver.save(gameLevel, budget.getBalance(), gameLevel.timer.getElapsedMillis(), file);
    }

    // Mentett játék betöltése JSON fájlból; hiba esetén a jelenlegi játék változatlan marad
    public void loadSavedGame(Path file) throws IOException {
        GameSaver.LoadedGame loaded = GameSaver.load(file);
        if (gameLevel != null) gameLevel.dispose();
        budget = loaded.budget();
        gameLevel = loaded.level();
        gameLevel.timer.setElapsedMillis(loaded.elapsedMillis());
    }


    public boolean isLevelLoaded(){ return gameLevel != null; }
    public int getLevelRows(){ return gameLevel.rows; }
    public int getLevelCols(){ return gameLevel.cols; }
    public LevelItem getItem(int row, int col){ return gameLevel.map.levelItemAt(row,col); }
    public boolean isGameEnded(){ return budget.getBalance() <= 0; }
    
    public void saveResult(String name, int score) {
        if (gameLevel != null) {
            database.storeHighScore(name, "", score);
        }
    }
    
    public ArrayList<HighScore> getTop10(String difficulty) {
        return database.getTop10ByDifficulty(difficulty);
    }
}
