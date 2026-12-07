package game.engine.colonist.memory;

import game.engine.mine.MineCoords;
import game.engine.mine.MineMap;

import java.util.*;

/**
 * What a miner knows about the mine: the cave tiles they have mined out or seen (not the whole
 * MineMap), where they are in it, and the path of their previous mining.
 * Everything not remembered as a cave is assumed to be solid rock, so memory can be stale:
 * a tile someone else mined out stays "solid" until this miner sees it.
 */
public class MineMemory {

    private final Set<MineCoords> caves = new HashSet<>();

    /** Where the miner stands at the top of the shaft, just above (mineX, mineY, 0). */
    private MineCoords entrance = null;
    /** Where the miner is in the mine; null when out of it. */
    private MineCoords position = null;

    /** The last tile this miner mined out, and the direction they were mining in. */
    private MineCoords lastMined = null;
    private MineCoords direction = null;

    // -------------------------------------------------------------------------
    // Being in the mine
    // -------------------------------------------------------------------------

    /** Step in at the top of the shaft above (x, y, 0). */
    public void enter(int x, int y) {
        entrance = new MineCoords(x, y, -1);
        position = entrance;
    }

    public void leave()                      { position = null; }
    public boolean isInMine()                { return position != null; }
    public MineCoords getPosition()          { return position; }
    public void setPosition(MineCoords pos)  { position = pos; }
    public MineCoords getEntrance()          { return entrance; }
    public boolean atEntrance()              { return position != null && position.equals(entrance); }

    // -------------------------------------------------------------------------
    // Caves
    // -------------------------------------------------------------------------

    public void noteCave(MineCoords c) { caves.add(c); }

    /** Can walk here: a remembered cave, or the entrance. */
    public boolean isWalkable(MineCoords c) {
        return c.equals(entrance) || caves.contains(c);
    }

    public int knownCaves() { return caves.size(); }

    // -------------------------------------------------------------------------
    // Previous mining
    // -------------------------------------------------------------------------

    public MineCoords getLastMined() { return lastMined; }
    public MineCoords getDirection() { return direction; }

    /** Record a mined-out tile and the direction it was mined in (from where the miner stood). */
    public void recordMined(MineCoords tile, MineCoords from) {
        noteCave(tile);
        lastMined = tile;
        direction = tile.minus(from);
    }

    // -------------------------------------------------------------------------
    // Pathing (through remembered caves only)
    // -------------------------------------------------------------------------

    /**
     * Next step from {@code from} towards {@code to}, walking only through remembered caves.
     * With {@code adjacent}, stops on a cave next to {@code to} (to mine it).
     * Returns {@code from} if already there, or null if there's no known way.
     */
    public MineCoords firstStep(MineCoords from, MineCoords to, boolean adjacent) {
        if (arrived(from, to, adjacent)) return from;
        Map<MineCoords, MineCoords> cameFrom = new HashMap<>();
        Deque<MineCoords> open = new ArrayDeque<>();
        cameFrom.put(from, from);
        open.add(from);
        while (!open.isEmpty()) {
            MineCoords cur = open.poll();
            for (MineCoords n : cur.neighbours()) {
                if (cameFrom.containsKey(n) || !isWalkable(n)) continue;
                cameFrom.put(n, cur);
                if (arrived(n, to, adjacent)) {
                    MineCoords step = n;
                    while (!cameFrom.get(step).equals(from)) step = cameFrom.get(step);
                    return step;
                }
                open.add(n);
            }
        }
        return null;
    }

    private static boolean arrived(MineCoords at, MineCoords to, boolean adjacent) {
        return adjacent ? at.isNextTo(to) : at.equals(to);
    }

    /** Solid (as far as this miner knows) tiles next to {@code c}, inside the mine. */
    public List<MineCoords> solidNeighbours(MineCoords c) {
        List<MineCoords> out = new ArrayList<>();
        for (MineCoords n : c.neighbours()) {
            if (MineMap.inBounds(n) && !isWalkable(n)) out.add(n);
        }
        return out;
    }

    /** Every solid tile next to a remembered cave (or the entrance): everywhere that can be mined next. */
    public List<MineCoords> frontier() {
        Set<MineCoords> out = new LinkedHashSet<>();
        if (entrance != null) out.addAll(solidNeighbours(entrance));
        for (MineCoords c : caves) out.addAll(solidNeighbours(c));
        return new ArrayList<>(out);
    }
}
