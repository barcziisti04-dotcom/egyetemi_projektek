package com.team1.mini_transport_tycoon.timer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.*;

public class GameTimerTest {
    private GameTimer gameTimer;
    private int runnableAccumulator;
    private Runnable runnableTester = () -> {
        runnableAccumulator++;
    };

    @BeforeEach
    public void setUp() {
        gameTimer = (GameTimer) Timer.getInstance();
        gameTimer.reset();
        runnableAccumulator = 0;
    }

    @Test
    public void gameTimerTest() {
        assertNotNull(gameTimer);
    }

    @Test
    public void animationTimerExecutionTest() {
        gameTimer.addAnimationFunction(runnableTester);
        gameTimer.doAnimationTick();
        gameTimer.doAnimationTick();
        
        assertEquals(2, runnableAccumulator);
    }

    @Test
    public void gameTimerExecutionTest() {
        gameTimer.addTickFunction(runnableTester);
        for (int i = 0; i < 50; i++) {
            gameTimer.doTick();
        }
        
        assertEquals(50, runnableAccumulator);
    }

    @Test
    public void getElapsedSecondsTest() {
        int initialElapsed = gameTimer.getElapsedSeconds();
        for (int i = 0; i < 200; i++) {
            gameTimer.doTick();
        }
        
        assertEquals(50, gameTimer.getElapsedSeconds() - initialElapsed);

    }

    @Test
    public void startPauseAndToggleTest() {
        try {
            assertFalse(gameTimer.isRunning());
            gameTimer.start();
            assertTrue(gameTimer.isRunning());
            gameTimer.togglePause();
            assertFalse(gameTimer.isRunning(), "A váltás szünetelteti a futó időt");
            gameTimer.togglePause();
            assertTrue(gameTimer.isRunning(), "A váltás szünetből újraindítja");
        } finally {
            gameTimer.pause();
        }
        assertFalse(gameTimer.isRunning());
    }

    @Test
    public void speedMultiplierIsRememberedAndResetTest() {
        gameTimer.setSpeedMultiplier(4.0);
        assertEquals(4.0, gameTimer.getSpeedMultiplier());
        gameTimer.setSpeedMultiplier(0);
        gameTimer.setSpeedMultiplier(-2);
        assertEquals(4.0, gameTimer.getSpeedMultiplier(), "Nem pozitív szorzót figyelmen kívül hagy");
        assertEquals(62, gameTimer.getGameTimerDelay());

        gameTimer.reset();
        assertEquals(1.0, gameTimer.getSpeedMultiplier());
        assertEquals(GameTimer.BASE_DELAY_MS, gameTimer.getGameTimerDelay());
        assertEquals(0, gameTimer.getElapsedMillis());
    }

    @Test
    public void removedTickFunctionIsNotCalledTest() {
        gameTimer.addTickFunction(runnableTester);
        gameTimer.addTickFunction(runnableTester); // kétszer hozzáadva is csak egyszer fut
        gameTimer.doTick();
        assertEquals(1, runnableAccumulator);
        gameTimer.removeTickFunction(runnableTester);
        gameTimer.doTick();
        assertEquals(1, runnableAccumulator);
    }

    @Test
    public void setElapsedMillisTest() {
        gameTimer.setElapsedMillis(90_000);
        assertEquals(90_000, gameTimer.getElapsedMillis());
        assertEquals(90, gameTimer.getElapsedSeconds());
        gameTimer.doTick();
        assertEquals(90_000 + GameTimer.BASE_DELAY_MS, gameTimer.getElapsedMillis());
    }

    @Test
    public void setSpeedMultiplierTest() {
        gameTimer.setSpeedMultiplier(2);

        assertEquals(125, gameTimer.getGameTimerDelay());
        assertEquals(1000 / 60, gameTimer.getAnimationTimerDelay());
    }
}
