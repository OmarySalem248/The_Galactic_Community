package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.colonist.memory.search.Search;
import game.engine.inventory.Delivery;
import game.engine.colonist.ActionManager;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.ItemType;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.*;

/**
 * Collects items from a source inventory as a work delivery.
 * Claims the source inventory to prevent other colonists from collecting the same items.
 * Items are tracked as a Delivery in the colonist's inventory, separate from personal items.
 */
public class CollectDeliveryAction extends MicroAction {


    private final Inventory target;
    private Search search;
    private Delivery delivery;
    private ItemType type;
    private int maxQuantity = Integer.MAX_VALUE; // cap on how many this single collect may take

    public CollectDeliveryAction(ActionManager am, Delivery delivery, Inventory target, Search search) {
        super("CollectDelivery", am);
        this.target = target;
        this.delivery = delivery;
        this.search = search;
    }
    /** Collect at most {@code maxQuantity} items matching the search (one handful at most). */
    public CollectDeliveryAction(ActionManager am, Delivery delivery, Inventory target, Search search, int maxQuantity) {
        this(am, delivery, target, search);
        this.maxQuantity = maxQuantity;
    }
    public CollectDeliveryAction(ActionManager am, Delivery delivery, Inventory target, ItemType type) {
        super("CollectDelivery", am);
        this.target = target;
        this.delivery = delivery;
        this.search = null;
        this.type = type;
    }



    @Override
    public boolean execute() {
        ItemStack stack = null;
        if(search != null) {
            if (search.invMatches(target)) {
                stack = search.bestMatch(target);
            }
        }else{
            for(ItemStack loopstack: target.stacksCopy()){
                if(loopstack.getItem().getType() == type && !loopstack.isEmpty()){
                    stack = loopstack;
                    break;
                }
            }
        }
        if(stack != null && !stack.isEmpty()) {
            Item item = stack.getItem();
            int quant = (int) min(min(floor(colonistam.getHandfull() / item.getWeight()), stack.getQuantity()), maxQuantity);
            // Go through the inventory so its weight is reduced too
            int taken = target.take(stack, quant);
            if (taken > 0) delivery.addItems(item, taken);
        }
        // Nothing (left) to collect: finish instead of sitting in the queue forever
        return true;

    }
}


