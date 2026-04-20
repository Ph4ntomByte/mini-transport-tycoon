package hu.elte.cssr.view;

import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Tile;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.util.function.BiConsumer;

class Minimap extends Canvas implements ViewConstants {

    private final GameMap gameMap;
    private final float   scaleX;
    private final float   scaleY;
    private double        viewportX, viewportY, viewportW, viewportH;

    Minimap(GameMap gameMap, double targetSize, BiConsumer<Double, Double> onClick) {
        super(targetSize, targetSize);
        this.gameMap = gameMap;
        
        this.scaleX = (float) targetSize / gameMap.getWidth();
        this.scaleY = (float) targetSize / gameMap.getHeight();
        
        setOnMouseDragged(e -> onClick.accept(translateToMapX(e.getX()), translateToMapY(e.getY())));
        setOnMousePressed(e -> onClick.accept(translateToMapX(e.getX()), translateToMapY(e.getY())));
    }

    private double translateToMapX(double mx) {
        return (mx / scaleX) * BASE_TILE_SIZE;
    }
    
    private double translateToMapY(double my) {
        return (my / scaleY) * BASE_TILE_SIZE;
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
                        case ROAD, BRIDGE -> gc.setFill(Color.web("#4a5666"));
                        case FOREST -> gc.setFill(Color.web(C_GREEN));
                        case CITY -> gc.setFill(Color.web("#8da1b9"));
                        case FACILITY, GARAGE -> gc.setFill(Color.web("#f0c040"));
                        case STOP -> gc.setFill(Color.web("#ff4444"));
                        case EMPTY -> gc.setFill(Color.web("#5c943e"));
                        default -> gc.setFill(Color.web(C_MAP_BG));
                    }
                    gc.fillRect(x * scaleX, y * scaleY, scaleX, scaleY);
                }
            }
        }
        
        gc.setStroke(Color.web(C_ACCENT));
        gc.setLineWidth(2);
        double vx = (viewportX / (double)BASE_TILE_SIZE) * scaleX;
        double vy = (viewportY / (double)BASE_TILE_SIZE) * scaleY;
        double vw = (viewportW / (double)BASE_TILE_SIZE) * scaleX;
        double vh = (viewportH / (double)BASE_TILE_SIZE) * scaleY;
        
        gc.strokeRect(vx, vy, vw, vh);

        // Draw thick outer border
        gc.setStroke(Color.rgb(18, 18, 18));
        gc.setLineWidth(16);
        gc.strokeRect(0, 0, getWidth(), getHeight());

        // Draw smaller inner border to give a frame effect
        gc.setStroke(Color.rgb(120, 120, 120));
        gc.setLineWidth(4);
        gc.strokeRect(8, 8, getWidth() - 16, getHeight() - 16);

        // Draw N, S, E, W markers
        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 22));
        
        String[] labels = {"N", "E", "S", "W"};
        double[] labelX = {getWidth() / 2 - 7, getWidth() - 28, getWidth() / 2 - 7, 14};
        double[] labelY = {32, getHeight() / 2 + 7, getHeight() - 16, getHeight() / 2 + 7};

        for (int i = 0; i < labels.length; i++) {
            // Shadow / Outline
            gc.setFill(Color.BLACK);
            gc.fillText(labels[i], labelX[i] + 1, labelY[i] + 1);
            gc.fillText(labels[i], labelX[i] - 1, labelY[i] - 1);
            gc.fillText(labels[i], labelX[i] + 1, labelY[i] - 1);
            gc.fillText(labels[i], labelX[i] - 1, labelY[i] + 1);
            // Main text
            gc.setFill(Color.WHITE);
            gc.fillText(labels[i], labelX[i], labelY[i]);
        }
    }
}
