package com.team1.mini_transport_tycoon.timer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GameTimeTest {

    private static int millisForTicks(int ticks) {
        return ticks * GameTimer.BASE_DELAY_MS;
    }

    @Test
    void testStartOfGameIsFirstDayMidnight() {
        assertEquals(0, GameTime.totalMinutes(0));
        assertEquals(1, GameTime.day(0));
        assertEquals("1. nap 00:00", GameTime.format(0));
    }

    @Test
    void testEachTickIsTenMinutes() {
        assertEquals(10, GameTime.totalMinutes(millisForTicks(1)));
        assertEquals("1. nap 01:00", GameTime.format(millisForTicks(6)));
        // Egy tick közbeni idő nem számít még újabb 10 percnek
        assertEquals(10, GameTime.totalMinutes(millisForTicks(1) + GameTimer.BASE_DELAY_MS - 1));
    }

    @Test
    void testDayRollover() {
        assertEquals("1. nap 23:50", GameTime.format(millisForTicks(143)));
        assertEquals(2, GameTime.day(millisForTicks(144)));
        assertEquals("2. nap 00:00", GameTime.format(millisForTicks(144)));
        assertEquals("3. nap 14:20", GameTime.format(millisForTicks(2 * 144 + 86)));
    }
}
