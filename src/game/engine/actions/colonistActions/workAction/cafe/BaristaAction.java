package game.engine.actions.colonistActions.workAction.cafe;

import game.engine.actions.colonistActions.genericMacroActions.FetchAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.Restaurant;
import game.engine.colonist.ActionManager;
import game.engine.colonist.memory.search.ClassSearch;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.map.tiles.Coords;

import java.util.Map;

/**
 * Barista's work:
 * 1. report to the assigned restaurant;
 * 2. read the menu's ingredient targets and fetch whatever the restaurant is short of, one
 *    ingredient at a time (skipping ones whose last search came up empty);
 * 3. otherwise wait for customers (serving orders comes later).
 * Stock targets above what the restaurant can hold just stop at full: FetchAction carries the rest back.
 */
public class BaristaAction extends WorkAction {

    private boolean reported = false;
    private FetchAction fetch = null;

    public BaristaAction(ActionManager colonist) {
        super("Going to the cafe", colonist);
    }

    private Restaurant restaurant() {
        return colonist.getAssignedBuilding() instanceof Restaurant r ? r : null;
    }

    @Override
    public void updateQueue() {
        Restaurant restaurant = restaurant();
        if (restaurant == null) {
            setComplete(true);
            return;
        }
        if (fetch != null) {
            if (!fetch.getComplete()) return;
            fetch = null;
        }
        if (getMicroQueue().isQueued(MoveAction.class)) return;
        if (!colonistam.status().getshouldWork()) return; // nothing in hand: the shift can end

        Coords cafe = restaurant.getRealCoords();
        if (!reported) {
            if (!colonistam.getCurrentTile().same(cafe)) {
                setName("Going to the cafe");
                queueAction(new QueuedAction(new MoveAction(colonistam, cafe, false), 10, true, true));
                return;
            }
            reported = true;
        }

        for (Map.Entry<Class<? extends Item>, Integer> target : restaurant.getMenu().ingredientTargets().entrySet()) {
            Class<? extends Item> ingredient = target.getKey();
            int missing = target.getValue() - count(restaurant, ingredient);
            if (missing <= 0 || colonistam.getMemory().isClassOnCooldown(ingredient, now())) continue;
            setName("Fetching " + ingredient.getSimpleName());
            fetch = new FetchAction(colonistam, new ClassSearch(missing, cafe, cafe, ingredient), cafe, restaurant.getInv());
            queueAction(new QueuedAction(fetch, 30, true, false));
            return;
        }

        if (!colonistam.getCurrentTile().same(cafe)) {
            queueAction(new QueuedAction(new MoveAction(colonistam, cafe, false), 10, true, true));
            return;
        }
        setName("Waiting for customers");
    }

    private static int count(Restaurant restaurant, Class<? extends Item> ingredient) {
        return restaurant.getInv().getByClass(ingredient).stream().mapToInt(ItemStack::getQuantity).sum();
    }

    private int now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }

    /** Not while carrying ingredients: they'd be lost. */
    @Override
    public boolean canStopNow() {
        return fetch == null || !fetch.isCarrying();
    }
}
