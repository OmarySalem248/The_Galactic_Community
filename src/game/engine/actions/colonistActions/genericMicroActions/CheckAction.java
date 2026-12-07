package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.colonist.ActionManager;
import game.engine.colonist.memory.search.Search;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.ItemStack;

public class CheckAction extends MicroAction{
    public CheckAction(ActionManager colonist, Inventory target, Search search) {
        super("Checking", colonist);
    }

    @Override
    public boolean execute() {
        return false;
    }
}
