package hu.elte.cssr.view;

import hu.elte.cssr.model.*;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

class MapRenderer implements ViewConstants {

    private final GameMap      gameMap;
    private final TileRenderer tileRenderer;
    private VehicleRenderer    vehicleRenderer;
    private java.util.List<Stop> pendingStops = java.util.List.of();

    MapRenderer(GameMap gameMap) {
        this.gameMap      = gameMap;
        this.tileRenderer = new TileRenderer(gameMap);
    }

    void setVehicleManager(VehicleManager vm) {
        vehicleRenderer = new VehicleRenderer(gameMap);
        vehicleRenderer.setVehicleManager(vm);
    }

    void setPendingStops(java.util.List<Stop> s) { this.pendingStops = s != null ? s : java.util.List.of(); }

    void drawMap(GraphicsContext gc) {
        gc.setTextAlign(TextAlignment.CENTER);
        for (int x = 0; x < gameMap.getWidth(); x++)
            for (int y = 0; y < gameMap.getHeight(); y++)
                tileRenderer.drawBaseTile(gc, gameMap.getTile(x, y), x, y, x * BASE_TILE_SIZE, y * BASE_TILE_SIZE);
        drawCityBlocks(gc);
        drawFacilityBlocks(gc);
        for (int x = 0; x < gameMap.getWidth(); x++)
            for (int y = 0; y < gameMap.getHeight(); y++)
                drawOverlays(gc, gameMap.getTile(x, y), x * BASE_TILE_SIZE, y * BASE_TILE_SIZE);
        if (vehicleRenderer != null) vehicleRenderer.draw(gc);
    }

    // ── City & Facility blocks ────────────────────────────────────────────────

    private void drawCityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y] || gameMap.getTile(x, y).getType() != TileType.CITY) continue;
                int endX = x, endY = y;
                while (endX+1 < gameMap.getWidth()  && gameMap.getTile(endX+1,y).getType() == TileType.CITY) endX++;
                while (endY+1 < gameMap.getHeight() && gameMap.getTile(x,endY+1).getType() == TileType.CITY) endY++;
                for (int bx = x; bx <= endX; bx++) for (int by = y; by <= endY; by++) visited[bx][by] = true;
                double px = x*BASE_TILE_SIZE, py = y*BASE_TILE_SIZE;
                double bw = (endX-x+1)*BASE_TILE_SIZE, bh = (endY-y+1)*BASE_TILE_SIZE;
                int seed = x*17 + y*31;
                gc.setFill(Color.rgb(80,80,85)); gc.fillRect(px,py,bw,bh);
                gc.setFill(Color.rgb(90,90,96));
                gc.fillRect(px,py,bw,3); gc.fillRect(px,py+bh-3,bw,3);
                gc.fillRect(px,py,3,bh); gc.fillRect(px+bw-3,py,3,bh);
                double bx2 = px+4; int bi = 0;
                while (bx2+8 < px+bw-4) {
                    int h = (int)(bh*0.88*(0.35 + 0.65*((seed*(bi+3))%100)/100.0));
                    int w = 8 + (seed*(bi+7))%10;
                    if (bx2+w > px+bw-4) break;
                    int r = 140+(seed*bi)%60, g = 150+(seed*(bi+1))%50, b = 170+(seed*(bi+2))%55;
                    gc.setFill(Color.rgb(r,g,b)); gc.fillRect(bx2, py+bh-h, w, h);
                    gc.setFill(Color.rgb(r-20,g-20,b-15)); gc.fillRect(bx2, py+bh-h, w, 3); gc.fillRect(bx2, py+bh-h, 2, h);
                    gc.setFill(Color.rgb(255,240,140,0.8));
                    for (int row = 0; row < h-6; row += 6)
                        for (int col = 2; col < w-3; col += 5)
                            if ((seed+row+col)%3 != 0) gc.fillRect(bx2+col, py+bh-h+4+row, 3, 4);
                    gc.setFill(Color.rgb(200,220,255,0.15)); gc.fillRect(bx2+w-3, py+bh-h, 3, h);
                    bx2 += w+2; bi++;
                }
                gc.setStroke(Color.rgb(120,160,255,0.6)); gc.setLineWidth(1.5);
                gc.strokeRect(px+0.5, py+0.5, bw-1, bh-1); gc.setLineWidth(1);
                City cityBlock = getCityForTile(gameMap.getTile(x, y));
                if (cityBlock != null) {
                    gc.setFill(Color.rgb(0,0,0,0.55));
                    gc.fillRoundRect(px+2, py+bh-14, bw-4, 13, 3, 3);
                    gc.setFill(Color.rgb(180,210,255));
                    gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 8));
                    gc.setTextAlign(TextAlignment.CENTER);
                    String cityName = cityBlock.getName();
                    gc.fillText(cityName.length() > 10 ? cityName.substring(0, 9) + "…" : cityName, px+bw/2.0, py+bh-4);
                    gc.setStroke(Color.rgb(150,180,255,0.25)); gc.setLineWidth(2);
                    gc.strokeLine(px, py+bh/2.0, px+bw, py+bh/2.0);
                    gc.strokeLine(px+bw/2.0, py, px+bw/2.0, py+bh);
                    gc.setLineWidth(1);
                }
            }
        }
    }

    private void drawFacilityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y] || gameMap.getTile(x,y).getType() != TileType.FACILITY) continue;
                int endX = x, endY = y;
                while (endX+1 < gameMap.getWidth()  && gameMap.getTile(endX+1,y).getType() == TileType.FACILITY) endX++;
                while (endY+1 < gameMap.getHeight() && gameMap.getTile(x,endY+1).getType() == TileType.FACILITY) endY++;
                for (int bx = x; bx <= endX; bx++) for (int by = y; by <= endY; by++) visited[bx][by] = true;
                double px = x*BASE_TILE_SIZE, py = y*BASE_TILE_SIZE;
                double bw = (endX-x+1)*BASE_TILE_SIZE, bh = (endY-y+1)*BASE_TILE_SIZE;
                gc.setFill(Color.rgb(72,55,38)); gc.fillRect(px,py,bw,bh);
                gc.setFill(Color.rgb(110,85,55)); gc.fillRect(px+3, py+bh*0.35, bw-6, bh*0.55);
                gc.setFill(Color.rgb(130,100,65)); gc.fillRect(px+3, py+bh*0.35, bw-6, 4);
                gc.setFill(Color.rgb(55,55,60));
                double ch1X = px+bw*0.28, ch2X = px+bw*0.62, chW = bw*0.10, chH = bh*0.48;
                gc.fillRect(ch1X, py+bh*0.05, chW, chH); gc.fillRect(ch2X, py+bh*0.08, chW, chH*0.9);
                gc.setFill(Color.rgb(70,70,75));
                gc.fillRect(ch1X-2, py+bh*0.05, chW+4, 3); gc.fillRect(ch2X-2, py+bh*0.08, chW+4, 3);
                gc.setFill(Color.rgb(200,200,210,0.25));
                gc.fillOval(ch1X-3, py+bh*0.02, chW+6, chW+4); gc.fillOval(ch2X-3, py+bh*0.05, chW+6, chW+4);
                gc.setFill(Color.rgb(90,70,45,0.6));
                gc.fillRect(px+bw*0.12, py+bh*0.48, 5, 5); gc.fillRect(px+bw*0.22, py+bh*0.48, 5, 5);
                gc.fillRect(px+bw*0.68, py+bh*0.48, 5, 5); gc.fillRect(px+bw*0.78, py+bh*0.48, 5, 5);
                gc.setStroke(Color.rgb(180,130,60,0.7)); gc.setLineWidth(1.5);
                gc.strokeRect(px+0.5, py+0.5, bw-1, bh-1); gc.setLineWidth(1);
                IndustrialFacility fac = getFacilityForTile(gameMap.getTile(x, y));
                if (fac != null) {
                    String icon = goodsEmoji(fac.getProduces());
                    gc.setFill(Color.rgb(0,0,0,0.55));
                    gc.fillRoundRect(px+2, py+bh-14, bw-4, 13, 3, 3);
                    gc.setFill(Color.rgb(255,220,120));
                    gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 8));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.fillText(icon + " " + shortFacilityName(fac.getName()), px+bw/2.0, py+bh-4);
                    double stockRatio = fac.getMaxStock() > 0 ? (double) fac.getStock() / fac.getMaxStock() : 0;
                    Color barColor = stockRatio > 0.7 ? Color.rgb(255,80,80) : stockRatio > 0.3 ? Color.rgb(255,180,30) : Color.rgb(80,200,80);
                    gc.setFill(Color.rgb(0,0,0,0.3)); gc.fillRect(px+2, py+2, bw-4, 4);
                    gc.setFill(barColor); gc.fillRect(px+2, py+2, (bw-4)*stockRatio, 4);
                }
            }
        }
    }

    // ── Overlays ──────────────────────────────────────────────────────────────

    private void drawOverlays(GraphicsContext gc, Tile tile, double px, double py) {
        double T = BASE_TILE_SIZE, cx = px + T/2.0;

        for (Stop ps : pendingStops) {
            if (ps.getTile() == tile) {
                gc.setFill(Color.rgb(100,200,255,0.35)); gc.fillRect(px,py,T,T);
                gc.setStroke(Color.rgb(100,200,255,0.9)); gc.setLineWidth(2);
                gc.strokeRect(px+1, py+1, T-2, T-2); gc.setLineWidth(1);
            }
        }

        if (tile.hasStop() && tile.getType() == TileType.ROAD) {
            gc.setFill(Color.rgb(0,80,200,0.9)); gc.fillRoundRect(cx-7, py+3, 14, 10, 3, 3);
            gc.setFill(Color.WHITE); gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 7));
            gc.fillText("STOP", cx, py+11);
            gc.setFill(Color.rgb(80,80,85)); gc.fillRect(cx-1, py+13, 2, T-16);

            Stop stop = gameMap.getStopAt(tile.getX(), tile.getY());
            if (stop != null) {
                String stopName = gameMap.getStopName(tile.getX(), tile.getY());
                if (!stopName.startsWith("Stop (")) {
                    String ctxIcon = "🏙";
                    int stx = tile.getX(), sty = tile.getY();
                    outer:
                    for (int[] d2 : new int[][]{{0,1},{0,-1},{1,0},{-1,0}}) {
                        if (!gameMap.inBounds(stx+d2[0], sty+d2[1])) continue;
                        Tile nb2 = gameMap.getTile(stx+d2[0], sty+d2[1]);
                        if (nb2.getType() == TileType.FACILITY) {
                            IndustrialFacility ff = getFacilityForTile(nb2);
                            if (ff != null) { ctxIcon = goodsEmoji(ff.getProduces()); break outer; }
                        }
                    }
                    String label = stopName.length() > 8 ? stopName.substring(0, 7) + "…" : stopName;
                    gc.setFill(Color.rgb(0,0,0,0.6)); gc.fillRoundRect(px, py+T-12, T, 11, 2, 2);
                    gc.setFill(Color.rgb(200,240,255)); gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 7));
                    gc.fillText(ctxIcon + " " + label, cx, py+T-3);
                }
                int topAmt = 0; GoodsType topGoods = null;
                for (GoodsType g : GoodsType.values()) {
                    int amt = stop.getWaitingGoods(g);
                    if (amt > topAmt) { topAmt = amt; topGoods = g; }
                }
                if (topAmt > 0) {
                    gc.setFill(Color.rgb(255,220,60,0.95)); gc.fillRoundRect(px+T-14, py+2, 13, 11, 3, 3);
                    gc.setFill(Color.rgb(20,20,20)); gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 8));
                    gc.fillText(goodsEmoji(topGoods), px+T-7, py+11);
                }
            }
        }

        if (tile.getType() == TileType.FACILITY) {
            IndustrialFacility fac = getFacilityForTile(tile);
            if (fac != null && fac.getStock() > 0) {
                double fillRatio = (double) fac.getStock() / fac.getMaxStock();
                Color dotColor = fillRatio > 0.7 ? Color.rgb(255,80,80,0.9) : fillRatio > 0.3 ? Color.rgb(255,180,30,0.9) : Color.rgb(80,220,80,0.9);
                gc.setFill(dotColor); gc.fillOval(px+T-8, py+2, 6, 6);
                gc.setStroke(Color.rgb(0,0,0,0.4)); gc.setLineWidth(0.8);
                gc.strokeOval(px+T-8, py+2, 6, 6); gc.setLineWidth(1);
            }
        }

        if (tile.getType() == TileType.CITY) {
            City city = getCityForTile(tile);
            if (city != null) {
                int maxDemand = 0; GoodsType topDemand = null;
                for (GoodsType g : GoodsType.values()) {
                    int d = city.getDemand(g);
                    if (d > maxDemand) { maxDemand = d; topDemand = g; }
                }
                if (topDemand != null && maxDemand > 40) {
                    gc.setFill(Color.rgb(255,100,100,0.85)); gc.fillRoundRect(px+1, py+1, 12, 10, 2, 2);
                    gc.setFill(Color.WHITE); gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 6));
                    gc.setTextAlign(TextAlignment.CENTER); gc.fillText(goodsEmoji(topDemand), px+7, py+9);
                }
            }
        }

        if (tile.hasTrafficLight()) drawTrafficLight(gc, tile.getTrafficLight(), px, py);
        gc.setLineWidth(1); gc.setLineDashes(0); gc.setTextAlign(TextAlignment.CENTER);
    }

    private void drawTrafficLight(GraphicsContext gc, TrafficLight tl, double px, double py) {
        double T = BASE_TILE_SIZE;
        Road road = gameMap.getRoad(tl.getTile());
        for (Direction d : Direction.values()) {
            if (road != null && road.getConnection(d) == null) continue;
            boolean green = tl.isGreen(d);
            double cx, cy;
            switch (d) {
                case NORTH -> { cx = px+T/2.0; cy = py+2; }
                case SOUTH -> { cx = px+T/2.0; cy = py+T-5; }
                case EAST  -> { cx = px+T-5;   cy = py+T/2.0; }
                case WEST  -> { cx = px+2;      cy = py+T/2.0; }
                default    -> { cx = px; cy = py; }
            }
            gc.setFill(Color.rgb(30,30,30,0.85)); gc.fillRoundRect(cx-1, cy-1, 6, 6, 2, 2);
            gc.setFill(green ? Color.rgb(0,220,0) : Color.rgb(220,0,0)); gc.fillOval(cx, cy, 4, 4);
        }
    }

    // ── Lookup helpers ────────────────────────────────────────────────────────

    private IndustrialFacility getFacilityForTile(Tile tile) {
        for (IndustrialFacility f : gameMap.getFacilities())
            if (f.getOccupiedTiles().contains(tile)) return f;
        return null;
    }

    private City getCityForTile(Tile tile) {
        for (City c : gameMap.getCities())
            if (c.getOccupiedTiles().contains(tile)) return c;
        return null;
    }

    private String shortFacilityName(String name) {
        if (name == null) return "?";
        return switch (name) {
            case "Coal Mine"   -> "COAL";
            case "Iron Mine"   -> "IRON";
            case "Iron Mine 2" -> "IRON2";
            case "Steel Works" -> "STEEL";
            case "Lumber Camp" -> "WOOD";
            case "Paper Mill"  -> "PAPER";
            default -> name.length() > 6 ? name.substring(0, 6).toUpperCase() : name.toUpperCase();
        };
    }

    private String goodsEmoji(GoodsType g) {
        if (g == null) return "?";
        return switch (g) {
            case IRON_ORE   -> "⛏";
            case COAL       -> "🪨";
            case WOOD       -> "🪵";
            case STEEL      -> "⚙";
            case PAPER      -> "📄";
            case PASSENGERS -> "🧑";
            default         -> "📦";
        };
    }

    void drawWaterTileAt(GraphicsContext gc, double px, double py, int tx, int ty) {
        tileRenderer.drawWaterTile(gc, px, py, tx, ty);
    }
}
