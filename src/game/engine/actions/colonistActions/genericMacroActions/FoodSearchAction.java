package game.engine.actions.colonistActions.genericMacroActions;

import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.BuildingType;
import game.engine.buildings.Restaurant;
import game.engine.colonist.ActionManager;
import game.engine.colonist.memory.search.TypeSearch;
import game.engine.event.timeline.Category;
import game.engine.event.timeline.Importance;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.ItemType;
import game.engine.map.tiles.BuildingSnapshot;
import game.engine.map.tiles.Coords;

import java.util.EnumSet;

/**
 * A famished Utopian looking for food: the nearest remembered restaurant first (order there, see
 * {@link OrderFoodAction}), then storage if they weren't served.
 * Food found in storage goes into their own inventory, where the hunger check eats it.
 * A failed storage search is recorded in memory (FOOD), which puts searching on cooldown.
 */
public class FoodSearchAction extends MacroAction {

    @Override
    public Category timelineCategory() { return Category.HEALTH; }

    private enum Stage { RESTAURANT, STORAGE }

    private Stage stage = Stage.RESTAURANT;
    private final BuildingSnapshot restaurant;
    private OrderFoodAction order;
    private SearchAction search;
    private boolean foundNothing = false;

    /** Only a failed search is recorded; finding food shows up as eating. */
    @Override
    public String timelineText() { return foundNothing ? "couldn't find any food" : null; }

    @Override
    public Importance timelineImportance() { return Importance.IMPORTANT; }

    public FoodSearchAction(ActionManager colonist) {
        super("Looking for food", colonist);
        restaurant = colonist.getMemoryMap().nearestBuilding(
                EnumSet.of(BuildingType.RESTRAUNT), colonist.getCurrentTile().getCoords());
        if (restaurant == null) stage = Stage.STORAGE;
    }

    @Override
    public void updateQueue() {
        switch (stage) {
            case RESTAURANT -> {
                if (!colonistam.getCurrentTile().same(restaurant.coords())) {
                    if (!getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, restaurant.coords()), 30, false, true));
                    }
                    return;
                }
                if (order == null) {
                    int now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
                    if (!(colonistam.getCurrentTile().getBuilding() instanceof Restaurant r) || !r.isManned(now)) {
                        stage = Stage.STORAGE; // not a restaurant (any more), or closed: try storage
                        return;
                    }
                    order = new OrderFoodAction(colonistam, r);
                    queueAction(new QueuedAction(order, 30, true, false));
                    return;
                }
                if (!order.getComplete()) return;
                if (order.wasServed()) {
                    setComplete(true);
                    return;
                }
                // No barista, nothing in stock, or they gave up waiting: carry on to storage
                stage = Stage.STORAGE;
            }
            case STORAGE -> {
                if (search == null) {
                    Coords here = colonistam.getCurrentTile().getCoords();
                    search = new SearchAction(colonistam, new TypeSearch(3, here, here, ItemType.FOOD), true);
                    queueAction(new QueuedAction(search, 30, true, false));
                    return;
                }
                if (!search.getComplete()) return;
                for (ItemStack s : search.getDelivery().getItems()) {
                    colonist.getInventory().add(s.getItem(), s.getQuantity());
                }
                foundNothing = search.getDelivery().isEmpty();
                setComplete(true);
            }
        }
    }
}
