package game.engine.inventory.items.consumable.food;

import game.engine.colonist.Colonist;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;
import game.engine.inventory.items.consumable.Consumable;

import java.util.Map;

public class Smoothie extends Item implements Consumable, PreparableCafe {
    public Smoothie() {
        super("Smoothie", 1, ItemType.FOOD);
    }

    @Override
    public void consume(Colonist colonist) {
        // per tick, for getTime() ticks: -36 hunger in all (3 raw berries give -30)
        colonist.modHunger(-12);
    }

    @Override
    public int getTime() {
        return 3;
    }

    @Override
    public Map<Class<? extends Item>, Integer> getIngredients() {
        return Map.of(Utopiberry.class, 3);
    }
}
