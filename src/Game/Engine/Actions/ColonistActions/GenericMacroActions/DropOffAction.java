package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.DepositDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.BuildingType;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.BuildingSnapshot;
import Game.Engine.Map.Tiles.Coords;

/**
 * End-of-shift drop-off: take the goods a worker is carrying to storage, whatever the state of
 * their workplace. Storage is the workplace's preferred storage, else the nearest one remembered.
 * If no storage is known or it has no room, the goods go back to the workplace instead.
 * Completes when the goods are gone, or when neither place has room ({@link #hasLeftovers()}).
 * Doesn't register the delivery on the colonist: the work action that owns it already does.
 */
public class DropOffAction extends MacroAction {

    private final Delivery goods;
    private final Building workplace;
    private boolean toStorage = true;

    public DropOffAction(ActionManager colonist, Delivery goods, Building workplace) {
        super("Dropping off at storage", colonist);
        this.goods = goods;
        this.workplace = workplace;
    }

    public boolean hasLeftovers() { return !goods.isEmpty(); }

    @Override
    public void updateQueue() {
        if (getMicroQueue().isQueued(MoveAction.class) || getMicroQueue().isQueued(DepositDeliveryAction.class)) return;
        if (goods.isEmpty()) {
            setComplete(true);
            return;
        }
        Coords dest = toStorage ? storageCoords() : workplace.getRealCoords();
        if (dest == null) { // no storage known
            toStorage = false;
            return;
        }
        if (!colonistam.getCurrentTile().same(dest)) {
            setName(toStorage ? "Dropping off at storage" : "Storage full, taking goods back");
            queueAction(new QueuedAction(new MoveAction(colonistam, dest), 30, false, true));
            return;
        }
        Building here = colonistam.getCurrentTile().getBuilding();
        if (here != null && canAcceptAny(here.getInv())) {
            queueAction(new QueuedAction(new DepositDeliveryAction(colonistam, goods, here.getInv()), 30, true, false));
        } else if (toStorage) {
            toStorage = false; // storage full: back to the workplace
        } else {
            setComplete(true); // nowhere has room: keep holding the rest
        }
    }

    private Coords storageCoords() {
        Building pref = workplace.getPreferredStorage();
        if (pref != null) return pref.getRealCoords();
        var snaps = colonistam.getMemoryMap().getSnaps().get(BuildingType.STORAGE);
        if (snaps == null || snaps.isEmpty()) return null;
        Coords from = colonistam.getCurrentTile().getCoords();
        Coords best = null;
        int bestDist = Integer.MAX_VALUE;
        for (BuildingSnapshot s : snaps.values()) {
            int d = Math.abs(s.coords().x() - from.x()) + Math.abs(s.coords().y() - from.y());
            if (d < bestDist) { bestDist = d; best = s.coords(); }
        }
        return best;
    }

    private boolean canAcceptAny(Inventory inv) {
        for (ItemStack s : goods.getItems()) {
            if (!s.isEmpty() && inv.canFit(s.getItem()) > 0) return true;
        }
        return false;
    }
}
