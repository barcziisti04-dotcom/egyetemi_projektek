package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tracks continuous visual positions for vehicles along orthogonal right-hand lanes
 * so turns, consecutive corners, U-turns, and route changes stay strictly on the road.
 */
public class VehicleVisualTracker {

    public static final double LANE_OFFSET = 3.0 / 16.0;
    private static final double EPS = 1e-6;
    private static final double MAX_SNAP_DISTANCE = 4.0;

    private record Point2D(double x, double y) {}

    private record Waypoint(double x, double y, Direction facing) {}

    private static final class TrackState {
        Position lastLogicalPos;
        Direction lastArrivalDir;
        Direction visualDir;
        final Deque<Waypoint> queue = new ArrayDeque<>();
        double lastTargetX;
        double lastTargetY;
        double lastFramesPerTick;
        double frameStep;
    }

    private final Map<Integer, TrackState> states = new HashMap<>();

    public static double laneOffsetX(Direction dir) {
        return dir == null ? 0.0 : -dir.dy * LANE_OFFSET;
    }

    public static double laneOffsetY(Direction dir) {
        return dir == null ? 0.0 : dir.dx * LANE_OFFSET;
    }

    public void clear() {
        states.clear();
    }

    public void retainAll(Set<Integer> activeVehicleIds) {
        states.keySet().retainAll(activeVehicleIds);
    }

    public Direction getVisualDirection(Vehicle v) {
        TrackState state = states.get(v.id);
        if (state != null && state.visualDir != null) {
            return state.visualDir;
        }
        return fallbackDirection(v);
    }

    public double[] getRenderPosition(Vehicle v) {
        if (v.visualX != -1 || v.visualY != -1) {
            return new double[]{v.visualX, v.visualY};
        }
        Position pos = v.getPosition();
        Position nextTile = nextPathTile(v);
        Position afterNext = afterNextPathTile(v);
        Direction dIn = directionBetween(v.lastPos, pos);
        Direction dOut = directionBetween(pos, nextTile);
        Direction dAfter = directionBetween(nextTile, afterNext);
        Waypoint initial = computeTarget(pos, dIn, nextTile, dOut, dAfter, v.getMoveProgress(), fallbackDirection(v));
        return new double[]{initial.x, initial.y};
    }

    public void updateVehicle(Vehicle v, double framesPerTick) {
        Position pos = v.getPosition();
        Position nextTile = nextPathTile(v);
        Position afterNext = afterNextPathTile(v);
        Direction dOut = directionBetween(pos, nextTile);
        Direction dAfter = directionBetween(nextTile, afterNext);
        List<Position> steps = v.drainRecentSteps();

        TrackState state = states.get(v.id);
        if (state == null || (v.visualX == -1 && v.visualY == -1)) {
            Direction dIn = directionBetween(v.lastPos, pos);
            Waypoint initial = computeTarget(pos, dIn, nextTile, dOut, dAfter, v.getMoveProgress(), fallbackDirection(v));
            v.visualX = initial.x;
            v.visualY = initial.y;

            TrackState created = new TrackState();
            created.lastLogicalPos = pos;
            created.lastArrivalDir = dIn;
            created.visualDir = initial.facing;
            created.lastTargetX = initial.x;
            created.lastTargetY = initial.y;
            created.lastFramesPerTick = framesPerTick;
            created.frameStep = 0.0;
            states.put(v.id, created);
            return;
        }

        if (steps.isEmpty() && !pos.equals(state.lastLogicalPos)) {
            if (directionBetween(state.lastLogicalPos, pos) != null) {
                steps = List.of(pos);
            } else {
                snapToCurrentTarget(v, state, pos, nextTile, dOut, dAfter, framesPerTick);
                return;
            }
        }

        for (int i = 0; i < steps.size(); i++) {
            Position curr = steps.get(i);
            if (curr.equals(state.lastLogicalPos)) {
                continue;
            }
            Direction stepIn = directionBetween(state.lastLogicalPos, curr);
            if (stepIn == null) {
                snapToCurrentTarget(v, state, pos, nextTile, dOut, dAfter, framesPerTick);
                return;
            }
            Direction stepOut = (i + 1 < steps.size())
                    ? directionBetween(curr, steps.get(i + 1))
                    : (curr.equals(pos) ? dOut : null);

            Point2D en = entryPoint(curr, stepIn, stepOut);
            Point2D ex = exitPoint(curr, stepIn, stepOut);

            Point2D prevPt = tailPoint(v, state);
            if (Math.abs(en.x - prevPt.x) > EPS && Math.abs(en.y - prevPt.y) > EPS) {
                double pivotX = stepIn.dy == 0 ? prevPt.x : en.x;
                double pivotY = stepIn.dy == 0 ? en.y : prevPt.y;
                Direction moveDir = cardinalDirection(pivotX - prevPt.x, pivotY - prevPt.y, stepIn);
                Direction pivotFacing = isOpposite(moveDir, state.lastArrivalDir) ? stepIn : moveDir;
                appendWaypoint(state.queue, pivotX, pivotY, pivotFacing);
            }

            appendWaypoint(state.queue, en.x, en.y, stepIn);
            if (Math.hypot(ex.x - en.x, ex.y - en.y) > EPS) {
                Direction uTurnFacing = cardinalDirection(ex.x - en.x, ex.y - en.y, stepOut);
                appendWaypoint(state.queue, ex.x, ex.y, uTurnFacing);
            }

            state.lastLogicalPos = curr;
            state.lastArrivalDir = stepIn;
        }

        Direction dIn = state.lastArrivalDir != null ? state.lastArrivalDir : directionBetween(v.lastPos, pos);
        Waypoint target = computeTarget(pos, dIn, nextTile, dOut, dAfter, v.getMoveProgress(), fallbackDirection(v));

        Point2D tail = tailPoint(v, state);
        if (Math.abs(target.x - tail.x) > EPS && Math.abs(target.y - tail.y) > EPS) {
            double pivotX;
            double pivotY;
            if (dOut != null) {
                if (dOut.dy == 0) {
                    pivotX = tail.x;
                    pivotY = target.y;
                } else {
                    pivotX = target.x;
                    pivotY = tail.y;
                }
            } else {
                if (Math.abs(tail.y - pos.y) > Math.abs(tail.x - pos.x)) {
                    pivotX = tail.x;
                    pivotY = target.y;
                } else {
                    pivotX = target.x;
                    pivotY = tail.y;
                }
            }
            Direction moveDir = cardinalDirection(pivotX - tail.x, pivotY - tail.y, target.facing);
            Direction pivotFacing = (dOut != null && dIn != null && isOpposite(moveDir, dIn)) ? dOut : moveDir;
            appendWaypoint(state.queue, pivotX, pivotY, pivotFacing);
        }

        advanceAlongPolyline(v, state, target, framesPerTick);
    }

    private void snapToCurrentTarget(Vehicle v, TrackState state, Position pos, Position nextTile,
                                     Direction dOut, Direction dAfter, double framesPerTick) {
        Direction dIn = directionBetween(v.lastPos, pos);
        Waypoint target = computeTarget(pos, dIn, nextTile, dOut, dAfter, v.getMoveProgress(), fallbackDirection(v));
        state.queue.clear();
        v.visualX = target.x;
        v.visualY = target.y;
        state.lastLogicalPos = pos;
        state.lastArrivalDir = dIn;
        state.visualDir = target.facing;
        state.lastTargetX = target.x;
        state.lastTargetY = target.y;
        state.lastFramesPerTick = framesPerTick;
        state.frameStep = 0.0;
    }

    private void advanceAlongPolyline(Vehicle v, TrackState state, Waypoint target, double framesPerTick) {
        double totalRemaining = computeTotalRemaining(v.visualX, v.visualY, state.queue, target);
        if (totalRemaining <= EPS) {
            v.visualX = target.x;
            v.visualY = target.y;
            state.queue.clear();
            state.visualDir = target.facing;
            state.lastTargetX = target.x;
            state.lastTargetY = target.y;
            state.lastFramesPerTick = framesPerTick;
            state.frameStep = 0.0;
            return;
        }
        if (totalRemaining > MAX_SNAP_DISTANCE) {
            v.visualX = target.x;
            v.visualY = target.y;
            state.queue.clear();
            state.visualDir = target.facing;
            state.lastTargetX = target.x;
            state.lastTargetY = target.y;
            state.lastFramesPerTick = framesPerTick;
            state.frameStep = 0.0;
            return;
        }

        double safeFrames = Math.max(1.0, framesPerTick);
        double baseStep = (v.type.speed / 100.0) / safeFrames;
        if (Math.abs(target.x - state.lastTargetX) > EPS
                || Math.abs(target.y - state.lastTargetY) > EPS
                || Math.abs(safeFrames - state.lastFramesPerTick) > 0.01
                || state.frameStep <= 0.0) {
            state.frameStep = Math.max(baseStep * 0.5, totalRemaining / safeFrames);
            state.lastTargetX = target.x;
            state.lastTargetY = target.y;
            state.lastFramesPerTick = safeFrames;
        }

        double budget = state.frameStep;
        while (budget > EPS) {
            boolean fromQueue = !state.queue.isEmpty();
            Waypoint next = fromQueue ? state.queue.peekFirst() : target;
            double dx = next.x - v.visualX;
            double dy = next.y - v.visualY;
            double segDist = Math.hypot(dx, dy);

            if (segDist <= EPS) {
                v.visualX = next.x;
                v.visualY = next.y;
                if (fromQueue) {
                    state.queue.pollFirst();
                    continue;
                }
                state.visualDir = target.facing;
                break;
            }

            state.visualDir = next.facing != null ? next.facing : cardinalDirection(dx, dy, state.visualDir);
            if (budget >= segDist) {
                v.visualX = next.x;
                v.visualY = next.y;
                budget -= segDist;
                if (fromQueue) {
                    state.queue.pollFirst();
                } else {
                    break;
                }
            } else {
                double ratio = budget / segDist;
                v.visualX += dx * ratio;
                v.visualY += dy * ratio;
                budget = 0.0;
            }
        }
    }

    private static double computeTotalRemaining(double startX, double startY, Deque<Waypoint> queue, Waypoint target) {
        double total = 0.0;
        double curX = startX;
        double curY = startY;
        for (Waypoint wp : queue) {
            total += Math.hypot(wp.x - curX, wp.y - curY);
            curX = wp.x;
            curY = wp.y;
        }
        total += Math.hypot(target.x - curX, target.y - curY);
        return total;
    }

    private static Point2D tailPoint(Vehicle v, TrackState state) {
        Waypoint last = state.queue.peekLast();
        return last != null ? new Point2D(last.x, last.y) : new Point2D(v.visualX, v.visualY);
    }

    private static void appendWaypoint(Deque<Waypoint> queue, double x, double y, Direction facing) {
        Waypoint last = queue.peekLast();
        if (last != null && Math.hypot(last.x - x, last.y - y) <= EPS) {
            return;
        }
        queue.addLast(new Waypoint(x, y, facing));
    }

    private static Waypoint computeTarget(Position pos, Direction dIn, Position nextTile,
                                          Direction dOut, Direction dAfter,
                                          double progress, Direction fallback) {
        if (nextTile != null && dOut != null) {
            Point2D startPt = exitPoint(pos, dIn, dOut);
            Point2D endPt = entryPoint(nextTile, dOut, dAfter);
            double clamped = clamp(progress, 0.0, 1.0);
            double tx = startPt.x + (endPt.x - startPt.x) * clamped;
            double ty = startPt.y + (endPt.y - startPt.y) * clamped;
            return new Waypoint(tx, ty, dOut);
        }
        Direction parkDir = dIn != null ? dIn : fallback;
        Point2D parkPt = entryPoint(pos, parkDir, null);
        return new Waypoint(parkPt.x, parkPt.y, parkDir);
    }

    private static Point2D entryPoint(Position tile, Direction dIn, Direction dOut) {
        if (dIn == null && dOut == null) {
            return new Point2D(tile.x, tile.y);
        }
        if (dIn == null) {
            return new Point2D(tile.x + laneOffsetX(dOut), tile.y + laneOffsetY(dOut));
        }
        if (dOut == null || dIn == dOut || isOpposite(dIn, dOut)) {
            return new Point2D(tile.x + laneOffsetX(dIn), tile.y + laneOffsetY(dIn));
        }
        // 90-degree turn: intersection of incoming and outgoing right-hand lanes
        return new Point2D(
                tile.x + laneOffsetX(dIn) + laneOffsetX(dOut),
                tile.y + laneOffsetY(dIn) + laneOffsetY(dOut)
        );
    }

    private static Point2D exitPoint(Position tile, Direction dIn, Direction dOut) {
        if (dOut == null) {
            return entryPoint(tile, dIn, null);
        }
        if (dIn == null || dIn == dOut || isOpposite(dIn, dOut)) {
            return new Point2D(tile.x + laneOffsetX(dOut), tile.y + laneOffsetY(dOut));
        }
        // 90-degree turn: start outgoing leg from the exact corner lane intersection
        return new Point2D(
                tile.x + laneOffsetX(dIn) + laneOffsetX(dOut),
                tile.y + laneOffsetY(dIn) + laneOffsetY(dOut)
        );
    }

    private static Position nextPathTile(Vehicle v) {
        if (v.stopped || v.currentPath == null || v.currentPath.isEmpty()) {
            return null;
        }
        return v.currentPath.get(0);
    }

    private static Position afterNextPathTile(Vehicle v) {
        if (v.stopped || v.currentPath == null || v.currentPath.size() < 2) {
            return null;
        }
        return v.currentPath.get(1);
    }

    private static Direction directionBetween(Position from, Position to) {
        if (from == null || to == null) {
            return null;
        }
        return Direction.getDirection(to.x - from.x, to.y - from.y);
    }

    private static Direction fallbackDirection(Vehicle v) {
        return v.direction != null ? v.direction : Direction.RIGHT;
    }

    private static boolean isOpposite(Direction a, Direction b) {
        return a != null && b != null && a.dx == -b.dx && a.dy == -b.dy;
    }

    private static Direction cardinalDirection(double dx, double dy, Direction fallback) {
        if (Math.abs(dx) >= Math.abs(dy) && Math.abs(dx) > EPS) {
            return dx > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        if (Math.abs(dy) > EPS) {
            return dy > 0 ? Direction.DOWN : Direction.UP;
        }
        return fallback;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
