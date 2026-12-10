package game.engine.crafting;

import game.engine.inventory.items.Item;

import java.util.Map;
import java.util.function.Supplier;

/**
 * One unit of output made from {@code inputs} in {@code ticks} (before the workshop's speed
 * multiplier). Recipes are made at a {@link game.engine.buildings.workplaces.Workshop}.
 */
public record Recipe(Supplier<? extends Item> output, Map<Class<? extends Item>, Integer> inputs, int ticks) {

    /** A fresh unit of the output. */
    public Item make() { return output.get(); }

    public Class<? extends Item> outputClass() { return make().getClass(); }

    public String getName() { return make().getName(); }

    @Override
    public String toString() {
        StringBuilder in = new StringBuilder();
        inputs.forEach((cls, n) -> in.append(in.isEmpty() ? "" : ", ").append(n).append(' ').append(cls.getSimpleName()));
        return getName() + " (" + in + ", " + ticks + " ticks)";
    }
}
