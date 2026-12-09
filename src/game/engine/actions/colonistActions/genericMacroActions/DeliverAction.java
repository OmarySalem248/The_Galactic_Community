package game.engine.actions.colonistActions.genericMacroActions;

import game.engine.actions.colonistActions.genericMicroActions.DepositDeliveryAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.inventory.Delivery;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.ItemStack;
import game.engine.map.tiles.Coords;

/**
 * Carries a delivery to a tile and deposits it into a given inventory there.
 * Completes once the delivery is empty, or when the destination can't take any more
 * (check {@link #hasLeftovers()} for goods still in hand).
 */
public class DeliverAction extends MacroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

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
    public String timelineText() { return "made a delivery"; }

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
