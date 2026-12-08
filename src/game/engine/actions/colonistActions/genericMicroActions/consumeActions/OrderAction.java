package game.engine.actions.colonistActions.genericMicroActions.consumeActions;

import game.engine.actions.colonistActions.genericMicroActions.MicroAction;
import game.engine.colonist.ActionManager;

/** Ordering food at a restaurant or cafe. */
public class OrderAction extends MicroAction {

    public OrderAction(ActionManager colonist) {
        super("Waiting to be served", colonist);
    }

    // shortcut: a dead end that serves nothing, until the barista job exists to fill orders.
    @Override
    public boolean execute() {
        return true;
    }
}
