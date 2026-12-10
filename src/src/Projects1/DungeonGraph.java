package Projects1;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 The dungeon is a graph. Rooms are the nodes (stored in a map by id),
 and doors are the edges (stored as an adjacency list inside each Room).
 */
public class DungeonGraph {

    private final Map<String, Room> rooms = new LinkedHashMap<>();

    public void addRoom(String id, String name, int gridX, int gridY) {
        rooms.put(id, new Room(id, name, gridX, gridY));
    }

    public void connect(String first, String second) {
        Room a = rooms.get(first);
        Room b = rooms.get(second);
        if (a == null || b == null) {
            throw new IllegalArgumentException("Unknown room: " + (a == null ? first : second));
        }
        a.connect(b);
    }

    public Room get(String id) {
        return rooms.get(id);
    }

    public Collection<Room> allRooms() {
        return Collections.unmodifiableCollection(rooms.values());
    }

    /** Breadth-first search. Returns the shortest room path, or an empty list. */
    public List<Room> findPath(Room from, Room to) {
        Map<Room, Room> parent = new HashMap<>();
        Queue<Room> queue = new LinkedList<>();
        parent.put(from, null);
        queue.add(from);

        while (!queue.isEmpty()) {
            Room current = queue.poll();
            if (current == to) break;
            for (Room next : current.getNeighbors()) {
                if (!parent.containsKey(next)) {
                    parent.put(next, current);
                    queue.add(next);
                }
            }
        }

        List<Room> path = new ArrayList<>();
        if (!parent.containsKey(to)) return path;
        for (Room room = to; room != null; room = parent.get(room)) {
            path.add(0, room);
        }
        return path;
    }

    /** Breadth-first search for the closest room that still holds a monster. */
    public Room nearestMonster(Room from) {
        Queue<Room> queue = new LinkedList<>();
        Set<Room> seen = new HashSet<>();
        seen.add(from);
        queue.add(from);

        while (!queue.isEmpty()) {
            Room current = queue.poll();
            if (current.hasMonster()) return current;
            for (Room next : current.getNeighbors()) {
                if (seen.add(next)) queue.add(next);
            }
        }
        return null;
    }

    public boolean hasAnyMonster() {
        for (Room room : rooms.values()) {
            if (room.hasMonster()) return true;
        }
        return false;
    }

    public int minX() {
        int value = Integer.MAX_VALUE;
        for (Room room : rooms.values()) value = Math.min(value, room.getGridX());
        return value;
    }

    public int maxX() {
        int value = Integer.MIN_VALUE;
        for (Room room : rooms.values()) value = Math.max(value, room.getGridX());
        return value;
    }

    public int minY() {
        int value = Integer.MAX_VALUE;
        for (Room room : rooms.values()) value = Math.min(value, room.getGridY());
        return value;
    }

    public int maxY() {
        int value = Integer.MIN_VALUE;
        for (Room room : rooms.values()) value = Math.max(value, room.getGridY());
        return value;
    }

    /**
     Hand-built demo map. The extra doors make loops, not just a chain.
     Every door runs straight, so one key (W A S D) opens one door.
     */
    public static DungeonGraph demoMap() {
        DungeonGraph graph = new DungeonGraph();

        graph.addRoom("village", "Village", 0, 2);
        graph.addRoom("marsh", "Fen Marsh", 0, 4);
        graph.addRoom("crossroads", "Crossroads", 2, 2);
        graph.addRoom("cave", "Cave Mouth", 2, 0);
        graph.addRoom("forest", "Dark Forest", 2, 4);
        graph.addRoom("ruins", "Sunken Ruins", 4, 4);
        graph.addRoom("pass", "Mountain Pass", 6, 2);
        graph.addRoom("lake", "Black Lake", 6, 4);
        graph.addRoom("tower", "Old Tower", 6, 0);

        graph.connect("village", "crossroads");
        graph.connect("village", "marsh");
        graph.connect("marsh", "forest");
        graph.connect("crossroads", "cave");
        graph.connect("crossroads", "forest");
        graph.connect("crossroads", "pass");
        graph.connect("forest", "ruins");
        graph.connect("ruins", "lake");
        graph.connect("pass", "lake");
        graph.connect("pass", "tower");

        graph.get("tower").setBoss(true);
        return graph;
    }
}
