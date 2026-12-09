package game.engine.inventory.items.consumable.food;

import game.engine.inventory.items.Item;

import java.util.Map;

/** Food made from other items. */
public interface Preparable {
    /** Ingredient class -> how many of it one serving takes. */
    Map<Class<? extends Item>, Integer> getIngredients();

    /** Total hunger one serving takes off. */
    int getFilling();

    /** Ticks to prepare one serving (before any skill modifier). */
    int getPrepTicks();

    /** What one serving costs a paying customer, in credits. */
    int getPrice();

    /** A fresh serving to hand over. */
    Item create();
}
