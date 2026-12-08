package game.engine.actions.colonistActions.genericMacroActions;

import game.engine.actions.colonistActions.genericMicroActions.consumeActions.ConsumeAction;
import game.engine.actions.interactions.OrderInteraction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.Order;
import game.engine.buildings.Restaurant;
import game.engine.colonist.ActionManager;
import game.engine.colonist.ColonistAvatar;
import game.engine.colonist.career.profession.Barista;
import game.engine.colonist.personality.PersonalityTraits;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.consumable.Consumable;
import game.engine.map.tiles.Tile;

/**
 * Ordering food at the restaurant the customer is standing in:
 * 1. find an on-shift barista of this restaurant nearby and order from them (an {@link OrderInteraction});
 * 2. wait for the food, as long as their patience allows, then cancel;
 * 3. eat it.
 * Ends unserved if there's no barista, the order fell through, or they gave up; see {@link #wasServed()}.
 */
public class OrderFoodAction extends MacroAction {

    private enum Stage { FIND_BARISTA, ORDERING, WAITING, EATING }

    /** Ticks to keep trying to catch a busy barista before giving up. */
    private static final int FIND_TICKS = 10;
    /** Wait for a customer of average (0) patience; patience -100..100 makes it 0.5x..1.5x. */
    private static final int BASE_WAIT = 60;

    private final Restaurant restaurant;
    private Stage stage = Stage.FIND_BARISTA;
    private int ticks = 0;
    private OrderInteraction ordering;
    private Order order;
    private boolean served = false;

    public OrderFoodAction(ActionManager colonist, Restaurant restaurant) {
        super("Ordering", colonist);
        this.restaurant = restaurant;
    }

    /** Being served shows as eating (ConsumeAction); only a failed visit is recorded here. */
    @Override
    public String timelineText() { return served ? null : "left without being served"; }

    /** True once the food has been handed over. */
    public boolean wasServed() { return served; }

    @Override
    public void updateQueue() {
        ticks++;
        switch (stage) {
            case FIND_BARISTA -> {
                if (!inRestaurant() || restaurant.chooseFor(colonist) == null || ticks > FIND_TICKS) {
                    setComplete(true);
                    return;
                }
                ColonistAvatar barista = findBarista();
                if (barista == null) return; // busy or not here yet: try again next tick
                OrderInteraction talk = new OrderInteraction(colonist, barista.getColonist(), restaurant,
                        colonistam.getEventBus());
                if (!talk.claim(now())) return;
                ordering = talk;
                queueAction(new QueuedAction(talk, 30, true, false));
                stage = Stage.ORDERING;
            }
            case ORDERING -> {
                if (!ordering.getComplete()) return;
                order = ordering.getOrder();
                if (order == null) {
                    setComplete(true); // cut short, or nothing could be made
                    return;
                }
                setName("Waiting to be served");
                ticks = 0;
                stage = Stage.WAITING;
            }
            case WAITING -> {
                Item food = order.takeFood();
                if (food != null) {
                    served = true;
                    setName("Eating " + food.getName());
                    queueAction(new QueuedAction(new ConsumeAction(colonistam, (Consumable) food), 30, true, false));
                    stage = Stage.EATING;
                    return;
                }
                if (!order.isOpen() || !inRestaurant() || ticks > patience()) {
                    order.cancel();
                    setComplete(true);
                }
            }
            case EATING -> {
                if (!getMicroQueue().isQueued(ConsumeAction.class)) setComplete(true);
            }
        }
    }

    /** How long this customer waits for their food. */
    private int patience() {
        return BASE_WAIT * (200 + colonist.getPersonality().getTrait(PersonalityTraits.PATIENCE)) / 200;
    }

    private boolean inRestaurant() {
        return colonistam.getCurrentTile().getBuilding() == restaurant;
    }

    /** An on-shift barista of this restaurant on the tiles around us, inside it. */
    private ColonistAvatar findBarista() {
        for (Tile tile : colonistam.getNearbyTiles()) {
            if (tile == null || tile.getBuilding() != restaurant) continue;
            for (ColonistAvatar other : tile.getColonists()) {
                if (other.getColonist() == colonist) continue;
                if (other.getColonist().getAssignedBuilding() == restaurant
                        && other.getColonist().getProfession() instanceof Barista
                        && other.getStatus().getshouldWork()
                        && !other.getStatus().getIsAsleep()) {
                    return other;
                }
            }
        }
        return null;
    }

    private int now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }

    /** Giving up halfway (e.g. bumped by sleep) cancels the order so the food isn't made for nobody. */
    @Override
    public void setComplete(boolean complete) {
        if (complete && order != null && !served) order.cancel();
        super.setComplete(complete);
    }
}
