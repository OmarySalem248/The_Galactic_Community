package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.event.timeline.Importance;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;

public class DropAction extends MicroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private final Inventory source; // the originating inventory (e.g. farm inv)
    private final Inventory target; // the destination inventory (e.g. storage inv)
    private final Item item;
    private final int quantity;

    public DropAction(ActionManager am, Inventory source, Inventory target, Item item, int quantity) {
        super("Drop", am);
        this.source   = source;
        this.target   = target;
        this.item     = item;
        this.quantity = quantity;
    }

    @Override
    public String timelineText() { return "dropped " + quantity + " " + item.getName(); }

    @Override
    public Importance timelineImportance() { return Importance.MINUTE; }

    @Override
    public boolean execute() {
        if (!colonist.getInventory().hasItem(item, quantity)) return false;
        int added = target.add(item, quantity);
        colonist.getInventory().remove(item, added);
        // Release the transport claim on the source inventory now that goods are delivered
        source.releaseTransportClaim();
        return true;
    }
}
