package game.engine.actions.colonistActions.genericMacroActions;

import game.engine.actions.colonistActions.genericMicroActions.CollectDeliveryAction;
import game.engine.actions.colonistActions.genericMicroActions.DepositDeliveryAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.Building;
import game.engine.buildings.BuildingType;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.inventory.Delivery;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.ItemType;
import game.engine.map.tiles.Coords;

public class StoreAction extends MacroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private final Delivery delivery;
    private final Building dest;      // may be null -> fall back to remembered storage
    private final Building originBuilding; // where the goods came from, and go back to if storage is full
    private final Inventory origin;
    private final ItemType type;
    private SearchStage stage = SearchStage.COLLECTING;
    private boolean storageFull = false;

    /** True if this store trip ended because the destination had no room. */
    public boolean wasStorageFull() { return storageFull; }

    @Override
    public String timelineText() { return storageFull ? "found storage full and took the goods back" : "stored goods"; }

    public StoreAction(ActionManager colonist, Building dest, Building origin, ItemType type) {
        super("Store", colonist);
        this.delivery = new Delivery();
        carries(delivery);
        this.dest = dest;
        this.originBuilding = origin;
        this.origin = origin.getInv();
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
                if (dest != null) delivery.setDestination(dest.getInv());

                if (!colonistam.getCurrentTile().getCoords().equals(target)) {
                    if (!getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, target), 30, false, true));
                    }
                } else {
                    Building build = colonistam.getCurrentTile().getBuilding();
                    if (build != null && !getMicroQueue().isQueued(DepositDeliveryAction.class)
                            && !canAcceptAny(build.getInv())) {
                        // Storage is full: carry what's left back to where it came from
                        storageFull = true;
                        delivery.setDestination(origin);
                        setStage(SearchStage.RETURNING);
                        return;
                    }
                    if (build != null && !getMicroQueue().isQueued(DepositDeliveryAction.class)) {
                        queueAction(new QueuedAction(
                                new DepositDeliveryAction(colonistam, delivery, build.getInv()), 30, true, false));
                    }
                }
            }
            case RETURNING -> {
                if (getMicroQueue().isQueued(DepositDeliveryAction.class)) return; // let deposit finish
                if (delivery.isEmpty()) {
                    setComplete(true);
                    return;
                }
                colonist.setStatus("Storage full, taking goods back");
                Coords home = originBuilding.getRealCoords();
                if (!colonistam.getCurrentTile().getCoords().equals(home)) {
                    if (!getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, home), 30, false, true));
                    }
                } else if (canAcceptAny(origin)) {
                    queueAction(new QueuedAction(
                            new DepositDeliveryAction(colonistam, delivery, origin), 30, true, false));
                }
                // else: origin filled up meanwhile — keep holding the goods until there's room
            }
        }
    }

    private boolean canAcceptAny(Inventory inv) {
        for (ItemStack s : delivery.getItems()) {
            if (!s.isEmpty() && inv.canFit(s.getItem()) > 0) return true;
        }
        return false;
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
