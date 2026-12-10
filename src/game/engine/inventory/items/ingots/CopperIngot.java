package game.engine.inventory.items.ingots;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;

/** Smelted at a Factory from one copper ore. */
public class CopperIngot extends Item {
    public CopperIngot() {
        super("Copper ingot", 6, ItemType.INGOT);
    }
}
