package com.team1.mini_transport_tycoon.timer;

public interface Timer {
    static Timer getInstance(){
        return GameTimer.INSTANCE;
    }
    void addTickFunction(Runnable function);
    void removeTickFunction(Runnable function);
    void addAnimationFunction(Runnable function);

    void start();
    void pause();
    void togglePause();
    boolean isRunning();
    double getSpeedMultiplier();
    void reset();
    void setSpeedMultiplier(double multiplier);
    int getElapsedSeconds();
    int getElapsedMillis();
    void setElapsedMillis(int millis); // mentett játék betöltésekor
    int getGameTimerDelay();
}
