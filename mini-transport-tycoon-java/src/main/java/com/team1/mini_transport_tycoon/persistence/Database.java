package com.team1.mini_transport_tycoon.persistence;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;

public class Database {
    private final String tableName = "highscore";
    private final Connection conn;

    public Database() {
        this(defaultJdbcUrl());
    }

    public Database(String jdbcUrl) {
        try {
            Class.forName("org.sqlite.JDBC");
            Connection c = DriverManager.getConnection(jdbcUrl);
            initializeSchema(c);
            this.conn = c;
        } catch (Exception ex) {
            throw new RuntimeException("Database initialization failed", ex);
        }
    }

    private static String defaultJdbcUrl() {
        try {
            Path dbDir = Paths.get("data");
            Files.createDirectories(dbDir);
            return "jdbc:sqlite:" + dbDir.resolve("mini_transport_tycoon.db").toAbsolutePath();
        } catch (Exception ex) {
            throw new RuntimeException("Database initialization failed", ex);
        }
    }

    public void close() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
        } catch (Exception ignored) {
        }
    }

    private void initializeSchema(Connection connection) throws Exception {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + tableName + " (" +
                "Id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "Name TEXT NOT NULL, " +
                "Difficulty TEXT NOT NULL, " +
                "Score INTEGER NOT NULL" +
                ")"
            );
        }
    }

    public boolean storeHighScore(String name, String difficulty, int score) {
        String safeName = name == null ? "" : name;
        String safeDifficulty = difficulty == null ? "" : difficulty;
        String sql = "INSERT INTO " + tableName + " (Name, Difficulty, Score) VALUES(?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, safeName);
            stmt.setString(2, safeDifficulty);
            stmt.setInt(3, score);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("storeToDatabase error: " + e.getMessage());
            return false;
        }
    }

    public ArrayList<HighScore> getTop10ByDifficulty(String difficulty) {
        ArrayList<HighScore> scores = new ArrayList<>();
        String safeDifficulty = difficulty == null ? "" : difficulty;
        String sql = "SELECT Name, Score FROM " + tableName + " WHERE Difficulty = ? ORDER BY Score DESC LIMIT 10";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, safeDifficulty);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    scores.add(new HighScore(rs.getString("Name"), safeDifficulty, rs.getInt("Score")));
                }
            }
        } catch (Exception e) {
            System.out.println("Query error: " + e.getMessage());
        }
        return scores;
    }
}
