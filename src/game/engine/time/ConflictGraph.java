package game.engine.time;

import game.engine.buildings.Building;
import game.engine.colonist.ColonistAvatar;
import game.engine.map.tiles.Tile;

import java.util.*;

/**
 * ConflictGraph.java
 * Built once per tick before avatar dispatch.
 * Groups colonists that could conflict this tick onto the same thread.
 * O(n) — each avatar is processed once via hash map lookup, not compared against every other.
 */
public class ConflictGraph {

    private final List<List<ColonistAvatar>> groups = new ArrayList<>();

    // Maps conflict keys (tiles, buildings) to the group that already claimed them
    private final Map<Object, List<ColonistAvatar>> keyToGroup = new HashMap<>();

    public ConflictGraph(List<ColonistAvatar> avatars) {
        build(avatars);
    }

    private void build(List<ColonistAvatar> avatars) {
        Map<ColonistAvatar, List<ColonistAvatar>> avatarGroup = new LinkedHashMap<>();
        for (ColonistAvatar avatar : avatars) {
            Set<Object> keys = getConflictKeys(avatar);
            List<ColonistAvatar> group = new ArrayList<>();
            // Merge every group this avatar shares a key with: it can bridge two groups that were separate so far
            for (Object key : keys) {
                List<ColonistAvatar> other = keyToGroup.get(key);
                if (other == null || other == group) continue;
                for (ColonistAvatar member : other) {
                    group.add(member);
                    avatarGroup.put(member, group);
                    for (Object k : getConflictKeys(member)) keyToGroup.put(k, group);
                }
            }
            group.add(avatar);
            avatarGroup.put(avatar, group);
            for (Object key : keys) keyToGroup.put(key, group);
        }
        Set<List<ColonistAvatar>> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (List<ColonistAvatar> g : avatarGroup.values()) {
            if (seen.add(g)) groups.add(g);
        }
    }

    /**
     * Returns the set of objects that represent shared resources or interaction
     * targets for this avatar this tick.
     * Add new conflict sources here as the game grows (e.g. social targets, storage buildings).
     */
    private Set<Object> getConflictKeys(ColonistAvatar avatar) {
        Set<Object> keys = new HashSet<>();

        Tile current     = avatar.getCurrentTile();
        Building building = avatar.getColonist().getAssignedBuilding();

        if (current != null)  keys.add(current);
        if (building != null) keys.add(building);

        return keys;
    }

    public List<List<ColonistAvatar>> getGroups() { return groups; }
}