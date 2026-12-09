package game.engine.actions.colonistActions.workAction.cafe;

import game.engine.actions.colonistActions.genericMicroActions.MicroAction;
import game.engine.buildings.Order;
import game.engine.colonist.ActionManager;
import game.engine.colonist.Colonist;
import game.engine.event.timeline.Category;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.consumable.food.Preparable;

/** A barista making one order. If the customer cancels meanwhile, the food is left in the restaurant. */
public class PrepareAction extends MicroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private final Order order;
    private int ticksLeft;
    private boolean started = false;

    public PrepareAction(ActionManager colonist, Order order) {
        super("Preparing " + ((Item) order.getItem()).getName(), colonist);
        this.order = order;
        this.ticksLeft = prepTicks(colonist.getColonist(), order.getItem());
    }

    // shortcut: fixed per item; scale with the barista's skill once skills exist
    static int prepTicks(Colonist barista, Preparable item) {
        return item.getPrepTicks();
    }

    public Order getOrder() { return order; }

    @Override
    public String timelineText() {
        return started ? "made " + ((Item) order.getItem()).getName() + " for " + order.getCustomer().getName() : null;
    }

    @Override
    public boolean execute() {
        if (!started) {
            if (!order.startPreparing()) return true; // cancelled before we began
            started = true;
        }
        if (--ticksLeft > 0) return false;
        if (!order.ready()) {
            // Cancelled while we were making it: it goes on the shelf
            order.getRestaurant().getInv().add(order.getItem().create(), 1);
        }
        return true;
    }
}
