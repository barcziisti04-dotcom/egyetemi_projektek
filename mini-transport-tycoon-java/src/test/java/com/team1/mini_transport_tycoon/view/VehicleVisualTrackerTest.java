package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Budget;
import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.GameMap;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleVisualTrackerTest {

    private static final double EPS = 1e-5;
    private static final double ROAD_HALF_WIDTH = 3.0 / 8.0;

    @Test
    void testAllEight90DegreeTurnsStayStrictlyOnRoadForAllVehicleTypes() {
        record TurnCase(String name, List<Position> tiles, Direction expectedStartDir, Direction expectedEndDir) {}

        List<TurnCase> cases = List.of(
                new TurnCase("RIGHT->DOWN", List.of(p(3, 5), p(4, 5), p(5, 5), p(5, 6), p(5, 7)), Direction.RIGHT, Direction.DOWN),
                new TurnCase("RIGHT->UP", List.of(p(3, 5), p(4, 5), p(5, 5), p(5, 4), p(5, 3)), Direction.RIGHT, Direction.UP),
                new TurnCase("LEFT->DOWN", List.of(p(7, 5), p(6, 5), p(5, 5), p(5, 6), p(5, 7)), Direction.LEFT, Direction.DOWN),
                new TurnCase("LEFT->UP", List.of(p(7, 5), p(6, 5), p(5, 5), p(5, 4), p(5, 3)), Direction.LEFT, Direction.UP),
                new TurnCase("DOWN->RIGHT", List.of(p(5, 3), p(5, 4), p(5, 5), p(6, 5), p(7, 5)), Direction.DOWN, Direction.RIGHT),
                new TurnCase("DOWN->LEFT", List.of(p(5, 3), p(5, 4), p(5, 5), p(4, 5), p(3, 5)), Direction.DOWN, Direction.LEFT),
                new TurnCase("UP->RIGHT", List.of(p(5, 7), p(5, 6), p(5, 5), p(6, 5), p(7, 5)), Direction.UP, Direction.RIGHT),
                new TurnCase("UP->LEFT", List.of(p(5, 7), p(5, 6), p(5, 5), p(4, 5), p(3, 5)), Direction.UP, Direction.LEFT)
        );

        for (TurnCase tc : cases) {
            for (VehicleType type : VehicleType.values()) {
                GameMap map = new GameMap(12, 12);
                for (Position tile : tc.tiles) {
                    map.setLevelItemAt(tile, LevelItem.ROAD);
                }
                GameLevel level = new GameLevel(map, new Budget(10000), List.of(), List.of(), List.of(), List.of());
                try {
                    Position start = tc.tiles.get(0);
                    Position corner = tc.tiles.get(2);
                    Position end = tc.tiles.get(tc.tiles.size() - 1);

                    Vehicle v = new Vehicle(start, type);
                    level.getVehicles().add(v);
                    level.setRoute(v, List.of(end));

                    VehicleVisualTracker tracker = new VehicleVisualTracker();
                    tracker.updateVehicle(v, 15.0);

                    boolean sawStartDirBeforeCorner = false;
                    boolean reachedEnd = false;
                    boolean sawEndDirAfterCorner = false;
                    double prevX = v.visualX;
                    double prevY = v.visualY;

                    for (int tick = 0; tick < 30; tick++) {
                        level.stepVehicles();
                        for (int frame = 0; frame < 15; frame++) {
                            tracker.updateVehicle(v, 15.0);
                            assertOnRoadAndOrthogonal(level, v, prevX, prevY, 0.25, tc.name + " / " + type);
                            prevX = v.visualX;
                            prevY = v.visualY;

                            double distToCorner = Math.hypot(v.visualX - corner.x, v.visualY - corner.y);
                            if (distToCorner > 0.45 && (tick > 0 || frame >= 10)
                                    && (v.getPosition().equals(start) || v.getPosition().equals(tc.tiles.get(1)))) {
                                assertEquals(tc.expectedStartDir, tracker.getVisualDirection(v),
                                        tc.name + " / " + type + " before corner");
                                sawStartDirBeforeCorner = true;
                            }
                            if (v.getPosition().equals(end) && !v.stopped) {
                                reachedEnd = true;
                            }
                            if (v.getPosition().equals(end) && tracker.getVisualDirection(v) == tc.expectedEndDir) {
                                sawEndDirAfterCorner = true;
                            }
                        }
                        if (v.getPosition().equals(end) && v.stopped) {
                            reachedEnd = true;
                            break;
                        }
                    }
                    assertTrue(sawStartDirBeforeCorner, "Did not face start leg in " + tc.name + " / " + type);
                    assertTrue(reachedEnd, "Vehicle did not reach end in " + tc.name + " / " + type);
                    assertTrue(sawEndDirAfterCorner, "Visual direction did not switch cleanly after turn in " + tc.name);
                } finally {
                    level.dispose();
                }
            }
        }
    }

    @Test
    void testConsecutiveTurnsSCurveAndULoopAtMultipleSpeedsAndLagBursts() {
        List<Position> sCurve = List.of(p(2, 5), p(3, 5), p(4, 5), p(4, 6), p(5, 6), p(6, 6));
        List<Position> uLoop = List.of(p(3, 3), p(4, 3), p(5, 3), p(5, 4), p(5, 5), p(4, 5), p(3, 5), p(3, 4));

        double[] speedModes = {15.0, 7.5, 3.75}; // 1x, 2x, 4x

        // S-kanyar különböző sebességeken és tick-torlódásnál
        for (double framesPerTick : speedModes) {
            runLoopScenario("S-curve " + framesPerTick, sCurve, List.of(p(6, 6), p(2, 5)),
                    VehicleType.TAXI, framesPerTick, 1, 25);
            runLoopScenario("S-curve burst " + framesPerTick, sCurve, List.of(p(6, 6), p(2, 5)),
                    VehicleType.TAXI, framesPerTick, 2, 16);
        }

        // Szűk 3x3 U-hurok
        for (double framesPerTick : speedModes) {
            runLoopScenario("U-loop " + framesPerTick, uLoop, List.of(p(5, 3), p(5, 5), p(3, 5), p(3, 3)),
                    VehicleType.VAN, framesPerTick, 1, 35);
            runLoopScenario("U-loop burst " + framesPerTick, uLoop, List.of(p(5, 3), p(5, 5), p(3, 5), p(3, 3)),
                    VehicleType.VAN, framesPerTick, 2, 20);
        }
    }

    @Test
    void testDeadEndStationStopAnd180DegreeUTurnStayOnRoad() {
        GameMap map = new GameMap(10, 10);
        List<Position> roadTiles = List.of(p(2, 5), p(3, 5), p(4, 5), p(5, 5));
        for (Position tile : roadTiles) {
            map.setLevelItemAt(tile, LevelItem.ROAD);
        }
        map.setLevelItemAt(5, 2, LevelItem.STATION);
        map.setLevelItemAt(5, 5, LevelItem.STATION);

        GameLevel level = new GameLevel(map, new Budget(10000), List.of(), List.of(), List.of(), List.of());
        try {
            Vehicle v = new Vehicle(p(2, 5), VehicleType.BUS);
            level.getVehicles().add(v);
            level.setRoute(v, List.of(p(5, 5), p(2, 5)));

            VehicleVisualTracker tracker = new VehicleVisualTracker();
            tracker.updateVehicle(v, 15.0);

            boolean reachedRightStation = false;
            boolean returnedLeftStation = false;
            double prevX = v.visualX;
            double prevY = v.visualY;

            for (int tick = 0; tick < 50; tick++) {
                level.stepVehicles();
                if (v.getPosition().equals(p(5, 5)) && v.stopped) {
                    reachedRightStation = true;
                }
                if (reachedRightStation && v.getPosition().equals(p(2, 5)) && v.stopped) {
                    returnedLeftStation = true;
                }
                for (int frame = 0; frame < 15; frame++) {
                    tracker.updateVehicle(v, 15.0);
                    assertOnRoadAndOrthogonal(level, v, prevX, prevY, 0.35, "180-deg dead-end station");
                    prevX = v.visualX;
                    prevY = v.visualY;
                }
            }
            assertTrue(reachedRightStation, "Vehicle should stop at far dead-end station");
            assertTrue(returnedLeftStation, "Vehicle should U-turn and return to origin station");
        } finally {
            level.dispose();
        }
    }

    @Test
    void testCornerStationStopAndRightOrLeftDepartureStayOnRoad() {
        // Jobbra kanyarodó indulás sarokmegállóból: (3,5)->(4,5)->[STATION (5,5)]->(5,6)->(5,7)
        runCornerStationScenario("Corner station RIGHT turn",
                List.of(p(3, 5), p(4, 5), p(5, 5), p(5, 6), p(5, 7)),
                p(5, 5), p(5, 7));

        // Balra kanyarodó indulás sarokmegállóból: (3,5)->(4,5)->[STATION (5,5)]->(5,4)->(5,3)
        runCornerStationScenario("Corner station LEFT turn",
                List.of(p(3, 5), p(4, 5), p(5, 5), p(5, 4), p(5, 3)),
                p(5, 5), p(5, 3));
    }

    @Test
    void testLiveMidTileRouteChangeStaysOnRoad() {
        GameMap map = new GameMap(10, 10);
        // T-elágazás a (3,5) mezőnél: (2,5)-(3,5)-(4,5)-(5,5) + (3,4)-(3,3)
        for (Position tile : List.of(p(2, 5), p(3, 5), p(4, 5), p(5, 5), p(3, 4), p(3, 3))) {
            map.setLevelItemAt(tile, LevelItem.ROAD);
        }
        GameLevel level = new GameLevel(map, new Budget(10000), List.of(), List.of(), List.of(), List.of());
        try {
            Vehicle v = new Vehicle(p(2, 5), VehicleType.TAXI);
            level.getVehicles().add(v);
            level.setRoute(v, List.of(p(5, 5), p(2, 5)));

            VehicleVisualTracker tracker = new VehicleVisualTracker();
            tracker.updateVehicle(v, 15.0);

            double prevX = v.visualX;
            double prevY = v.visualY;
            boolean rerouted = false;
            boolean reachedNewDest = false;

            for (int tick = 0; tick < 35; tick++) {
                level.stepVehicles();
                for (int frame = 0; frame < 15; frame++) {
                    tracker.updateVehicle(v, 15.0);
                    assertOnRoadAndOrthogonal(level, v, prevX, prevY, 0.35, "Live mid-tile route edit");
                    prevX = v.visualX;
                    prevY = v.visualY;

                    if (!rerouted && v.getPosition().equals(p(3, 5)) && v.visualX > 3.15) {
                        level.setRoute(v, List.of(p(3, 3), p(2, 5)));
                        rerouted = true;
                    }
                    if (rerouted && v.getPosition().equals(p(3, 3))) {
                        reachedNewDest = true;
                    }
                }
            }
            assertTrue(rerouted, "Should trigger route edit mid-tile at (3,5)");
            assertTrue(reachedNewDest, "Vehicle should reach new destination (3,3) after reroute");
        } finally {
            level.dispose();
        }
    }

    private static void runLoopScenario(String label, List<Position> roadTiles, List<Position> stops,
                                        VehicleType type, double framesPerTick, int ticksPerBatch, int batches) {
        GameMap map = new GameMap(10, 10);
        for (Position tile : roadTiles) {
            map.setLevelItemAt(tile, LevelItem.ROAD);
        }
        GameLevel level = new GameLevel(map, new Budget(10000), List.of(), List.of(), List.of(), List.of());
        try {
            Vehicle v = new Vehicle(roadTiles.get(0), type);
            level.getVehicles().add(v);
            level.setRoute(v, stops);

            VehicleVisualTracker tracker = new VehicleVisualTracker();
            tracker.updateVehicle(v, framesPerTick);

            double prevX = v.visualX;
            double prevY = v.visualY;
            int frames = Math.max(1, (int) Math.round(framesPerTick));
            double maxStep = Math.max(0.45, (ticksPerBatch * 1.1) / frames);

            for (int b = 0; b < batches; b++) {
                for (int t = 0; t < ticksPerBatch; t++) {
                    level.stepVehicles();
                }
                for (int f = 0; f < frames; f++) {
                    tracker.updateVehicle(v, framesPerTick);
                    assertOnRoadAndOrthogonal(level, v, prevX, prevY, maxStep, label);
                    prevX = v.visualX;
                    prevY = v.visualY;
                }
            }
        } finally {
            level.dispose();
        }
    }

    private static void runCornerStationScenario(String label, List<Position> tiles,
                                                 Position stationPos, Position finalPos) {
        GameMap map = new GameMap(10, 10);
        for (Position tile : tiles) {
            map.setLevelItemAt(tile, LevelItem.ROAD);
        }
        map.setLevelItemAt(stationPos, LevelItem.STATION);

        GameLevel level = new GameLevel(map, new Budget(10000), List.of(), List.of(), List.of(), List.of());
        try {
            Vehicle v = new Vehicle(tiles.get(0), VehicleType.TAXI);
            level.getVehicles().add(v);
            level.setRoute(v, List.of(stationPos, finalPos));

            VehicleVisualTracker tracker = new VehicleVisualTracker();
            tracker.updateVehicle(v, 15.0);

            boolean stoppedAtCorner = false;
            boolean reachedFinal = false;
            double prevX = v.visualX;
            double prevY = v.visualY;

            for (int tick = 0; tick < 35; tick++) {
                level.stepVehicles();
                if (v.getPosition().equals(stationPos) && v.stopped) {
                    stoppedAtCorner = true;
                }
                for (int frame = 0; frame < 15; frame++) {
                    tracker.updateVehicle(v, 15.0);
                    assertOnRoadAndOrthogonal(level, v, prevX, prevY, 0.35, label);
                    prevX = v.visualX;
                    prevY = v.visualY;
                }
                if (v.getPosition().equals(finalPos)) {
                    reachedFinal = true;
                    break;
                }
            }
            assertTrue(stoppedAtCorner, label + ": vehicle should stop at corner station");
            assertTrue(reachedFinal, label + ": vehicle should depart corner station and reach destination");
        } finally {
            level.dispose();
        }
    }

    private static void assertOnRoadAndOrthogonal(GameLevel level, Vehicle v, double prevX, double prevY,
                                                  double maxStep, String context) {
        double vx = v.visualX;
        double vy = v.visualY;

        assertTrue(isInsideRoadCorridor(level, vx, vy, ROAD_HALF_WIDTH + EPS),
                context + ": left paved road at (" + vx + ", " + vy + ")");
        assertTrue(isInsideRoadCorridor(level, vx, vy, VehicleVisualTracker.LANE_OFFSET + EPS),
                context + ": drifted outside lane corridor at (" + vx + ", " + vy + ")");

        double dx = Math.abs(vx - prevX);
        double dy = Math.abs(vy - prevY);
        assertTrue(Math.hypot(dx, dy) <= maxStep,
                context + ": unexpected jump from (" + prevX + "," + prevY + ") to (" + vx + "," + vy + ")");

        if (dx > EPS && dy > EPS) {
            // Single frame may cross an intersection corner, finishing one axis and starting the other
            assertTrue(dx + dy <= maxStep,
                    context + ": diagonal shortcut detected from (" + prevX + "," + prevY + ") to (" + vx + "," + vy + ")");
            assertTrue(isOnRightHandLaneLine(vx, vy),
                    context + ": post-corner point (" + vx + "," + vy + ") does not lie on an orthogonal lane line");
        }
    }

    private static boolean isOnRightHandLaneLine(double vx, double vy) {
        double fracX = Math.abs(vx - Math.round(vx));
        double fracY = Math.abs(vy - Math.round(vy));
        return Math.abs(fracX - VehicleVisualTracker.LANE_OFFSET) <= EPS
                || Math.abs(fracY - VehicleVisualTracker.LANE_OFFSET) <= EPS;
    }

    private static boolean isInsideRoadCorridor(GameLevel level, double vx, double vy, double halfWidth) {
        int tx = (int) Math.round(vx);
        int ty = (int) Math.round(vy);
        if (!isRoadOrStation(level, tx, ty)) {
            return false;
        }
        // Center intersection box
        if (Math.abs(vx - tx) <= halfWidth && Math.abs(vy - ty) <= halfWidth) {
            return true;
        }
        // Horizontal arm to left/right connected road
        if (Math.abs(vy - ty) <= halfWidth) {
            if (vx >= tx && vx <= tx + 0.5 + EPS && isConnectedRoad(level, tx, ty, tx + 1, ty)) {
                return true;
            }
            if (vx <= tx && vx >= tx - 0.5 - EPS && isConnectedRoad(level, tx, ty, tx - 1, ty)) {
                return true;
            }
        }
        // Vertical arm to up/down connected road
        if (Math.abs(vx - tx) <= halfWidth) {
            if (vy >= ty && vy <= ty + 0.5 + EPS && isConnectedRoad(level, tx, ty, tx, ty + 1)) {
                return true;
            }
            if (vy <= ty && vy >= ty - 0.5 - EPS && isConnectedRoad(level, tx, ty, tx, ty - 1)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isRoadOrStation(GameLevel level, int x, int y) {
        Position pos = new Position(x, y);
        return level.map.isValidPosition(pos)
                && (level.map.levelItemAt(pos) == LevelItem.ROAD || level.map.levelItemAt(pos) == LevelItem.STATION);
    }

    private static boolean isConnectedRoad(GameLevel level, int x1, int y1, int x2, int y2) {
        return isRoadOrStation(level, x2, y2) && level.canMoveBetween(new Position(x1, y1), new Position(x2, y2));
    }

    private static Position p(int x, int y) {
        return new Position(x, y);
    }
}
