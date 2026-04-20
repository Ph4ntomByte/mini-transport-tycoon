package hu.elte.cssr.view;

import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Tile;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.util.function.BiConsumer;

class Minimap extends Canvas implements ViewConstants {

    private final GameMap gameMap;
    private final float   scale;
    private double        viewportX, viewportY, viewportW, viewportH;

    Minimap(GameMap gameMap, double targetSize, BiConsumer<Double, Double> onClick) {
        super(targetSize, targetSize);
        this.gameMap = gameMap;
        
        float scaleX = (float) targetSize / gameMap.getWidth();
        float scaleY = (float) targetSize / gameMap.getHeight();
        this.scale   = Math.min(scaleX, scaleY);
        
        setOnMouseDragged(e -> onClick.accept(translateToMapX(e.getX()), translateToMapY(e.getY())));
        setOnMousePressed(e -> onClick.accept(translateToMapX(e.getX()), translateToMapY(e.getY())));
    }

    private double translateToMapX(double mx) {
        return (mx / scale) * BASE_TILE_SIZE;
    }
    
    private double translateToMapY(double my) {
        return (my / scale) * BASE_TILE_SIZE;
    }

    void updateViewport(double vx, double vy, double vw, double vh) {
        this.viewportX = vx;
        this.viewportY = vy;
        this.viewportW = vw;
        this.viewportH = vh;
        render();
    }

    void render() {
        GraphicsContext gc = getGraphicsContext2D();
        gc.setFill(Color.web(C_MAP_BG));
        gc.fillRect(0, 0, getWidth(), getHeight());

        for (int y = 0; y < gameMap.getHeight(); y++) {
            for (int x = 0; x < gameMap.getWidth(); x++) {
                Tile t = gameMap.getTile(x, y);
                if (t != null) {
                    switch (t.getType()) {
                        case WATER -> gc.setFill(Color.web("#2b82c9"));
                        case ROAD -> gc.setFill(Color.web("#4a5666"));
                        case FOREST -> gc.setFill(Color.web(C_GREEN));
                        case CITY -> gc.setFill(Color.web("#8da1b9"));
                        case FACILITY -> gc.setFill(Color.web("#f0c040"));
                        case STOP -> gc.setFill(Color.web("#ff4444"));
                        default -> gc.setFill(Color.web(C_MAP_BG));
                    }
                    if (t.getType() != hu.elte.cssr.model.TileType.EMPTY) {
                        gc.fillRect(x * scale, y * scale, scale, scale);
                    }
                }
            }
        }
        
        gc.setStroke(Color.web(C_ACCENT));
        gc.setLineWidth(2);
        double vx = (viewportX / (double)BASE_TILE_SIZE) * scale;
        double vy = (viewportY / (double)BASE_TILE_SIZE) * scale;
        double vw = (viewportW / (double)BASE_TILE_SIZE) * scale;
        double vh = (viewportH / (double)BASE_TILE_SIZE) * scale;
        
        gc.strokeRect(vx, vy, vw, vh);
    }
}
