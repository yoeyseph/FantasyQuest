package Projects1;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 A single node in the dungeon graph.
 It has a name, a grid position for the minimap, doors to other rooms,
 and its own queue of monsters.
 */
public class Room {

    private final String id;
    private final String name;
    private final int gridX;
    private final int gridY;

    private final List<Room> neighbors = new ArrayList<>();
    private final Queue<Monster> monsters = new LinkedList<>();

    private boolean visited;
    private boolean boss;

    public Room(String id, String name, int gridX, int gridY) {
        this.id = id;
        this.name = name;
        this.gridX = gridX;
        this.gridY = gridY;
    }

    /** Adds a door in both directions. */
    public void connect(Room other) {
        if (other == this || neighbors.contains(other)) return;
        neighbors.add(other);
        other.neighbors.add(this);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getGridX() {
        return gridX;
    }

    public int getGridY() {
        return gridY;
    }

    public List<Room> getNeighbors() {
        return Collections.unmodifiableList(neighbors);
    }

    public Queue<Monster> getMonsters() {
        return monsters;
    }

    public boolean hasMonster() {
        return !monsters.isEmpty();
    }

    public boolean isVisited() {
        return visited;
    }

    public void setVisited(boolean visited) {
        this.visited = visited;
    }

    public boolean isBoss() {
        return boss;
    }

    public void setBoss(boolean boss) {
        this.boss = boss;
    }
}
