package game.engine.inventory.items.consumable.food;

import game.engine.inventory.items.Item;

import java.util.Map;

/** Food made from other items. */
public interface Preparable {
    /** Ingredient class -> how many of it one serving takes. */
    Map<Class<? extends Item>, Integer> getIngredients();
}
