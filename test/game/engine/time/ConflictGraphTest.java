package game.engine.time;

import game.engine.buildings.EmployingBuilding;
import game.engine.colonist.ColonistAvatar;
import game.engine.Game;
import game.engine.map.GameMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConflictGraphTest {

    private GameMap map;
    private List<ColonistAvatar> avatars;

    @BeforeEach
    void setUp() {
        Game game = new Game();
        map = game.getMap();
        avatars = map.getAvatars();
        assertTrue(avatars.size() >= 3, "the default game should start with at least 3 colonists");
        avatars.forEach(a -> a.getColonist().unassignBuilding());
        for (int i = 0; i < avatars.size(); i++) avatars.get(i).setCurrentTile(map.getTile(i, 0));
    }

    private ColonistAvatar groupOf(ConflictGraph g, ColonistAvatar a) {
        return g.getGroups().stream().filter(gr -> gr.contains(a)).findFirst().orElseThrow().getFirst();
    }

    @Test
    void colonistsOnDifferentTilesRunInSeparateGroups() {
        ConflictGraph g = new ConflictGraph(avatars);
        assertEquals(avatars.size(), g.getGroups().size());
    }

    @Test
    void colonistsOnTheSameTileShareAGroup() {
        avatars.get(1).setCurrentTile(map.getTile(0, 0));
        ConflictGraph g = new ConflictGraph(avatars);
        assertSame(groupOf(g, avatars.get(0)), groupOf(g, avatars.get(1)));
        assertEquals(avatars.size() - 1, g.getGroups().size());
    }

    @Test
    void aColonistSharingKeysWithTwoGroupsMergesThem() {
        ColonistAvatar a = avatars.get(0), b = avatars.get(1), c = avatars.get(2);
        EmployingBuilding building = map.getBuildings().stream()
                .filter(EmployingBuilding.class::isInstance).map(EmployingBuilding.class::cast)
                .filter(e -> e.getColonlimit() - e.getColonists().size() >= 2).findFirst().orElseThrow();
        a.getColonist().assignBuilding(building);
        c.getColonist().assignBuilding(building);
        assertSame(building, c.getColonist().getAssignedBuilding());
        c.setCurrentTile(b.getCurrentTile());   // c shares the building with a and the tile with b

        ConflictGraph g = new ConflictGraph(avatars);
        assertSame(groupOf(g, a), groupOf(g, b));
        assertSame(groupOf(g, b), groupOf(g, c));
        assertEquals(avatars.size(), g.getGroups().stream().mapToInt(List::size).sum());
    }

    @Test
    void everyColonistIsInExactlyOneGroup() {
        for (ColonistAvatar a : avatars) a.setCurrentTile(map.getTile(0, 0));
        ConflictGraph g = new ConflictGraph(avatars);
        assertEquals(avatars.size(), g.getGroups().stream().mapToInt(List::size).sum());
        assertEquals(1, g.getGroups().size());
    }
}
