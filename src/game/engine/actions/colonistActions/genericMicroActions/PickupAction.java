package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.event.timeline.Importance;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;

public class PickupAction extends MicroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private final Inventory source;
    private final Item item;
    private final int quantity;

    public PickupAction(ActionManager am, Inventory source, Item item, int quantity) {
        super("Pickup", am);
        this.source   = source;
        this.item     = item;
        this.quantity = quantity;
    }

    @Override
    public String timelineText() { return "picked up " + quantity + " " + item.getName(); }

    @Override
    public Importance timelineImportance() { return Importance.MINUTE; }

    @Override
    public boolean execute() {
        if (!source.hasAvailableType(item.getType())) return false;
        if (!source.hasItem(item, quantity)) return false;
        if (!source.claimTransport()) return false; // another colonist already claimed it
        int added = colonist.getInventory().add(item, quantity);
        source.remove(item, added);
        source.releaseTransportClaim(); // release immediately after pickup
        return true;
    }
}
