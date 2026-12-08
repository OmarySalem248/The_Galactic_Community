package game.engine.buildings;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.consumable.food.Preparable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a restaurant serves, and how many servings of each to keep ingredients in stock for.
 * Edited from the Swing thread and read by staff on clock threads, hence synchronized.
 */
public class Menu {

    /** Never stock for fewer than this many servings of a menu item. */
    public static final int MIN_SERVINGS = 2;

    public record Entry(Preparable item, int servings) {}

    private final Class<? extends Preparable> kind;
    private final List<Entry> entries = new ArrayList<>();

    /** @param kind what may go on this menu, e.g. PreparableCafe.class */
    public Menu(Class<? extends Preparable> kind) {
        this.kind = kind;
    }

    public Class<? extends Preparable> getKind() { return kind; }

    /** Adds {@code item} with the minimum servings; false if it can't go on this menu or is already on it. */
    public synchronized boolean add(Preparable item) {
        if (!kind.isInstance(item) || indexOf(item) >= 0) return false;
        entries.add(new Entry(item, MIN_SERVINGS));
        return true;
    }

    public synchronized void remove(Preparable item) {
        int i = indexOf(item);
        if (i >= 0) entries.remove(i);
    }

    /** Swaps one menu item for another, keeping its place and servings. */
    public synchronized boolean replace(Preparable old, Preparable item) {
        int i = indexOf(old);
        if (i < 0 || !kind.isInstance(item) || indexOf(item) >= 0) return false;
        entries.set(i, new Entry(item, entries.get(i).servings()));
        return true;
    }

    public synchronized void setServings(Preparable item, int servings) {
        int i = indexOf(item);
        if (i >= 0) entries.set(i, new Entry(item, Math.max(MIN_SERVINGS, servings)));
    }

    public synchronized boolean contains(Preparable item) { return indexOf(item) >= 0; }

    public synchronized List<Entry> entries() { return List.copyOf(entries); }

    /** Ingredient class -> how many to keep in stock: servings x recipe, summed over the menu. */
    public synchronized Map<Class<? extends Item>, Integer> ingredientTargets() {
        Map<Class<? extends Item>, Integer> targets = new LinkedHashMap<>();
        for (Entry e : entries) {
            e.item().getIngredients().forEach((ingredient, perServing) ->
                    targets.merge(ingredient, perServing * e.servings(), Integer::sum));
        }
        return targets;
    }

    // Menu items are compared by class: one Muffin instance is as good as another
    private int indexOf(Preparable item) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).item().getClass() == item.getClass()) return i;
        }
        return -1;
    }
}
