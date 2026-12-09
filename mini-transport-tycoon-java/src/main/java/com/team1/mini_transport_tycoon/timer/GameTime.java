package com.team1.mini_transport_tycoon.timer;

// Játékbeli idő: minden tick 10 játékperc, így egy nap 144 tick (normál sebességen 36 másodperc)
public final class GameTime {
    public static final int MINUTES_PER_TICK = 10;
    public static final int MINUTES_PER_DAY = 24 * 60;

    private GameTime() {}

    // Az eltelt valós (timer) időből a játékban eltelt percek száma
    public static int totalMinutes(int elapsedMillis) {
        return elapsedMillis / GameTimer.BASE_DELAY_MS * MINUTES_PER_TICK;
    }

    // Hányadik nap van (1-től számozva)
    public static int day(int elapsedMillis) {
        return totalMinutes(elapsedMillis) / MINUTES_PER_DAY + 1;
    }

    // Pl. „3. nap 14:20”
    public static String format(int elapsedMillis) {
        int minutes = totalMinutes(elapsedMillis);
        int minuteOfDay = minutes % MINUTES_PER_DAY;
        return String.format("%d. nap %02d:%02d", day(elapsedMillis), minuteOfDay / 60, minuteOfDay % 60);
    }
}
