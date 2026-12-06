package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.DepositDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.Coords;

/**
 * Carries a delivery to a tile and deposits it into a given inventory there.
 * Completes once the delivery is empty, or when the destination can't take any more
 * (check {@link #hasLeftovers()} for goods still in hand).
 */
public class DeliverAction extends MacroAction {

    private final Delivery delivery;
    private final Coords destCoords;
    private final Inventory destInv;

    public DeliverAction(ActionManager colonist, Delivery delivery, Coords destCoords, Inventory destInv) {
        super("Deliver", colonist);
        this.delivery = delivery;
        this.destCoords = destCoords;
        this.destInv = destInv;
        delivery.setDestination(destInv);
        carries(delivery);
    }

    public boolean hasLeftovers() { return !delivery.isEmpty(); }

    @Override
    public void updateQueue() {
        if (getMicroQueue().isQueued(DepositDeliveryAction.class)) return; // let the deposit finish
        if (delivery.isEmpty()) {
            setComplete(true);
            return;
        }
        if (!colonistam.getCurrentTile().same(destCoords)) {
            if (!getMicroQueue().isQueued(MoveAction.class)) {
                queueAction(new QueuedAction(new MoveAction(colonistam, destCoords), 30, false, true));
            }
            return;
        }
        if (!canAcceptAny()) {
            // Destination is full: stop here, the caller decides what to do with the rest
            setComplete(true);
            return;
        }
        queueAction(new QueuedAction(new DepositDeliveryAction(colonistam, delivery, destInv), 30, true, false));
    }

    private boolean canAcceptAny() {
        for (ItemStack s : delivery.getItems()) {
            if (!s.isEmpty() && destInv.canFit(s.getItem()) > 0) return true;
        }
        return false;
    }
}
