package game.engine.inventory.items.furniture;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;

/** Made at a Crafts Area; Utopians buy it at an Internal Market and keep it in their home. No effect yet beyond being owned. */
public abstract class Furniture extends Item {
    protected Furniture(String name, float weight) {
        super(name, weight, ItemType.FURNITURE);
    }
}
