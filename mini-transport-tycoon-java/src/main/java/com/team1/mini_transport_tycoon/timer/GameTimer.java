package com.team1.mini_transport_tycoon.timer;

import java.util.ArrayList;
import java.util.List;

public class GameTimer implements Timer {
    public static final int BASE_DELAY_MS = 250;
    public static final double TICKS_PER_SECOND = 1000.0 / BASE_DELAY_MS;
    static final GameTimer INSTANCE = new GameTimer(BASE_DELAY_MS);
    static final int FPS = 60;
    private final javax.swing.Timer gameTimer;
    private final javax.swing.Timer animationTimer;
    private final int baseDelay;
    private int milliSecondsElapsed = 0;
    private double speedMultiplier = 1.0;
    
    private final List<Runnable> tickFunctions = new ArrayList<>();
    private final List<Runnable> animationFunctions = new ArrayList<>();

    private GameTimer(int baseDelay) {
        this.baseDelay = baseDelay;
        
        gameTimer = new javax.swing.Timer(baseDelay, e -> doTick());

        animationTimer = new javax.swing.Timer(1000 / FPS, e -> doAnimationTick());
    }
    //package private for GameTimerTest
    void doTick() {
        milliSecondsElapsed += baseDelay;
        for (Runnable fn : new ArrayList<>(tickFunctions)) fn.run();
    }

    void doAnimationTick() {
        for (Runnable fn : new ArrayList<>(animationFunctions)) fn.run();
    }

    public int getGameTimerDelay() {
        return gameTimer.getDelay();
    }
    int getAnimationTimerDelay() {
        return animationTimer.getDelay();
    }



    @Override
    public void addTickFunction(Runnable function) {
        if (!tickFunctions.contains(function)) {
            tickFunctions.add(function);
        }
    }
    @Override
    public void removeTickFunction(Runnable function) {
        tickFunctions.remove(function);
    }
    @Override
    public void addAnimationFunction(Runnable function) {
        if (!animationFunctions.contains(function)) {
            animationFunctions.add(function);
        }
    }
    @Override
    public void start() {
        gameTimer.start();
        animationTimer.start();
    }

    @Override
    public void pause() {
        gameTimer.stop();
        animationTimer.stop();
    }

    @Override
    public void togglePause() {
        if (gameTimer.isRunning()) {
            pause();
        } else {
            start();
        }
    }
    @Override
    public boolean isRunning() {
        return gameTimer.isRunning();
    }

    @Override
    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    @Override
    public void reset() {
        milliSecondsElapsed = 0;
        speedMultiplier = 1.0;
        gameTimer.setDelay(baseDelay);
    }

    @Override
    public void setSpeedMultiplier(double multiplier) {
        if (multiplier <= 0) return;
        speedMultiplier = multiplier;
        int newDelay = (int) (baseDelay / multiplier);
        gameTimer.setDelay(newDelay);
    }

    @Override
    public int getElapsedSeconds() {
        return milliSecondsElapsed / 1000;
    }

    @Override
    public int getElapsedMillis() {
        return milliSecondsElapsed;
    }

    @Override
    public void setElapsedMillis(int millis) {
        milliSecondsElapsed = millis;
    }
}
