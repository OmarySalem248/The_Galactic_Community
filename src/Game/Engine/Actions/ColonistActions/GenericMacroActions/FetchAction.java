package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Colonist.Memory.Search.Search;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Map.Tiles.Coords;
import Game.Engine.Map.Tiles.Tile;

/*
making fetch happen
 */
/**
 * Search for some goods, then deliver them to a given inventory at a given tile.
 * Keeps both destinations in one place so the caller only has to check {@link #wasSuccessful()}.
 * Goods the destination can't take are carried back to the storage they came from.
 */
public class FetchAction extends MacroAction {

    private enum Stage { SEARCHING, DELIVERING, RETURNING }

    private final Search search;
    private final Coords destCoords;
    private final Inventory destInv;

    private Stage stage = Stage.SEARCHING;
    private SearchAction searchAction;
    private DeliverAction deliverAction;
    private boolean success = false;

    public FetchAction(ActionManager colonist, Search search, Coords destCoords, Inventory destInv) {
        super("Fetch " + search.describe(), colonist);
        this.search = search;
        this.destCoords = destCoords;
        this.destInv = destInv;
    }

    /** True if at least some goods were found and delivered. */
    public boolean wasSuccessful() { return success; }

    @Override
    public void updateQueue() {
        switch (stage) {
            case SEARCHING -> {
                if (searchAction == null) {
                    searchAction = new SearchAction(colonistam, search, true);
                    queueAction(new QueuedAction(searchAction, 30, true, false));
                    return;
                }
                if (!searchAction.getComplete()) return;
                if (searchAction.getDelivery().isEmpty()) {
                    setComplete(true); // nothing found
                    return;
                }
                deliverAction = new DeliverAction(colonistam, searchAction.getDelivery(), destCoords, destInv);
                queueAction(new QueuedAction(deliverAction, 30, true, false));
                stage = Stage.DELIVERING;
            }
            case DELIVERING -> {
                if (!deliverAction.getComplete()) return;
                success = true;
                Tile source = searchAction.getFoundTile();
                Building store = source != null ? source.getBuilding() : null;
                if (deliverAction.hasLeftovers() && store != null) {
                    deliverAction = new DeliverAction(colonistam, searchAction.getDelivery(),
                            source.getCoords(), store.getInv());
                    queueAction(new QueuedAction(deliverAction, 30, true, false));
                    stage = Stage.RETURNING;
                } else {
                    setComplete(true);
                }
            }
            case RETURNING -> {
                if (deliverAction.getComplete()) setComplete(true);
            }
        }
    }

    /** Safe to drop only before anything has been picked up. */
    public boolean isCarrying() {
        return searchAction != null && !searchAction.getDelivery().isEmpty();
    }
}
