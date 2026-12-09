package game.engine.actions.colonistActions.genericMacroActions;

import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.event.timeline.Importance;
import game.engine.map.tiles.BuildingSnapshot;

/**
 * Off-duty time at a remembered recreation building (Park, Cafe): walk there, then stay.
 * Utopians gathered on the same tile meet and chat through the usual social check.
 * Never finishes by itself: the ActionManager ends it when the Utopian gets tired or work is due.
 */
public class RecreationAction extends MacroAction {

    @Override
    public Category timelineCategory() { return Category.SOCIAL; }

    private final BuildingSnapshot venue;

    public RecreationAction(ActionManager colonist, BuildingSnapshot venue) {
        super("Heading out to relax", colonist);
        this.venue = venue;
    }

    @Override
    public void updateQueue() {
        if (!colonistam.getCurrentTile().same(venue.coords())) {
            if (!getMicroQueue().isQueued(MoveAction.class)) {
                queueAction(new QueuedAction(new MoveAction(colonistam, venue.coords()), 30, false, true));
            }
            return;
        }
        if (!arrived) record(Importance.PERSONAL, "went to " + venue.getName() + " to relax");
        arrived = true;
        setName("Relaxing");
    }

    private boolean arrived = false;
}
