package game.engine.inventory.items.consumable.food;

import game.engine.colonist.Colonist;
import game.engine.inventory.items.consumable.Consumable;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;

public class Utopiberry extends Item implements Consumable {
    public Utopiberry() {

        super("UtopiBerry", 2, ItemType.FOOD);

    }

    @Override
    public void consume(Colonist colonist) {
        colonist.modHunger(-2);


    }

    @Override
    public int getTime() {
        return 5;
    }
}
