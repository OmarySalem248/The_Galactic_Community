package game.engine.actions.colonistActions.workAction.crafting;

import game.engine.actions.colonistActions.genericMacroActions.FetchAction;
import game.engine.actions.colonistActions.genericMacroActions.MacroAction;
import game.engine.actions.colonistActions.genericMacroActions.StoreAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.workplaces.Workshop;
import game.engine.colonist.ActionManager;
import game.engine.colonist.memory.ColonistMemory;
import game.engine.colonist.memory.search.ClassSearch;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.Recipe;
import game.engine.engineering.WorkshopTask;
import game.engine.event.timeline.Category;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.ItemType;
import game.engine.map.tiles.Coords;

import java.util.Map;

/**
 * An engineer working one workshop order they claimed at the hub (queued by {@code EngineerAction}).
 * Only decides; the work is done by its micros and generic macros:
 * 1. walk to the workshop ({@link MoveAction});
 * 2. haul finished goods to storage once the workshop is nearly full ({@link StoreAction});
 * 3. if one unit's inputs are here, make it ({@link CraftAction}); otherwise fetch a missing input
 *    from storage ({@link FetchAction}), skipping items whose last search came up empty.
 * Ends when the order is done or cancelled (after storing the output: the task is finished), or when
 * every missing input is on search cooldown (the task goes back to the hub's queue for a while).
 */
public class WorkshopTaskAction extends MacroAction {

    /** Haul output to storage once the workshop is this full. */
    private static final double NEAR_FULL_RATIO = 0.85;
    /** After finding storage full, wait this long before trying again. */
    private static final int STORE_RETRY_TICKS = 120;

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private final WorkshopTask task;
    private FetchAction fetch = null;
    private StoreAction store = null;
    private int storeBlockedUntil = -1;
    private boolean closing = false; // order closed: storing the last output before finishing

    public WorkshopTaskAction(ActionManager colonist, WorkshopTask task) {
        super("Going to the " + task.getWorkshop().getType(), colonist);
        this.task = task;
    }

    public WorkshopTask getTask() { return task; }

    @Override
    public void updateQueue() {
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

        Workshop workshop = task.getWorkshop();
        CraftOrder order = task.getOrder();

        if (!order.isOpen()) { // done or cancelled: store what was made, then hand the task back
            ItemType output = closing ? null : outputToStore(workshop, true);
            if (output != null) {
                closing = true;
                startStore(workshop, output);
                return;
            }
            task.getHub().finishWorkshopTask(task);
            setComplete(true);
            return;
        }
        if (!colonistam.status().getshouldWork()) return; // nothing new after the shift: EngineerAction ends it

        Coords coords = workshop.getRealCoords();
        if (!colonistam.getCurrentTile().same(coords)) {
            setName("Going to the " + workshop.getType());
            queueAction(new QueuedAction(new MoveAction(colonistam, coords, false), 10, true, true));
            return;
        }

        ItemType output = outputToStore(workshop, false);
        if (output != null) {
            startStore(workshop, output);
            return;
        }

        Recipe recipe = order.getRecipe();
        if (workshop.hasInputsFor(recipe)) {
            setName("Making a " + recipe.getName());
            queueAction(new QueuedAction(new CraftAction(colonistam, workshop, order), 50, true, false));
            return;
        }
        for (Map.Entry<Class<? extends Item>, Integer> in : recipe.inputs().entrySet()) {
            int short_ = in.getValue() * order.remaining() - count(workshop.getInv(), in.getKey());
            if (short_ <= 0 || colonistam.getMemory().isClassOnCooldown(in.getKey(), now())) continue;
            setName("Fetching " + in.getKey().getSimpleName());
            fetch = new FetchAction(colonistam, new ClassSearch(short_, coords, coords, in.getKey()), coords, workshop.getInv());
            queueAction(new QueuedAction(fetch, 30, true, false));
            return;
        }

        // Every missing input came up empty recently: give the order back to the hub for a while
        task.getHub().releaseWorkshopTask(task, now() + ColonistMemory.SEARCH_COOLDOWN_TICKS);
        setName("No materials for " + recipe.getName());
        setComplete(true);
    }

    private void startStore(Workshop workshop, ItemType output) {
        setName("Storing goods");
        store = new StoreAction(colonistam, workshop.getPreferredStorage(), workshop, output);
        queueAction(new QueuedAction(store, 30, true, false));
    }

    /**
     * The output type to haul to storage now, or null: some output is here and the workshop is nearly
     * full (or the order is over). Not while storage was recently found full.
     */
    private ItemType outputToStore(Workshop workshop, boolean orderOver) {
        if (now() < storeBlockedUntil) return null;
        Inventory inv = workshop.getInv();
        boolean nearFull = inv.getCurrentWeight() >= inv.getMaxWeight() * NEAR_FULL_RATIO;
        if (!nearFull && !orderOver) return null;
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
    public boolean canStopNow() {
        return (fetch == null || !fetch.isCarrying()) && store == null
                && !getMicroQueue().isQueued(CraftAction.class);
    }
}
