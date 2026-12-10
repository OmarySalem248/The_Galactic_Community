package game.engine.inventory.items.ingots;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;

/** Smelted at a Factory from one iron ore. */
public class IronIngot extends Item {
    public IronIngot() {
        super("Iron ingot", 7, ItemType.INGOT);
    }
}
