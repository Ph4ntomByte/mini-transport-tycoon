package hu.elte.cssr.view;

import hu.elte.cssr.model.*;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

class MapRenderer implements ViewConstants {

    private final GameMap gameMap;
    private final VehicleManager vehicleManager;

    MapRenderer(GameMap gameMap, VehicleManager vehicleManager) {
        this.gameMap = gameMap;
        this.vehicleManager = vehicleManager;
    }

    void drawMap(GraphicsContext gc) {
        gc.setTextAlign(TextAlignment.CENTER);
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile   tile = gameMap.getTile(x, y);
                double px   = x * BASE_TILE_SIZE;
                double py   = y * BASE_TILE_SIZE;
                drawBaseTile(gc, tile, x, y, px, py);
            }
        }
        drawCityBlocks(gc);
        drawFacilityBlocks(gc);
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile   tile = gameMap.getTile(x, y);
                double px   = x * BASE_TILE_SIZE;
                double py   = y * BASE_TILE_SIZE;
                drawOverlays(gc, tile, px, py);
            }
        }
        drawVehicles(gc);
    }

    private void drawVehicles(GraphicsContext gc) {
        if (vehicleManager == null) return;

        for (Vehicle v : vehicleManager.getVehicles()) {
            Tile tile = v.getCurrentTile();
            if (tile == null) continue;

            double[] pos = getVehiclePixelPosition(v);
            drawVehicleSprite(gc, v, pos[0], pos[1]);
        }
    }

    private double[] getVehiclePixelPosition(Vehicle v) {
        double T = BASE_TILE_SIZE;
        Tile tile = v.getCurrentTile();
        double px = tile.getX() * T + T * 0.5;
        double py = tile.getY() * T + T * 0.5;

        if (v.getPath() != null && v.getPathIndex() < v.getPath().size() - 1) {
            Tile next = v.getPath().get(v.getPathIndex() + 1);
            double progress = Math.max(0.0, Math.min(1.0, v.getMoveProgress()));
            double nx = next.getX() * T + T * 0.5;
            double ny = next.getY() * T + T * 0.5;
            px += (nx - px) * progress;
            py += (ny - py) * progress;
        }

        int offsetSeed = v.getId() % 3;
        px += (offsetSeed - 1) * 2.0;
        py += (1 - offsetSeed) * 1.5;

        return new double[]{px, py};
    }

    private void drawVehicleSprite(GraphicsContext gc, Vehicle v, double cx, double cy) {
        Color body = vehicleBodyColor(v);
        Color roof = body.brighter();
        Color shadow = Color.rgb(0, 0, 0, 0.35);

        double w = (v instanceof LargeTruck || v instanceof CoachBus) ? 16 : 13;
        double h = (v instanceof LargeTruck || v instanceof CoachBus) ? 9 : 7;

        gc.setFill(shadow);
        gc.fillOval(cx - w * 0.45, cy + h * 0.30, w * 0.9, h * 0.5);

        gc.setFill(body);
        gc.fillRoundRect(cx - w / 2.0, cy - h / 2.0, w, h, 4, 4);
        gc.setFill(roof);
        gc.fillRoundRect(cx - w * 0.30, cy - h * 0.30, w * 0.60, h * 0.45, 3, 3);

        gc.setFill(Color.rgb(20, 24, 38));
        gc.fillOval(cx - w * 0.30, cy + h * 0.38, 3.2, 3.2);
        gc.fillOval(cx + w * 0.12, cy + h * 0.38, 3.2, 3.2);

        gc.setStroke(Color.rgb(230, 235, 245, 0.75));
        gc.setLineWidth(1.1);
        switch (v.getTravelDirection()) {
            case EAST -> gc.strokeLine(cx + w * 0.40, cy, cx + w * 0.62, cy);
            case WEST -> gc.strokeLine(cx - w * 0.40, cy, cx - w * 0.62, cy);
            case NORTH -> gc.strokeLine(cx, cy - h * 0.38, cx, cy - h * 0.62);
            case SOUTH -> gc.strokeLine(cx, cy + h * 0.38, cx, cy + h * 0.62);
            default -> { }
        }
        gc.setLineWidth(1);
    }

    private Color vehicleBodyColor(Vehicle v) {
        if (v instanceof MiniBus || v instanceof CoachBus) return Color.web(C_ACCENT);
        if (v instanceof LargeTruck) return Color.rgb(183, 138, 56);
        return Color.rgb(152, 108, 66);
    }

    private void drawBaseTile(GraphicsContext gc, Tile tile, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        switch (tile.getType()) {
            case ROAD    -> drawRoadTile(gc, x, y, px, py);
            case CITY, FACILITY -> drawGrassTile(gc, x, y, px, py);
            case FOREST  -> drawForestTile(gc, x, y, px, py);
            case WATER   -> drawWaterTileAt(gc, px, py, x, y);
            case BRIDGE  -> drawBridgeTile(gc, tile, x, y, px, py);
            case GARAGE  -> {
                drawGrassTile(gc, x, y, px, py);
                gc.setFill(Color.rgb(180, 100, 0));
                gc.fillRect(px + 3, py + 3, T - 6, T - 6);
                gc.setFill(Color.rgb(220, 140, 20));
                gc.fillRect(px + 5, py + 5, T - 10, T - 10);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 9));
                gc.fillText("G", px + T / 2.0, py + T / 2.0 + 3);
            }
            default -> drawGrassTile(gc, x, y, px, py);
        }
        gc.setLineWidth(1);
        gc.setLineDashes(0);
    }

    private void drawGrassTile(GraphicsContext gc, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        int variant = (x * 3 + y * 7) % 4;
        Color base = switch (variant) {
            case 0 -> Color.rgb(92, 148, 62);
            case 1 -> Color.rgb(86, 140, 58);
            case 2 -> Color.rgb(98, 155, 66);
            default -> Color.rgb(88, 144, 60);
        };
        gc.setFill(base);
        gc.fillRect(px, py, T, T);
        if ((x + y) % 5 == 0) {
            gc.setFill(Color.rgb(78, 130, 50, 0.5));
            gc.fillOval(px + 4, py + 6, 5, 3);
            gc.fillOval(px + 14, py + 2, 4, 2);
            gc.fillOval(px + 22, py + 10, 5, 3);
        }
        if ((x * 5 + y * 3) % 7 == 0) {
            gc.setFill(Color.rgb(110, 170, 72, 0.4));
            gc.fillOval(px + T - 8, py + T - 6, 6, 4);
        }
    }

    private void drawForestTile(GraphicsContext gc, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        drawGrassTile(gc, x, y, px, py);
        Tile tile = gameMap.getTile(x, y);
        int count = (tile != null && tile.getTreeCount() > 0) ? tile.getTreeCount() : 1;
        int[][] positions = switch (count) {
            case 1 -> new int[][]{{16, 8}};
            case 2 -> new int[][]{{8, 6}, {20, 10}};
            case 3 -> new int[][]{{6, 5}, {18, 4}, {10, 14}};
            default -> new int[][]{{4, 4}, {18, 4}, {4, 16}, {18, 16}};
        };
        for (int[] pos : positions) {
            double tx = px + pos[0];
            double ty = py + pos[1];
            double hs = T * 0.30;
            gc.setFill(Color.rgb(100, 60, 20));
            gc.fillRect(tx + hs / 2 - 1.5, ty + hs * 1.6, 3, 5);
            gc.setFill(Color.rgb(25, 80, 25));
            gc.fillPolygon(new double[]{tx, tx + hs / 2, tx + hs}, new double[]{ty + hs * 1.2, ty, ty + hs * 1.2}, 3);
            gc.setFill(Color.rgb(35, 105, 35));
            gc.fillPolygon(new double[]{tx + 1, tx + hs / 2, tx + hs - 1}, new double[]{ty + hs * 0.9, ty - hs * 0.2, ty + hs * 0.9}, 3);
            gc.setFill(Color.rgb(50, 130, 40));
            gc.fillPolygon(new double[]{tx + 2, tx + hs / 2, tx + hs - 2}, new double[]{ty + hs * 0.65, ty - hs * 0.4, ty + hs * 0.65}, 3);
        }
    }

    private void drawBridgeTile(GraphicsContext gc, Tile tile, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        drawWaterTileAt(gc, px, py, x, y);
        BridgeType bt = tile.getBridgeType();
        boolean nh = isRoadOrBridge(x - 1, y) || isRoadOrBridge(x + 1, y);
        Color deck, rail, beam;
        if (bt == null || bt == BridgeType.WOODEN) {
            deck = Color.rgb(175, 125, 65); rail = Color.rgb(140, 95, 45); beam = Color.rgb(120, 80, 35);
        } else if (bt == BridgeType.STONE) {
            deck = Color.rgb(148, 140, 130); rail = Color.rgb(110, 105, 98); beam = Color.rgb(90, 85, 80);
        } else {
            deck = Color.rgb(95, 108, 122); rail = Color.rgb(65, 78, 92); beam = Color.rgb(45, 58, 72);
        }
        double roadW = T * 0.44, roadOff = T * 0.28;
        if (nh) {
            gc.setFill(beam); gc.fillRect(px, py + roadOff - 3, T, roadW + 6);
            gc.setFill(deck); gc.fillRect(px, py + roadOff, T, roadW);
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(px, py + roadOff + 2, T, roadW - 4);
            gc.setStroke(Color.rgb(230, 215, 60, 0.7)); gc.setLineDashes(5, 4); gc.setLineWidth(1.5);
            gc.strokeLine(px + 2, py + T / 2.0, px + T - 2, py + T / 2.0); gc.setLineDashes(0);
            gc.setFill(rail); gc.fillRect(px, py + roadOff - 3, T, 3); gc.fillRect(px, py + roadOff + roadW, T, 3);
            gc.setFill(beam);
            for (double bx = px + 3; bx < px + T; bx += 8) {
                gc.fillRect(bx, py + roadOff - 5, 2.5, 7); gc.fillRect(bx, py + roadOff + roadW - 1, 2.5, 7);
            }
        } else {
            gc.setFill(beam); gc.fillRect(px + roadOff - 3, py, roadW + 6, T);
            gc.setFill(deck); gc.fillRect(px + roadOff, py, roadW, T);
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(px + roadOff + 2, py, roadW - 4, T);
            gc.setStroke(Color.rgb(230, 215, 60, 0.7)); gc.setLineDashes(5, 4); gc.setLineWidth(1.5);
            gc.strokeLine(px + T / 2.0, py + 2, px + T / 2.0, py + T - 2); gc.setLineDashes(0);
            gc.setFill(rail); gc.fillRect(px + roadOff - 3, py, 3, T); gc.fillRect(px + roadOff + roadW, py, 3, T);
            gc.setFill(beam);
            for (double by = py + 3; by < py + T; by += 8) {
                gc.fillRect(px + roadOff - 5, by, 7, 2.5); gc.fillRect(px + roadOff + roadW - 1, by, 7, 2.5);
            }
        }
        gc.setLineWidth(1);
    }

    private boolean isRoadOrBridge(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.ROAD || t == TileType.BRIDGE;
    }

    private boolean isWaterOrBridge(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.WATER || t == TileType.BRIDGE;
    }

    void drawWaterTileAt(GraphicsContext gc, double px, double py, int tx, int ty) {
        double T = BASE_TILE_SIZE;
        boolean wN = tx < 0 || isWaterOrBridge(tx, ty - 1);
        boolean wS = tx < 0 || isWaterOrBridge(tx, ty + 1);
        boolean wE = tx < 0 || isWaterOrBridge(tx + 1, ty);
        boolean wW = tx < 0 || isWaterOrBridge(tx - 1, ty);
        Color deep = Color.rgb(35, 90, 185), mid = Color.rgb(45, 110, 205), shallow = Color.rgb(80, 150, 220);
        Color sand = Color.rgb(185, 165, 110), foam = Color.rgb(200, 225, 255, 0.55);
        gc.setFill(deep); gc.fillRect(px, py, T, T);
        gc.setFill(mid);  gc.fillRect(px + 3, py + 3, T - 6, T - 6);
        gc.setFill(shallow); gc.fillRect(px + 7, py + 7, T - 14, T - 14);
        double s = 4;
        if (!wN) { gc.setFill(sand); gc.fillRect(px, py, T, s); gc.setFill(foam); gc.fillRect(px, py + s, T, 2.5); }
        if (!wS) { gc.setFill(sand); gc.fillRect(px, py + T - s, T, s); gc.setFill(foam); gc.fillRect(px, py + T - s - 2.5, T, 2.5); }
        if (!wW) { gc.setFill(sand); gc.fillRect(px, py, s, T); gc.setFill(foam); gc.fillRect(px + s, py, 2.5, T); }
        if (!wE) { gc.setFill(sand); gc.fillRect(px + T - s, py, s, T); gc.setFill(foam); gc.fillRect(px + T - s - 2.5, py, 2.5, T); }
        if (!wN && !wW) { gc.setFill(sand); gc.fillOval(px - 2, py - 2, s * 2.5, s * 2.5); }
        if (!wN && !wE) { gc.setFill(sand); gc.fillOval(px + T - s * 1.5, py - 2, s * 2.5, s * 2.5); }
        if (!wS && !wW) { gc.setFill(sand); gc.fillOval(px - 2, py + T - s * 1.5, s * 2.5, s * 2.5); }
        if (!wS && !wE) { gc.setFill(sand); gc.fillOval(px + T - s * 1.5, py + T - s * 1.5, s * 2.5, s * 2.5); }
        gc.setStroke(Color.rgb(100, 160, 230, 0.35)); gc.setLineWidth(1);
        int seed = (tx < 0 ? 0 : tx * 3 + ty * 7);
        double rx = px + T / 2.0 + ((seed % 5) - 2) * 2;
        double ry = py + T / 2.0 + (((seed / 5) % 5) - 2) * 1.5;
        gc.strokeOval(rx - 5, ry - 2.5, 10, 5); gc.strokeOval(rx - 3, ry - 1.5, 6, 3);
        gc.setLineWidth(1);
    }

    private boolean isRoadConnected(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.ROAD || t == TileType.BRIDGE;
    }

    private void drawRoadTile(GraphicsContext gc, int x, int y, double px, double py) {
        boolean N = isRoadConnected(x, y - 1), S = isRoadConnected(x, y + 1);
        boolean E = isRoadConnected(x + 1, y), W = isRoadConnected(x - 1, y);
        double T = BASE_TILE_SIZE, cx = px + T / 2.0, cy = py + T / 2.0, rb = T * 0.30;
        gc.setFill(Color.rgb(68, 68, 72)); gc.fillRect(px, py, T, T);
        boolean vert = N || S, horiz = E || W;
        if (horiz) {
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(px, cy - rb, T, rb * 2);
            gc.setFill(Color.rgb(105, 105, 110)); gc.fillRect(px, cy - rb, T, 1.5); gc.fillRect(px, cy + rb - 1.5, T, 1.5);
            if (!vert) { gc.setStroke(Color.rgb(230, 215, 60, 0.7)); gc.setLineDashes(5, 4); gc.setLineWidth(1.5); gc.strokeLine(px + 2, cy, px + T - 2, cy); gc.setLineDashes(0); }
        }
        if (vert) {
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(105, 105, 110)); gc.fillRect(cx - rb, py, 1.5, T); gc.fillRect(cx + rb - 1.5, py, 1.5, T);
            if (!horiz) { gc.setStroke(Color.rgb(230, 215, 60, 0.7)); gc.setLineDashes(5, 4); gc.setLineWidth(1.5); gc.strokeLine(cx, py + 2, cx, py + T - 2); gc.setLineDashes(0); }
        }
        if (horiz && vert) {
            gc.setFill(Color.rgb(85, 85, 89)); gc.fillRect(cx - rb, cy - rb, rb * 2, rb * 2);
            if ((N?1:0)+(S?1:0)+(E?1:0)+(W?1:0) >= 3) { gc.setFill(Color.rgb(255, 255, 255, 0.55)); gc.fillOval(cx - 3, cy - 3, 6, 6); }
            gc.setFill(Color.rgb(68, 68, 72));
            if (!N) gc.fillRect(cx - rb, py, rb * 2, cy - rb - py);
            if (!S) gc.fillRect(cx - rb, cy + rb, rb * 2, py + T - cy - rb);
            if (!E) gc.fillRect(cx + rb, cy - rb, px + T - cx - rb, rb * 2);
            if (!W) gc.fillRect(px, cy - rb, cx - rb - px, rb * 2);
        }
        gc.setLineDashes(0); gc.setLineWidth(1);
    }

    private void drawCityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y] || gameMap.getTile(x, y).getType() != TileType.CITY) continue;
                int endX = x, endY = y;
                while (endX + 1 < gameMap.getWidth()  && gameMap.getTile(endX + 1, y).getType() == TileType.CITY) endX++;
                while (endY + 1 < gameMap.getHeight() && gameMap.getTile(x, endY + 1).getType() == TileType.CITY) endY++;
                for (int bx = x; bx <= endX; bx++) for (int by = y; by <= endY; by++) visited[bx][by] = true;
                double px = x * BASE_TILE_SIZE, py = y * BASE_TILE_SIZE;
                double bw = (endX - x + 1) * BASE_TILE_SIZE, bh = (endY - y + 1) * BASE_TILE_SIZE;
                int seed = x * 17 + y * 31;
                gc.setFill(Color.rgb(80, 80, 85)); gc.fillRect(px, py, bw, bh);
                gc.setFill(Color.rgb(90, 90, 96));
                gc.fillRect(px, py, bw, 3); gc.fillRect(px, py + bh - 3, bw, 3);
                gc.fillRect(px, py, 3, bh); gc.fillRect(px + bw - 3, py, 3, bh);
                double bx2 = px + 4; int bi = 0;
                while (bx2 + 8 < px + bw - 4) {
                    int h = (int)(bh * 0.88 * (0.35 + 0.65 * ((seed * (bi + 3)) % 100) / 100.0));
                    int w = 8 + (seed * (bi + 7)) % 10;
                    if (bx2 + w > px + bw - 4) break;
                    int r = 140 + (seed * bi) % 60, g = 150 + (seed * (bi+1)) % 50, b = 170 + (seed * (bi+2)) % 55;
                    gc.setFill(Color.rgb(r, g, b)); gc.fillRect(bx2, py + bh - h, w, h);
                    gc.setFill(Color.rgb(r-20, g-20, b-15)); gc.fillRect(bx2, py + bh - h, w, 3); gc.fillRect(bx2, py + bh - h, 2, h);
                    gc.setFill(Color.rgb(255, 240, 140, 0.8));
                    for (int row = 0; row < h - 6; row += 6)
                        for (int col = 2; col < w - 3; col += 5)
                            if ((seed + row + col) % 3 != 0) gc.fillRect(bx2 + col, py + bh - h + 4 + row, 3, 4);
                    gc.setFill(Color.rgb(200, 220, 255, 0.15)); gc.fillRect(bx2 + w - 3, py + bh - h, 3, h);
                    bx2 += w + 2; bi++;
                }
                gc.setStroke(Color.rgb(120, 160, 255, 0.6)); gc.setLineWidth(1.5);
                gc.strokeRect(px + 0.5, py + 0.5, bw - 1, bh - 1); gc.setLineWidth(1);
            }
        }
    }

    private void drawFacilityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y] || gameMap.getTile(x, y).getType() != TileType.FACILITY) continue;
                int endX = x, endY = y;
                while (endX + 1 < gameMap.getWidth()  && gameMap.getTile(endX + 1, y).getType() == TileType.FACILITY) endX++;
                while (endY + 1 < gameMap.getHeight() && gameMap.getTile(x, endY + 1).getType() == TileType.FACILITY) endY++;
                for (int bx = x; bx <= endX; bx++) for (int by = y; by <= endY; by++) visited[bx][by] = true;
                double px = x * BASE_TILE_SIZE, py = y * BASE_TILE_SIZE;
                double bw = (endX - x + 1) * BASE_TILE_SIZE, bh = (endY - y + 1) * BASE_TILE_SIZE;
                gc.setFill(Color.rgb(72, 55, 38)); gc.fillRect(px, py, bw, bh);
                gc.setFill(Color.rgb(110, 85, 55)); gc.fillRect(px + 3, py + bh * 0.35, bw - 6, bh * 0.55);
                gc.setFill(Color.rgb(130, 100, 65)); gc.fillRect(px + 3, py + bh * 0.35, bw - 6, 4);
                gc.setFill(Color.rgb(55, 55, 60));
                double ch1X = px + bw * 0.28, ch2X = px + bw * 0.62, chW = bw * 0.10, chH = bh * 0.48;
                gc.fillRect(ch1X, py + bh * 0.05, chW, chH); gc.fillRect(ch2X, py + bh * 0.08, chW, chH * 0.9);
                gc.setFill(Color.rgb(70, 70, 75));
                gc.fillRect(ch1X - 2, py + bh * 0.05, chW + 4, 3); gc.fillRect(ch2X - 2, py + bh * 0.08, chW + 4, 3);
                gc.setFill(Color.rgb(200, 200, 210, 0.25));
                gc.fillOval(ch1X - 3, py + bh * 0.02, chW + 6, chW + 4); gc.fillOval(ch2X - 3, py + bh * 0.05, chW + 6, chW + 4);
                gc.setFill(Color.rgb(90, 70, 45, 0.6));
                gc.fillRect(px + bw * 0.12, py + bh * 0.48, 5, 5); gc.fillRect(px + bw * 0.22, py + bh * 0.48, 5, 5);
                gc.fillRect(px + bw * 0.68, py + bh * 0.48, 5, 5); gc.fillRect(px + bw * 0.78, py + bh * 0.48, 5, 5);
                gc.setStroke(Color.rgb(180, 130, 60, 0.7)); gc.setLineWidth(1.5);
                gc.strokeRect(px + 0.5, py + 0.5, bw - 1, bh - 1); gc.setLineWidth(1);
            }
        }
    }

    private void drawOverlays(GraphicsContext gc, Tile tile, double px, double py) {
        if (tile.hasStop() && tile.getType() == TileType.ROAD) {
            double T = BASE_TILE_SIZE, cx = px + T / 2.0;
            gc.setFill(Color.rgb(0, 80, 200, 0.9)); gc.fillRoundRect(cx - 7, py + 3, 14, 10, 3, 3);
            gc.setFill(Color.WHITE); gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 7)); gc.fillText("STOP", cx, py + 11);
            gc.setFill(Color.rgb(80, 80, 85)); gc.fillRect(cx - 1, py + 13, 2, T - 16);
        }
        gc.setLineWidth(1); gc.setLineDashes(0);
    }
}