package game.engine.inventory.items.ingots;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;

/** Smelted at a Factory from one gold ore. */
public class GoldIngot extends Item {
    public GoldIngot() {
        super("Gold ingot", 8, ItemType.INGOT);
    }
}
