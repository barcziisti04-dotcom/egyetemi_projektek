package com.team1.mini_transport_tycoon.persistence;

import java.util.Objects;

public class HighScore {
    public final String name;
    public final String difficulty;
    public final int score;
    
    public HighScore(String name, String difficulty, int score){
        this.name = name;
        this.difficulty = difficulty;
        this.score = score;
    }

    @Override
    public int hashCode() {
        int hash = 5;
        hash = 89 * hash + Objects.hashCode(this.name);
        hash = 89 * hash + Objects.hashCode(this.difficulty);
        hash = 89 * hash + this.score;
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final HighScore other = (HighScore) obj;
        
        return this.score == other.score &&
               Objects.equals(this.name, other.name) &&
               Objects.equals(this.difficulty, other.difficulty);
    }   

    @Override
    public String toString() {
        return name + " (" + difficulty + ") " + score;
    }
    
    
}
