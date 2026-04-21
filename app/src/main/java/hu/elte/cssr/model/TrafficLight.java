package hu.elte.cssr.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Phase-cycling traffic light placed at road intersections.
 * Each active direction has a configurable green duration (1–30 s).
 * A vehicle may enter the tile only when its approach direction is green.
 */
public class TrafficLight implements Serializable {
    private final Tile tile;
    private final List<Direction> activeDirections;
    private final Map<Direction, Float> greenDurations;
    private float elapsed;
    private int currentPhaseIndex;

    public TrafficLight(Tile tile, List<Direction> directions) {
        this.tile = tile;
        this.activeDirections = new ArrayList<>(directions);
        this.greenDurations = new EnumMap<>(Direction.class);
        for (Direction d : directions) {
            greenDurations.put(d, 5.0f);
        }
        this.elapsed = 0;
        this.currentPhaseIndex = 0;
    }

    public void update(float delta) {
        if (activeDirections.isEmpty()) return;
        elapsed += delta;
        Direction current = activeDirections.get(currentPhaseIndex);
        float duration = greenDurations.getOrDefault(current, 5.0f);
        if (elapsed >= duration) {
            elapsed -= duration;
            currentPhaseIndex = (currentPhaseIndex + 1) % activeDirections.size();
        }
    }

    public boolean isGreen(Direction approachDirection) {
        if (activeDirections.isEmpty()) return true;
        Direction greenDir = activeDirections.get(currentPhaseIndex);
        return approachDirection == greenDir || approachDirection == greenDir.opposite();
    }

    public Direction getCurrentGreenDirection() {
        if (activeDirections.isEmpty()) return null;
        return activeDirections.get(currentPhaseIndex);
    }

    public float getGreenDuration(Direction direction) {
        return greenDurations.getOrDefault(direction, 5.0f);
    }

    public void setGreenDuration(Direction direction, float seconds) {
        if (seconds < 1.0f) seconds = 1.0f;
        if (seconds > 30.0f) seconds = 30.0f;
        greenDurations.put(direction, seconds);
    }

    public Tile getTile() { return tile; }
    public List<Direction> getActiveDirections() { return activeDirections; }
}
