package game.engine.actions.colonistActions.genericMacroActions;

import game.engine.actions.colonistActions.ColonistAction;
import game.engine.actions.queue.ActionQueue;
import game.engine.actions.queue.QueuedAction;
import game.engine.colonist.ActionManager;
import game.engine.inventory.Delivery;

public abstract class MacroAction extends ColonistAction {

    private ActionQueue microQueue;

    private boolean complete;
    public MacroAction(String name, ActionManager colonist) {

        super(name, colonist);
        this.microQueue = new ActionQueue(colonist);
        this.complete = false;
    }

    @Override
    public boolean execute(){
        // Tick first so updateQueue sees this tick's finished micros (and their results)
        microQueue.tick();
        // Register goods picked up this tick right away, so they're never shown nowhere
        if (carryCandidate != null) trackCarried(carryCandidate);

        if (!complete) updateQueue();
        return complete;
    }
    public boolean getComplete() {
        return complete;
    }

    public ActionQueue getMicroQueue(){
        return microQueue;
    }

    public void setComplete(boolean complete){
        this.complete = complete;
        if (complete && carried != null) {
            colonist.getInventory().removeDelivery(carried);
            carried = null;
        }
    }

    private Delivery carried; // delivery this action is carrying, shown on the colonist
    private Delivery carryCandidate; // delivery to show on the colonist once it holds something

    /** Declare the delivery this action fills; it's shown on the colonist while it holds goods. */
    protected void carries(Delivery delivery) {
        this.carryCandidate = delivery;
    }

    /**
     * Register a delivery this action is carrying on the colonist, so goods in transit show up
     * (e.g. in the colonist window) instead of seeming to vanish. Removed when the action completes.
     */
    protected void trackCarried(Delivery delivery) {
        if (carried == null && !delivery.isEmpty()) {
            carried = delivery;
            colonist.getInventory().addDelivery(delivery);
        }
    }

    public void queueAction(QueuedAction action){
        microQueue.add(action);

    }
    public abstract void updateQueue();
}
