package hu.elte.cssr.model;

import java.util.*;

/**
 * BFS-based pathfinder that navigates the road graph (including city internal roads and bridges)
 * to compute tile paths used by vehicles and route validation.
 */
class GamePathfinder {

    private final GameMap map;

    GamePathfinder(GameMap map) {
        this.map = map;
    }

    /**
     * Finds the shortest road path between two tiles via BFS over the road connection graph.
     * Non-road start/end tiles are handled by first locating an adjacent road.
     * @param from origin tile (typically a vehicle's current position)
     * @param to   destination tile (typically a stop)
     * @return ordered tile list from {@code from} to {@code to}, or {@code null} if unreachable
     */
    List<Tile> findPath(Tile from, Tile to) {
        if (from == null || to == null) return null;
        if (from == to) return Collections.singletonList(from);

        Queue<Tile>      queue    = new LinkedList<>();
        Map<Tile, Tile>  cameFrom = new HashMap<>();
        queue.add(from);
        cameFrom.put(from, null);

        while (!queue.isEmpty()) {
            Tile current = queue.poll();
            if (current == to) return reconstructPath(cameFrom, to);

            Road road = map.getRoad(current);
            if (road == null) {
                for (Direction dir : Direction.values()) {
                    int nx = current.getX() + dir.dx, ny = current.getY() + dir.dy;
                    if (!map.inBounds(nx, ny)) continue;
                    Tile neighbor = map.getTile(nx, ny);
                    if (neighbor == null) continue;
                    Road neighborRoad = map.getRoad(neighbor);
                    if (neighborRoad != null && !cameFrom.containsKey(neighbor)) {
                        cameFrom.put(neighbor, current);
                        queue.add(neighbor);
                    }
                }
                continue;
            }
            for (Direction dir : Direction.values()) {
                Road neighbor = road.getConnection(dir);
                if (neighbor != null && !cameFrom.containsKey(neighbor.getTile())) {
                    cameFrom.put(neighbor.getTile(), current);
                    queue.add(neighbor.getTile());
                }
            }
        }
        return null;
    }

    private List<Tile> reconstructPath(Map<Tile, Tile> cameFrom, Tile to) {
        List<Tile> path = new ArrayList<>();
        Tile current = to;
        while (current != null) { path.add(current); current = cameFrom.get(current); }
        Collections.reverse(path);
        return path;
    }
}
