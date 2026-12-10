package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;
import game.engine.buildings.SellOrder;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Trader;
import game.engine.economy.PriceList;
import game.engine.economy.SaleSplit;
import game.engine.inventory.items.Item;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.MarketPanel;

import java.util.ArrayList;
import java.util.List;

/**
 * A building where traders sell the player's goods. The player puts up {@link SellOrder}s, a trader
 * hauls the goods here from storage, and each sale is divided by this market's {@link SaleSplit}.
 * Who buys differs: outside buyers at the {@link Exomarket}, Utopians at an {@link InternalMarket}.
 */
public abstract class Market extends EmployingBuilding {

    private final List<SellOrder> orders = new ArrayList<>();
    private final SaleSplit split;

    protected Market(String name, int limit, int storage, BuildingType type, SaleSplit split) {
        super(name, limit, storage, type);
        this.split = split;
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Trader; }

    public SaleSplit getSplit() { return split; }

    /** What a buyer here pays for one {@code itemClass}, or 0 if it isn't on the price list. */
    public abstract int buyerPrice(Class<? extends Item> itemClass);

    /** Puts {@code quantity} of {@code itemClass} up for sale; null if it isn't on the price list. */
    public synchronized SellOrder addSellOrder(Class<? extends Item> itemClass, int quantity) {
        if (PriceList.price(itemClass) <= 0 || quantity <= 0) return null;
        SellOrder order = new SellOrder(itemClass, quantity);
        orders.add(order);
        return order;
    }

    /** Open sell orders, oldest first. */
    public synchronized List<SellOrder> getOrders() {
        orders.removeIf(o -> !o.isOpen());
        return List.copyOf(orders);
    }

    /** The oldest open order for {@code itemClass}, or null. */
    public synchronized SellOrder openOrderFor(Class<? extends Item> itemClass) {
        for (SellOrder o : getOrders()) if (o.getItemClass() == itemClass) return o;
        return null;
    }

    @Override
    public BuildingStatPanel buildPanel() {
        return new MarketPanel(this);
    }
}
