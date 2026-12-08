package game.engine.inventory.items.consumable.food;

import game.engine.colonist.Colonist;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;
import game.engine.inventory.items.consumable.Consumable;

import java.util.Map;

public class Muffin extends Item implements Consumable, PreparableCafe {
    public Muffin() {
        super("Muffin", 1, ItemType.FOOD);
    }

    @Override
    public void consume(Colonist colonist) {
        // per tick, for getTime() ticks: -48 hunger in all (4 raw berries give -40), +4 mood
        colonist.modHunger(-12);
        colonist.modMood(1); // a small treat
    }

    @Override
    public int getTime() {
        return 4;
    }

    @Override
    public Map<Class<? extends Item>, Integer> getIngredients() {
        return Map.of(Utopiberry.class, 4);
    }
}
