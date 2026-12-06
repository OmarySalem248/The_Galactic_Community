package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Colonist.Memory.Search.SearchResult;
import Game.Engine.Environment.EnviroType;
import Game.Engine.Map.MemoryMap;
import Game.Engine.Map.Tiles.Coords;
import Game.Engine.Map.Tiles.EnviroSnapshot;

import java.util.HashSet;
import java.util.Set;

/**
 * Find an environmental object of one type (e.g. TREE for woodcutters).
 * Same pattern as SearchAction: use what the colonist already remembers first, and only when
 * nothing suitable is remembered near {@code origin} explore — walking (MoveAction, through the
 * memory map) to the nearest edge of the unexplored area within {@code radius} until one comes into view.
 * The outcome is recorded in the colonist's memory; a failure puts the type on the usual search cooldown.
 */
public class EnviroSearchAction extends MacroAction {

    /** Exploration trips before giving up. */
    private static final int MAX_TRIPS = 60;

    private final EnviroType type;
    private final Coords origin;
    private final int radius;

    private final Set<Coords> visited = new HashSet<>();
    private int trips = 0;
    private MoveAction trip = null;
    private EnviroSnapshot found = null;

    public EnviroSearchAction(ActionManager colonist, EnviroType type, Coords origin, int radius) {
        super("Searching for " + type.name().toLowerCase().replace('_', ' '), colonist);
        this.type = type;
        this.origin = origin;
        this.radius = radius;
    }

    /** What was found, or null if the search failed. Valid once complete. */
    public EnviroSnapshot getFound()  { return found; }
    public boolean wasSuccessful()    { return found != null; }
    public EnviroType getType()       { return type; }

    @Override
    public void updateQueue() {
        MemoryMap memoryMap = colonistam.getMemoryMap();

        // Remembered first (this also picks up anything that came into view on the last step)
        EnviroSnapshot near = memoryMap.nearestEnviro(type, origin, radius);
        if (near != null) {
            found = near;
            colonistam.getMemory().recordEnviroSearch(type, SearchResult.SUCCESS, now(),
                    memoryMap.getTile(near.coords()));
            setComplete(true);
            return;
        }

        if (getMicroQueue().isQueued(MoveAction.class)) return; // still walking

        // Arrived (or the trip was abandoned): don't pick that spot again
        if (trip != null) {
            visited.add(trip.getDestination());
            trip = null;
        }
        if (trips >= MAX_TRIPS) {
            fail();
            return;
        }

        Coords here = colonistam.getCurrentTile().getCoords();
        visited.add(here);
        Coords frontier = memoryMap.nearestFrontier(here, origin, radius, visited);
        if (frontier == null) {
            fail(); // explored everything in range
            return;
        }
        trip = new MoveAction(colonistam, frontier);
        trips++;
        queueAction(new QueuedAction(trip, 30, false, true));
    }

    private void fail() {
        colonistam.getMemory().recordEnviroSearch(type, SearchResult.FAILED, now(), null);
        setComplete(true);
    }

    private long now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }
}
