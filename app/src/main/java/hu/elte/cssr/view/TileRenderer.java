package hu.elte.cssr.view;

import hu.elte.cssr.model.*;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

class TileRenderer implements ViewConstants {

    private final GameMap gameMap;

    TileRenderer(GameMap gameMap) {
        this.gameMap = gameMap;
    }

    void drawBaseTile(GraphicsContext gc, Tile tile, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        switch (tile.getType()) {
            case ROAD    -> drawRoadTile(gc, x, y, px, py);
            case CITY, FACILITY -> drawGrassTile(gc, x, y, px, py);
            case FOREST  -> drawForestTile(gc, x, y, px, py);
            case WATER   -> drawWaterTile(gc, px, py, x, y);
            case BRIDGE  -> drawBridgeTile(gc, tile, x, y, px, py);
            case GARAGE  -> {
                drawGrassTile(gc, x, y, px, py);
                gc.setFill(Color.rgb(180, 100, 0));  gc.fillRect(px + 3, py + 3, T - 6, T - 6);
                gc.setFill(Color.rgb(220, 140, 20)); gc.fillRect(px + 5, py + 5, T - 10, T - 10);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 9));
                gc.fillText("G", px + T / 2.0, py + T / 2.0 + 3);
            }
            default -> drawGrassTile(gc, x, y, px, py);
        }
        gc.setLineWidth(1);
        gc.setLineDashes(0);
    }

    void drawGrassTile(GraphicsContext gc, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        int variant = (x * 3 + y * 7) % 4;
        Color base = switch (variant) {
            case 0 -> Color.rgb(92, 148, 62);
            case 1 -> Color.rgb(86, 140, 58);
            case 2 -> Color.rgb(98, 155, 66);
            default -> Color.rgb(88, 144, 60);
        };
        gc.setFill(base); gc.fillRect(px, py, T, T);
        if ((x + y) % 5 == 0) {
            gc.setFill(Color.rgb(78, 130, 50, 0.5));
            gc.fillOval(px+4, py+6, 5, 3); gc.fillOval(px+14, py+2, 4, 2); gc.fillOval(px+22, py+10, 5, 3);
        }
        if ((x*5 + y*3) % 7 == 0) {
            gc.setFill(Color.rgb(110, 170, 72, 0.4));
            gc.fillOval(px + T - 8, py + T - 6, 6, 4);
        }
    }

    void drawForestTile(GraphicsContext gc, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        drawGrassTile(gc, x, y, px, py);
        Tile tile  = gameMap.getTile(x, y);
        int  count = (tile != null && tile.getTreeCount() > 0) ? tile.getTreeCount() : 1;
        int[][] positions = switch (count) {
            case 1 -> new int[][]{{16, 8}};
            case 2 -> new int[][]{{8, 6}, {20, 10}};
            case 3 -> new int[][]{{6, 5}, {18, 4}, {10, 14}};
            default -> new int[][]{{4, 4}, {18, 4}, {4, 16}, {18, 16}};
        };
        for (int[] pos : positions) {
            double tx = px + pos[0], ty = py + pos[1], hs = T * 0.30;
            gc.setFill(Color.rgb(100, 60, 20)); gc.fillRect(tx + hs/2 - 1.5, ty + hs*1.6, 3, 5);
            gc.setFill(Color.rgb(25, 80, 25));  gc.fillPolygon(new double[]{tx, tx+hs/2, tx+hs}, new double[]{ty+hs*1.2, ty, ty+hs*1.2}, 3);
            gc.setFill(Color.rgb(35, 105, 35)); gc.fillPolygon(new double[]{tx+1, tx+hs/2, tx+hs-1}, new double[]{ty+hs*.9, ty-hs*.2, ty+hs*.9}, 3);
            gc.setFill(Color.rgb(50, 130, 40)); gc.fillPolygon(new double[]{tx+2, tx+hs/2, tx+hs-2}, new double[]{ty+hs*.65, ty-hs*.4, ty+hs*.65}, 3);
        }
    }

    void drawRoadTile(GraphicsContext gc, int x, int y, double px, double py) {
        boolean N = isRoadConnected(x, y-1), S = isRoadConnected(x, y+1);
        boolean E = isRoadConnected(x+1, y), W = isRoadConnected(x-1, y);
        double T = BASE_TILE_SIZE, cx = px + T/2.0, cy = py + T/2.0, rb = T * 0.30;
        gc.setFill(Color.rgb(68, 68, 72)); gc.fillRect(px, py, T, T);
        boolean vert = N || S, horiz = E || W;
        if (horiz) {
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(px, cy - rb, T, rb * 2);
            gc.setFill(Color.rgb(105, 105, 110)); gc.fillRect(px, cy - rb, T, 1.5); gc.fillRect(px, cy + rb - 1.5, T, 1.5);
            if (!vert) { gc.setStroke(Color.rgb(230, 215, 60, 0.7)); gc.setLineDashes(5, 4); gc.setLineWidth(1.5); gc.strokeLine(px+2, cy, px+T-2, cy); gc.setLineDashes(0); }
        }
        if (vert) {
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(105, 105, 110)); gc.fillRect(cx - rb, py, 1.5, T); gc.fillRect(cx + rb - 1.5, py, 1.5, T);
            if (!horiz) { gc.setStroke(Color.rgb(230, 215, 60, 0.7)); gc.setLineDashes(5, 4); gc.setLineWidth(1.5); gc.strokeLine(cx, py+2, cx, py+T-2); gc.setLineDashes(0); }
        }
        if (horiz && vert) {
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(cx - rb, cy - rb, rb*2, rb*2);
            if ((N?1:0)+(S?1:0)+(E?1:0)+(W?1:0) >= 3) { gc.setFill(Color.rgb(255, 255, 255, 0.55)); gc.fillOval(cx-3, cy-3, 6, 6); }
            gc.setFill(Color.rgb(68, 68, 72));
            if (!N) gc.fillRect(cx-rb, py, rb*2, cy-rb-py);
            if (!S) gc.fillRect(cx-rb, cy+rb, rb*2, py+T-cy-rb);
            if (!E) gc.fillRect(cx+rb, cy-rb, px+T-cx-rb, rb*2);
            if (!W) gc.fillRect(px, cy-rb, cx-rb-px, rb*2);
        }
        gc.setLineDashes(0); gc.setLineWidth(1);
    }

    void drawBridgeTile(GraphicsContext gc, Tile tile, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        drawWaterTile(gc, px, py, x, y);
        BridgeType bt = tile.getBridgeType();
        boolean nh = isRoadOrBridge(x-1, y) || isRoadOrBridge(x+1, y);
        Color deck, rail, beam;
        if (bt == null || bt == BridgeType.WOODEN) {
            deck = Color.rgb(175,125,65); rail = Color.rgb(140,95,45); beam = Color.rgb(120,80,35);
        } else if (bt == BridgeType.STONE) {
            deck = Color.rgb(148,140,130); rail = Color.rgb(110,105,98); beam = Color.rgb(90,85,80);
        } else {
            deck = Color.rgb(95,108,122); rail = Color.rgb(65,78,92); beam = Color.rgb(45,58,72);
        }
        double roadW = T*0.44, roadOff = T*0.28;
        if (nh) {
            gc.setFill(beam); gc.fillRect(px, py+roadOff-3, T, roadW+6);
            gc.setFill(deck); gc.fillRect(px, py+roadOff, T, roadW);
            gc.setFill(Color.rgb(85,85,89)); gc.fillRect(px, py+roadOff+2, T, roadW-4);
            gc.setStroke(Color.rgb(230,215,60,0.7)); gc.setLineDashes(5,4); gc.setLineWidth(1.5);
            gc.strokeLine(px+2, py+T/2.0, px+T-2, py+T/2.0); gc.setLineDashes(0);
            gc.setFill(rail); gc.fillRect(px, py+roadOff-3, T, 3); gc.fillRect(px, py+roadOff+roadW, T, 3);
            gc.setFill(beam);
            for (double bx = px+3; bx < px+T; bx += 8) { gc.fillRect(bx, py+roadOff-5, 2.5, 7); gc.fillRect(bx, py+roadOff+roadW-1, 2.5, 7); }
        } else {
            gc.setFill(beam); gc.fillRect(px+roadOff-3, py, roadW+6, T);
            gc.setFill(deck); gc.fillRect(px+roadOff, py, roadW, T);
            gc.setFill(Color.rgb(85,85,89)); gc.fillRect(px+roadOff+2, py, roadW-4, T);
            gc.setStroke(Color.rgb(230,215,60,0.7)); gc.setLineDashes(5,4); gc.setLineWidth(1.5);
            gc.strokeLine(px+T/2.0, py+2, px+T/2.0, py+T-2); gc.setLineDashes(0);
            gc.setFill(rail); gc.fillRect(px+roadOff-3, py, 3, T); gc.fillRect(px+roadOff+roadW, py, 3, T);
            gc.setFill(beam);
            for (double by = py+3; by < py+T; by += 8) { gc.fillRect(px+roadOff-5, by, 7, 2.5); gc.fillRect(px+roadOff+roadW-1, by, 7, 2.5); }
        }
        gc.setLineWidth(1);
    }

    void drawWaterTile(GraphicsContext gc, double px, double py, int tx, int ty) {
        double T = BASE_TILE_SIZE;
        boolean wN = isWaterOrBridge(tx, ty-1), wS = isWaterOrBridge(tx, ty+1);
        boolean wE = isWaterOrBridge(tx+1, ty), wW = isWaterOrBridge(tx-1, ty);
        Color deep = Color.rgb(35,90,185), mid = Color.rgb(45,110,205), shallow = Color.rgb(80,150,220);
        Color sand = Color.rgb(185,165,110), foam = Color.rgb(200,225,255,0.55);
        gc.setFill(deep); gc.fillRect(px, py, T, T);
        gc.setFill(mid);  gc.fillRect(px+3, py+3, T-6, T-6);
        gc.setFill(shallow); gc.fillRect(px+7, py+7, T-14, T-14);
        double s = 4;
        if (!wN) { gc.setFill(sand); gc.fillRect(px, py, T, s); gc.setFill(foam); gc.fillRect(px, py+s, T, 2.5); }
        if (!wS) { gc.setFill(sand); gc.fillRect(px, py+T-s, T, s); gc.setFill(foam); gc.fillRect(px, py+T-s-2.5, T, 2.5); }
        if (!wW) { gc.setFill(sand); gc.fillRect(px, py, s, T); gc.setFill(foam); gc.fillRect(px+s, py, 2.5, T); }
        if (!wE) { gc.setFill(sand); gc.fillRect(px+T-s, py, s, T); gc.setFill(foam); gc.fillRect(px+T-s-2.5, py, 2.5, T); }
        if (!wN && !wW) { gc.setFill(sand); gc.fillOval(px-2, py-2, s*2.5, s*2.5); }
        if (!wN && !wE) { gc.setFill(sand); gc.fillOval(px+T-s*1.5, py-2, s*2.5, s*2.5); }
        if (!wS && !wW) { gc.setFill(sand); gc.fillOval(px-2, py+T-s*1.5, s*2.5, s*2.5); }
        if (!wS && !wE) { gc.setFill(sand); gc.fillOval(px+T-s*1.5, py+T-s*1.5, s*2.5, s*2.5); }
        gc.setStroke(Color.rgb(100,160,230,0.35)); gc.setLineWidth(1);
        int seed = tx*3 + ty*7;
        double rx = px + T/2.0 + ((seed%5)-2)*2, ry = py + T/2.0 + (((seed/5)%5)-2)*1.5;
        gc.strokeOval(rx-5, ry-2.5, 10, 5); gc.strokeOval(rx-3, ry-1.5, 6, 3);
        gc.setLineWidth(1);
    }

    boolean isRoadOrBridge(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.ROAD || t == TileType.BRIDGE;
    }

    private boolean isWaterOrBridge(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.WATER || t == TileType.BRIDGE;
    }

    private boolean isRoadConnected(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.ROAD || t == TileType.BRIDGE;
    }
}
