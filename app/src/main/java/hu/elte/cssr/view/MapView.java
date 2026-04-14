package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.*;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

class MapView implements ViewConstants {

    private final GameMap        gameMap;
    private final GameController controller;
    private final MapRenderer    renderer;
    private java.util.List<Tile> selectedTiles = new java.util.ArrayList<>();

    private Canvas mapCanvas;
    private Pane   mapViewport;

    private double  panX = 0, panY = 0;
    private double  dragAnchorX, dragAnchorY;
    private boolean wasDragged       = false;
    private boolean centredOnLoad    = false;
    private boolean buildingRoute    = false;
    private final List<Stop> pendingStops = new ArrayList<>();
    private Runnable onRouteFinished;

    private final Consumer<String>   statusUpdater;
    private final BiConsumer<Integer,Integer> cursorUpdater;
    private Consumer<hu.elte.cssr.model.TrafficLight> trafficLightConfigOpener;

    MapView(GameMap gameMap, GameController controller,
            Consumer<String> statusUpdater, BiConsumer<Integer,Integer> cursorUpdater) {
        this.gameMap       = gameMap;
        this.controller    = controller;
        this.renderer      = new MapRenderer(gameMap);
        this.statusUpdater = statusUpdater;
        this.cursorUpdater = cursorUpdater;
    }

    void setVehicleManager(VehicleManager vm) { renderer.setVehicleManager(vm); }
    void setTrafficLightConfigOpener(Consumer<hu.elte.cssr.model.TrafficLight> opener) { this.trafficLightConfigOpener = opener; }

    void startRouteBuild(Runnable onFinished) {
        buildingRoute = true;
        pendingStops.clear();
        onRouteFinished = onFinished;
    }

    List<Stop> getPendingStops() { return pendingStops; }

    void cancelRouteBuild() {
        buildingRoute = false;
        pendingStops.clear();
        onRouteFinished = null;
    }

    Pane build(ToolbarView toolbar) {
        int canvasW = gameMap.getWidth()  * BASE_TILE_SIZE;
        int canvasH = gameMap.getHeight() * BASE_TILE_SIZE;

        mapCanvas = new Canvas(canvasW, canvasH);
        renderer.drawMap(mapCanvas.getGraphicsContext2D());

        mapViewport = new Pane(mapCanvas);
        mapViewport.setStyle("-fx-background-color: " + C_MAP_BG + ";");
        mapViewport.setCursor(Cursor.OPEN_HAND);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(mapViewport.widthProperty());
        clip.heightProperty().bind(mapViewport.heightProperty());
        mapViewport.setClip(clip);

        mapViewport.setOnMousePressed(e -> {
            dragAnchorX = e.getX() - panX;
            dragAnchorY = e.getY() - panY;
            wasDragged  = false;
            mapViewport.setCursor(Cursor.CLOSED_HAND);
        });

        mapViewport.setOnMouseDragged(e -> {
            double newPX = e.getX() - dragAnchorX;
            double newPY = e.getY() - dragAnchorY;
            if (Math.abs(newPX - panX) + Math.abs(newPY - panY) > 3) wasDragged = true;
            panX = clampPanX(newPX);
            panY = clampPanY(newPY);
            applyTransform();
            cursorUpdater.accept(toTileX(e.getX()), toTileY(e.getY()));
        });

        mapViewport.setOnMouseReleased(e -> {
            ToolbarView.Tool tool = toolbar.getSelectedTool();
            mapViewport.setCursor(tool == ToolbarView.Tool.NONE ? Cursor.OPEN_HAND : Cursor.CROSSHAIR);
            if (!wasDragged) {
                int tx = toTileX(e.getX()), ty = toTileY(e.getY());
                if (buildingRoute) {
                    handleRouteBuildClick(tx, ty);
                    return;
                }
                boolean ok = switch (tool) {
                    case BUILD_ROAD    -> controller.buildRoad(tx, ty);
                    case DEMOLISH_ROAD -> controller.demolishRoad(tx, ty);
                    case PLACE_STOP    -> controller.placeStop(tx, ty);
                    case REMOVE_STOP   -> controller.removeStop(tx, ty);
                    case BUILD_BRIDGE  -> handleBridgeClick(tx, ty, toolbar.getSelectedBridgeType());
                    case BUILD_GARAGE  -> controller.buildGarage(tx, ty);
                    case PLACE_TRAFFIC_LIGHT  -> handleTrafficLightPlace(tx, ty);
                    case REMOVE_TRAFFIC_LIGHT -> handleTrafficLightRemove(tx, ty);
                    default            -> { handleNoneClick(tx, ty); yield false; }
                };
                if (ok) redraw();
            }
        });

        mapViewport.setOnMouseMoved(e -> cursorUpdater.accept(toTileX(e.getX()), toTileY(e.getY())));

        mapViewport.setOnScroll(e -> {
            panX = clampPanX(panX + e.getDeltaX());
            panY = clampPanY(panY + e.getDeltaY());
            applyTransform();
        });

        mapViewport.widthProperty().addListener((obs, o, n) -> {
            if (!centredOnLoad && n.doubleValue() > 0) { centreView(); centredOnLoad = true; }
            else { panX = clampPanX(panX); applyTransform(); }
        });
        mapViewport.heightProperty().addListener((obs, o, n) -> {
            if (!centredOnLoad) { centreView(); centredOnLoad = true; }
            else { panY = clampPanY(panY); applyTransform(); }
        });

        return mapViewport;
    }

    void redraw() {
        if (mapCanvas == null) return;
        renderer.setPendingStops(buildingRoute ? pendingStops : java.util.List.of());
        renderer.drawMap(mapCanvas.getGraphicsContext2D());
        if (mapCanvas != null) {
            renderer.drawMap(mapCanvas.getGraphicsContext2D());
            if (!selectedTiles.isEmpty()) {
                javafx.scene.canvas.GraphicsContext gc = mapCanvas.getGraphicsContext2D();
                gc.setStroke(javafx.scene.paint.Color.YELLOW);
                gc.setLineWidth(3);
                for (Tile tile : selectedTiles) {
                    double px = tile.getX() * BASE_TILE_SIZE;
                    double py = tile.getY() * BASE_TILE_SIZE;
                    gc.strokeRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
                }
                gc.setLineWidth(1);
            }
        }
    }

    private boolean handleBridgeClick(int tx, int ty, BridgeType type) {
        Tile t = gameMap.getTile(tx, ty);
        if (t == null) return false;

        if (t.getType() == TileType.WATER) {
            for (hu.elte.cssr.model.Direction dir : hu.elte.cssr.model.Direction.values()) {
                int rx = tx + dir.dx, ry = ty + dir.dy;
                if (gameMap.inBounds(rx, ry) && gameMap.getTile(rx, ry).getType() == TileType.ROAD) {
                    if (controller.buildBridge(tx, ty, type)) {
                        statusUpdater.accept(type.displayName + " placed.");
                        return true;
                    }
                }
            }
        }

        if (controller.buildBridge(tx, ty, type)) {
            statusUpdater.accept(type.displayName + " placed.");
            return true;
        }
        statusUpdater.accept("Cannot place bridge here — click a water tile.");
        return false;
    }

    private void handleRouteBuildClick(int tx, int ty) {
        Stop stop = gameMap.getStopAt(tx, ty);
        if (stop == null) {
            statusUpdater.accept("Route builder: click a stop tile (🚏). Stops added: " + pendingStops.size());
            return;
        }
        if (pendingStops.contains(stop)) {
            statusUpdater.accept("Stop already added. Keep clicking stops or finish the route.");
            return;
        }
        pendingStops.add(stop);
        statusUpdater.accept("Stop " + pendingStops.size() + " added. Keep clicking stops, or click Finish Route.");
        redraw();
        if (onRouteFinished != null) onRouteFinished.run();
    }

    private boolean handleTrafficLightPlace(int tx, int ty) {
        if (controller.placeTrafficLight(tx, ty)) {
            statusUpdater.accept("Traffic light placed at (" + tx + ", " + ty + ")");
            return true;
        }
        Tile tile = gameMap.getTile(tx, ty);
        if (tile == null || tile.getType() != TileType.ROAD) {
            statusUpdater.accept("Traffic lights can only be placed on road tiles.");
        } else if (tile.hasTrafficLight()) {
            statusUpdater.accept("This intersection already has a traffic light.");
        } else if (!gameMap.isIntersection(tx, ty)) {
            statusUpdater.accept("Traffic lights require a 3-way or 4-way intersection.");
        } else {
            statusUpdater.accept("Cannot place traffic light here — not enough funds?");
        }
        return false;
    }

    private boolean handleTrafficLightRemove(int tx, int ty) {
        if (controller.removeTrafficLight(tx, ty)) {
            statusUpdater.accept("Traffic light removed.");
            return true;
        }
        statusUpdater.accept("No traffic light here to remove.");
        return false;
    }

    private void handleNoneClick(int tx, int ty) {
        Tile tile = gameMap.getTile(tx, ty);
        if (tile != null && tile.hasTrafficLight() && trafficLightConfigOpener != null) {
            trafficLightConfigOpener.accept(tile.getTrafficLight());
        }
    }

    private void applyTransform() {
        mapCanvas.setTranslateX(panX);
        mapCanvas.setTranslateY(panY);
    }

    private void centreView() {
        double viewW = mapViewport.getWidth(),  viewH = mapViewport.getHeight();
        double canW  = gameMap.getWidth()  * BASE_TILE_SIZE;
        double canH  = gameMap.getHeight() * BASE_TILE_SIZE;
        panX = clampPanX((viewW - canW) / 2.0);
        panY = clampPanY((viewH - canH) / 2.0);
        applyTransform();
    }

    public void centerOnTile(Tile tile) {
        if (tile != null) {
            centerOnTiles(java.util.Collections.singletonList(tile));
        }
    }

    public void centerOnTiles(java.util.List<Tile> tiles) {
        if (tiles == null || tiles.isEmpty()) return;
        this.selectedTiles.clear();
        this.selectedTiles.addAll(tiles);

        double avgX = tiles.stream().mapToDouble(Tile::getX).average().orElse(0) * BASE_TILE_SIZE + BASE_TILE_SIZE / 2.0;
        double avgY = tiles.stream().mapToDouble(Tile::getY).average().orElse(0) * BASE_TILE_SIZE + BASE_TILE_SIZE / 2.0;

        double viewW = mapViewport.getWidth();
        double viewH = mapViewport.getHeight();

        panX = clampPanX(viewW / 2.0 - avgX);
        panY = clampPanY(viewH / 2.0 - avgY);
        applyTransform();
        redraw();
    }

    private double clampPanX(double px) {
        double canW   = gameMap.getWidth()  * BASE_TILE_SIZE;
        double viewW  = mapViewport.getWidth();
        if (canW <= viewW) return (viewW - canW) / 2.0;
        return Math.max(viewW - canW, Math.min(0, px));
    }

    private double clampPanY(double py) {
        double canH   = gameMap.getHeight() * BASE_TILE_SIZE;
        double viewH  = mapViewport.getHeight();
        if (canH <= viewH) return (viewH - canH) / 2.0;
        return Math.max(viewH - canH, Math.min(0, py));
    }

    private int toTileX(double screenX) { return (int) ((screenX - panX) / BASE_TILE_SIZE); }
    private int toTileY(double screenY) { return (int) ((screenY - panY) / BASE_TILE_SIZE); }
}