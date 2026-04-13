package hu.elte.cssr.view;

import hu.elte.cssr.model.*;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class VehicleRenderer implements ViewConstants {

    private final GameMap         gameMap;
    private VehicleManager        vehicleManager;

    private final Map<Integer, Double> visualAngles = new HashMap<>();
    private static final double        LANE         = 0.13;

    VehicleRenderer(GameMap gameMap) {
        this.gameMap = gameMap;
    }

    void setVehicleManager(VehicleManager vm) { this.vehicleManager = vm; }

    void draw(GraphicsContext gc) {
        if (vehicleManager == null) return;
        List<Vehicle> vehicles = vehicleManager.getVehicles();

        for (Vehicle v : vehicles) {
            if (v.getCurrentTile() == null) continue;

            List<Tile> path = v.getPath();
            Direction movingDir = null;
            if (path != null && v.getPathIndex() + 1 < path.size()) {
                movingDir = tileDir(path.get(v.getPathIndex()), path.get(v.getPathIndex() + 1));
            }

            double targetAngle = dirToAngle(movingDir != null ? movingDir : v.getTravelDirection());
            double visualAngle = visualAngles.getOrDefault(v.getId(), targetAngle);
            double delta       = angleDelta(visualAngle, targetAngle);
            visualAngle       += Math.min(Math.abs(delta), 10.0) * Math.signum(delta);
            visualAngles.put(v.getId(), visualAngle);

            boolean isTurning = Math.abs(angleDelta(visualAngle, targetAngle)) > 8.0;
            vehicleManager.setTurning(v.getId(), isTurning);

            double drawX, drawY;
            if (movingDir != null && !isTurning) {
                Tile from = path.get(v.getPathIndex());
                Tile to   = path.get(v.getPathIndex() + 1);
                float t   = Math.min(1.0f, v.getMoveProgress());
                double[] lc0 = laneCentre(from, movingDir);
                double[] lc1 = laneCentre(to,   movingDir);
                drawX = lc0[0] + (lc1[0] - lc0[0]) * t;
                drawY = lc0[1] + (lc1[1] - lc0[1]) * t;
            } else {
                Direction hold  = movingDir != null ? movingDir : v.getTravelDirection();
                double[]  lc    = laneCentre(v.getCurrentTile(), hold);
                drawX = lc[0];
                drawY = lc[1];
            }

            drawVehicle(gc, v, drawX, drawY, visualAngle);
        }

        Set<Integer> ids = new HashSet<>();
        for (Vehicle v : vehicles) ids.add(v.getId());
        visualAngles.keySet().retainAll(ids);
    }

    private void drawVehicle(GraphicsContext gc, Vehicle v,
                             double cx, double cy, double visualAngle) {
        double T  = BASE_TILE_SIZE;
        double vw = T * 0.20;
        double vh = T * 0.34;

        Color body;
        String type = v.getTypeName();
        if (type.contains("Bus"))
            body = type.contains("Mini") ? Color.rgb(30, 110, 210) : Color.rgb(220, 165, 20);
        else
            body = type.contains("Small") ? Color.rgb(190, 60, 40) : Color.rgb(110, 60, 170);

        Color roof    = body.brighter();
        Color outline = body.darker().darker();

        gc.save();
        gc.translate(cx, cy);
        gc.rotate(visualAngle);

        gc.setFill(Color.rgb(0, 0, 0, 0.20));
        gc.fillRoundRect(-vw / 2.0 + 1, -vh / 2.0 + 2, vw, vh, 4, 4);

        gc.setFill(body);
        gc.fillRoundRect(-vw / 2.0, -vh / 2.0, vw, vh, 4, 4);

        gc.setFill(roof);
        gc.fillRoundRect(-vw / 2.0 + 1, -vh / 2.0 + 1, vw - 2, vh * 0.30, 2, 2);

        gc.setStroke(outline);
        gc.setLineWidth(0.8);
        gc.strokeRoundRect(-vw / 2.0, -vh / 2.0, vw, vh, 4, 4);

        gc.setFill(Color.rgb(190, 230, 255, 0.80));
        gc.fillRect(-vw / 2.0 + 2, -vh / 2.0 + 2, vw - 4, vh * 0.17);

        gc.setFill(Color.rgb(255, 255, 200, 0.95));
        gc.fillOval(-vw / 2.0 + 1,   -vh / 2.0 + 1, 2.5, 1.8);
        gc.fillOval( vw / 2.0 - 3.5, -vh / 2.0 + 1, 2.5, 1.8);

        gc.restore();
        gc.setLineWidth(1);
    }

    private double[] laneCentre(Tile tile, Direction dir) {
        double T   = BASE_TILE_SIZE;
        double tcx = tile.getX() * T + T / 2.0;
        double tcy = tile.getY() * T + T / 2.0;
        if (dir == null) return new double[]{tcx, tcy};
        return switch (dir) {
            case EAST  -> new double[]{ tcx, tcy - T * LANE };
            case WEST  -> new double[]{ tcx, tcy + T * LANE };
            case SOUTH -> new double[]{ tcx + T * LANE, tcy };
            case NORTH -> new double[]{ tcx - T * LANE, tcy };
        };
    }

    private Direction tileDir(Tile from, Tile to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY();
        if (dx ==  1) return Direction.EAST;
        if (dx == -1) return Direction.WEST;
        if (dy ==  1) return Direction.SOUTH;
        return Direction.NORTH;
    }

    private static double angleDelta(double from, double to) {
        double d = ((to - from) % 360 + 360) % 360;
        return d > 180 ? d - 360 : d;
    }

    private static double dirToAngle(Direction d) {
        if (d == null) return 0;
        return switch (d) {
            case NORTH -> 0;
            case EAST  -> 90;
            case SOUTH -> 180;
            case WEST  -> 270;
        };
    }
}