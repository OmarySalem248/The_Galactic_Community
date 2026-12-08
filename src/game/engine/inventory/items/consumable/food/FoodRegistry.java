package game.engine.inventory.items.consumable.food;

import java.util.List;

/** Every preparable food, for menus to choose from. */
public final class FoodRegistry {
    // shortcut: hand-maintained list, replace with an item registry when there are more items
    private static final List<Preparable> ALL = List.of(new Muffin(), new Smoothie());

    private FoodRegistry() {}

    public static List<Preparable> all() { return ALL; }

    /** Foods that may go on a menu restricted to {@code kind} (e.g. PreparableCafe.class). */
    public static List<Preparable> allOf(Class<? extends Preparable> kind) {
        return ALL.stream().filter(kind::isInstance).toList();
    }
}
