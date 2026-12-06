package Game.Engine.Actions.ColonistActions.GenericMicroActions;

import Game.Engine.Inventory.Delivery;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.Item;
import Game.Engine.Inventory.Items.ItemStack;

import static java.lang.Math.floor;
import static java.lang.Math.min;

/**
 * Deposits a specific delivery into its destination inventory.
 * Releases the transport claim on the source inventory once complete.
 * The calling code is responsible for identifying which delivery to deposit
 * (e.g. the one whose destination matches the current building's inventory).
 */
public class DepositDeliveryAction extends MicroAction {

    private final Delivery delivery;

    private Inventory inventory;

    public DepositDeliveryAction(ActionManager am, Delivery delivery, Inventory inv) {
        System.out.println("dwd");
        super("DepositDelivery", am);
        this.delivery = delivery;
        this.inventory = inv;
    }

    @Override
    public boolean execute() {

        delivery.getItems().removeIf(ItemStack::isEmpty);
        if (delivery.isEmpty()) return true;

        ItemStack stack = delivery.getItems().getFirst();
        Item item = stack.getItem();
        int quant = (int) min(floor(colonistam.getHandfull() / item.getWeight()), stack.getQuantity());
        // Only take out of the delivery what the destination actually accepted
        int added = inventory.add(item, quant);
        stack.remove(added);
        // Destination is full — stop here and keep the leftovers in the delivery
        // so the caller can deal with them instead of them vanishing.
        return added <= 0;
    }

}
