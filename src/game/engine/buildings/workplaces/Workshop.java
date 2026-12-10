package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.Recipe;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.WorkshopPanel;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A workplace where artisans turn inputs into goods (see {@code ArtisanAction}). The player places
 * {@link CraftOrder}s for this workshop's recipes; artisans fetch the inputs from storage, make one
 * unit at a time here and haul the output to storage.
 */
public abstract class Workshop extends EmployingBuilding {

    private final List<CraftOrder> orders = new ArrayList<>();

    protected Workshop(String name, int limit, int storage) {
        super(name, limit, storage, BuildingType.WORKPLACE);
    }

    /** What can be made here. */
    public abstract List<Recipe> getRecipes();

    // shortcut: always 1.0; workshop upgrades will raise it
    /** Crafting time is divided by this. */
    public double getSpeedMultiplier() { return 1.0; }

    /** Ticks to make one unit of {@code recipe} here, at least 1. */
    public int craftTicks(Recipe recipe) {
        return Math.max(1, (int) Math.round(recipe.ticks() / getSpeedMultiplier()));
    }

    /** Item types this workshop's recipes make: what artisans haul to storage. */
    public Set<ItemType> getOutputTypes() {
        Set<ItemType> types = EnumSet.noneOf(ItemType.class);
        for (Recipe r : getRecipes()) types.add(r.make().getType());
        return types;
    }

    /** Orders {@code quantity} of {@code recipe}; null if it isn't made here or the quantity is not positive. */
    public synchronized CraftOrder addOrder(Recipe recipe, int quantity) {
        if (!getRecipes().contains(recipe) || quantity <= 0) return null;
        CraftOrder order = new CraftOrder(recipe, quantity);
        orders.add(order);
        return order;
    }

    /** Open orders, oldest first. */
    public synchronized List<CraftOrder> getOrders() {
        orders.removeIf(o -> !o.isOpen());
        return List.copyOf(orders);
    }

    /** Whether one unit's inputs are here. */
    public boolean hasInputsFor(Recipe recipe) {
        synchronized (getInv()) {
            for (Map.Entry<Class<? extends Item>, Integer> in : recipe.inputs().entrySet()) {
                if (!getInv().hasItem(in.getKey(), in.getValue())) return false;
            }
            return true;
        }
    }

    /** Takes one unit's inputs out of this workshop; false (nothing taken) if any are missing. */
    public boolean takeInputsFor(Recipe recipe) {
        synchronized (getInv()) {
            if (!hasInputsFor(recipe)) return false;
            for (Map.Entry<Class<? extends Item>, Integer> in : recipe.inputs().entrySet()) {
                int left = in.getValue();
                for (var stack : getInv().getByClass(in.getKey())) {
                    if (left <= 0) break;
                    left -= getInv().take(stack, left);
                }
            }
            return true;
        }
    }

    @Override
    public BuildingStatPanel buildPanel() {
        return new WorkshopPanel(this);
    }
}
