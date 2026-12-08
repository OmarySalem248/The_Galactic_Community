package game.engine.inventory.items.consumable.food;

import game.engine.colonist.Colonist;
import game.engine.inventory.items.consumable.Consumable;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;

public class UtopiaBar extends Item implements Consumable {
    public UtopiaBar() {
        super("UtopiaBar", 2, ItemType.FOOD);
    }

    @Override
    public void consume(Colonist colonist) {
        colonist.modHunger(-10);
    }

    @Override
    public int getTime() {
        return 4;
    }
}
