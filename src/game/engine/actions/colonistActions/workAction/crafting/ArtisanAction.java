package game.engine.actions.colonistActions.workAction.crafting;

import game.engine.actions.colonistActions.genericMacroActions.FetchAction;
import game.engine.actions.colonistActions.genericMacroActions.StoreAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.workplaces.Workshop;
import game.engine.colonist.ActionManager;
import game.engine.colonist.memory.search.ClassSearch;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.Recipe;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.ItemType;
import game.engine.map.tiles.Coords;

import java.util.Map;

/**
 * An artisan's work at their {@link Workshop} (Smelter at a Factory, Craftsman at a Crafts Area):
 * 1. report to the workshop;
 * 2. haul finished goods to storage once the workshop is nearly full, or when no orders are left;
 * 3. for the oldest open order: if one unit's inputs are here, make it ({@link CraftAction});
 *    otherwise fetch the missing inputs from storage (skipping items whose last search came up empty);
 * 4. otherwise wait for work orders.
 */
public class ArtisanAction extends WorkAction {

    /** Haul output to storage once the workshop is this full. */
    private static final double NEAR_FULL_RATIO = 0.85;
    /** After finding storage full, wait this long before trying again. */
    private static final int STORE_RETRY_TICKS = 120;

    private boolean reported = false;
    private FetchAction fetch = null;
    private StoreAction store = null;
    private int storeBlockedUntil = -1;

    public ArtisanAction(ActionManager colonist) {
        super("Going to work", colonist);
    }

    private Workshop workshop() {
        return colonist.getAssignedBuilding() instanceof Workshop w ? w : null;
    }

    @Override
    public void updateQueue() {
        Workshop workshop = workshop();
        if (workshop == null) {
            setComplete(true);
            return;
        }
        if (fetch != null) {
            if (!fetch.getComplete()) return;
            fetch = null;
        }
        if (store != null) {
            if (!store.getComplete()) return;
            if (store.wasStorageFull()) storeBlockedUntil = now() + STORE_RETRY_TICKS;
            store = null;
        }
        if (getMicroQueue().isQueued(MoveAction.class) || getMicroQueue().isQueued(CraftAction.class)) return;
        if (!colonistam.status().getshouldWork()) return; // nothing in hand: the shift can end

        Coords coords = workshop.getRealCoords();
        if (!reported) {
            if (!colonistam.getCurrentTile().same(coords)) {
                setName("Going to the " + workshop.getType());
                queueAction(new QueuedAction(new MoveAction(colonistam, coords, false), 10, true, true));
                return;
            }
            reported = true;
        }

        var orders = workshop.getOrders();
        ItemType output = outputToStore(workshop, orders.isEmpty());
        if (output != null) {
            setName("Storing goods");
            store = new StoreAction(colonistam, workshop.getPreferredStorage(), workshop, output);
            queueAction(new QueuedAction(store, 30, true, false));
            return;
        }

        for (CraftOrder order : orders) {
            Recipe recipe = order.getRecipe();
            if (workshop.hasInputsFor(recipe)) {
                if (!colonistam.getCurrentTile().same(coords)) break; // walk back first
                setName("Making a " + recipe.getName());
                queueAction(new QueuedAction(new CraftAction(colonistam, workshop, order), 50, true, false));
                return;
            }
            Class<? extends Item> missing = null;
            int need = 0;
            for (Map.Entry<Class<? extends Item>, Integer> in : recipe.inputs().entrySet()) {
                int short_ = in.getValue() * order.remaining() - count(workshop.getInv(), in.getKey());
                if (short_ <= 0 || colonistam.getMemory().isClassOnCooldown(in.getKey(), now())) continue;
                missing = in.getKey();
                need = short_;
                break;
            }
            if (missing == null) continue; // inputs can't be found right now: try the next order
            setName("Fetching " + missing.getSimpleName());
            fetch = new FetchAction(colonistam, new ClassSearch(need, coords, coords, missing), coords, workshop.getInv());
            queueAction(new QueuedAction(fetch, 30, true, false));
            return;
        }

        if (!colonistam.getCurrentTile().same(coords)) {
            queueAction(new QueuedAction(new MoveAction(colonistam, coords, false), 10, true, true));
            return;
        }
        setName(orders.isEmpty() ? "Waiting for work orders" : "Waiting for materials");
    }

    /**
     * The output type to haul to storage now, or null: some output is here and the workshop is nearly
     * full, or there's nothing left to make. Not while storage was recently found full.
     */
    private ItemType outputToStore(Workshop workshop, boolean noOrders) {
        if (now() < storeBlockedUntil) return null;
        Inventory inv = workshop.getInv();
        boolean nearFull = inv.getCurrentWeight() >= inv.getMaxWeight() * NEAR_FULL_RATIO;
        if (!nearFull && !noOrders) return null;
        for (ItemType type : workshop.getOutputTypes()) if (inv.hasType(type)) return type;
        return null;
    }

    private static int count(Inventory inv, Class<? extends Item> cls) {
        return inv.getByClass(cls).stream().mapToInt(ItemStack::getQuantity).sum();
    }

    private int now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }

    /** Not while carrying goods (they'd be lost) or in the middle of making something. */
    @Override
    public boolean canStopNow() {
        return (fetch == null || !fetch.isCarrying()) && store == null
                && !getMicroQueue().isQueued(CraftAction.class);
    }
}
