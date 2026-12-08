package game.engine.buildings;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.job.BaristaJob;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.consumable.food.Preparable;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.RestaurantPanel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A building that serves food from a player-editable {@link Menu}. */
public abstract class Restaurant extends EmployingBuilding {

    private final Menu menu;
    private final List<Order> orders = new ArrayList<>();

    /** @param menuKind what may go on the menu, e.g. PreparableCafe.class */
    public Restaurant(String name, int limit, int storage, Class<? extends Preparable> menuKind) {
        super(name, limit, storage, BuildingType.RESTRAUNT);
        this.menu = new Menu(menuKind);
    }

    public Menu getMenu() { return menu; }

    /** What a paying {@code customer} orders from the menu, or null if nothing will do. */
    public Preparable chooseFor(Colonist customer) {
        return chooseFor(customer, false);
    }

    /**
     * What {@code customer} orders from the menu, or null if nothing will do.
     * For now the most filling item the restaurant can make right now.
     * @param free no charge (a staff meal): cost won't limit the choice, other preferences still will
     */
    // shortcut: no money yet, so "what they can afford" is "what's in stock"; add the customer's means here (skip when free)
    public Preparable chooseFor(Colonist customer, boolean free) {
        Preparable best = null;
        for (Menu.Entry entry : menu.entries()) {
            Preparable item = entry.item();
            if (canMake(item) && (best == null || item.getFilling() > best.getFilling())) best = item;
        }
        return best;
    }

    public boolean canMake(Preparable item) {
        for (Map.Entry<Class<? extends Item>, Integer> need : item.getIngredients().entrySet()) {
            if (!getInv().hasItem(need.getKey(), need.getValue())) return false;
        }
        return true;
    }

    /**
     * Takes the order (from the ORDER_PLACED event): its ingredients come out of stock and it goes
     * to the restaurant's list and its barista's. Cancelled if the ingredients have gone meanwhile.
     */
    public synchronized void placeOrder(Order order) {
        Inventory inv = getInv();
        synchronized (inv) { // check and take as one step: staff on other threads use the same stock
            if (!canMake(order.getItem())) {
                order.cancel();
                return;
            }
            for (Map.Entry<Class<? extends Item>, Integer> need : order.getItem().getIngredients().entrySet()) {
                Item ingredient = inv.getByClass(need.getKey()).getFirst().getItem();
                inv.remove(ingredient, need.getValue());
                order.addIngredient(ingredient, need.getValue());
            }
        }
        orders.removeIf(o -> !o.isOpen());
        orders.add(order);
        if (order.getBarista().getJob() instanceof BaristaJob job) job.addOrder(order);
    }

    /** Open orders, oldest first. */
    public synchronized List<Order> getOrders() {
        orders.removeIf(o -> !o.isOpen());
        return List.copyOf(orders);
    }

    @Override
    public BuildingStatPanel buildPanel() {
        return new RestaurantPanel(this);
    }
}
