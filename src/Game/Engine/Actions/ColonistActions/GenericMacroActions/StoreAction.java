package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.CollectDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.DepositDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.BuildingType;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemType;
import Game.Engine.Map.Tiles.Coords;

public class StoreAction extends MacroAction {
    private final Delivery delivery;
    private final Building dest;      // may be null -> fall back to remembered storage
    private final Inventory origin;
    private final ItemType type;
    private SearchStage stage = SearchStage.COLLECTING;

    public StoreAction(ActionManager colonist, Building dest, Inventory origin, ItemType type) {
        super("Store", colonist);
        this.delivery = new Delivery();
        this.dest = dest;
        this.origin = origin;
        this.type = type;
    }

    @Override
    public void updateQueue() {
        switch (stage) {
            case COLLECTING -> {
                if (!colonist.getInventory().isFull() && origin.hasType(type)) {
                    if (!getMicroQueue().isQueued(CollectDeliveryAction.class)) {
                        queueAction(new QueuedAction(
                                new CollectDeliveryAction(colonistam, delivery, origin, type), 30, true, false));
                    }
                } else {
                    setStage(SearchStage.DELIVERING);
                }
            }
            case DELIVERING -> {
                if (getMicroQueue().isQueued(CollectDeliveryAction.class)) return; // let collect finish
                if (delivery.isEmpty()) {
                    setComplete(true);
                    return;
                }
                Coords target = destCoords();
                if (target == null) return; // no known storage yet, wait

                if (!colonistam.getCurrentTile().getCoords().equals(target)) {
                    if (!getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, target), 30, false, true));
                    }
                } else {
                    Building build = colonistam.getCurrentTile().getBuilding();
                    if (build != null && !getMicroQueue().isQueued(DepositDeliveryAction.class)) {
                        queueAction(new QueuedAction(
                                new DepositDeliveryAction(colonistam, delivery, build.getInv()), 30, true, false));
                    }
                }
            }
        }
    }

    private Coords destCoords() {
        if (dest != null) return dest.getRealCoords();
        var snaps = colonistam.getMemoryMap().getSnaps().get(BuildingType.STORAGE);
        if (snaps == null || snaps.isEmpty()) return null;
        return snaps.values().iterator().next().coords();
    }

    private void setStage(SearchStage stage) {
        this.stage = stage;
    }
}