package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;
import game.engine.buildings.SellOrder;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Trader;
import game.engine.economy.PriceList;
import game.engine.economy.SaleSplit;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.ExomarketPanel;

import java.util.ArrayList;
import java.util.List;

/**
 * Where traders sell the player's goods to outside buyers at {@link PriceList} prices. The player
 * puts up {@link SellOrder}s; a trader hauls the goods here and sells them, and each sale is divided
 * by this market's {@link SaleSplit}. Comes with every new world.
 */
public class Exomarket extends EmployingBuilding {

    private final List<SellOrder> orders = new ArrayList<>();
    private final SaleSplit split = SaleSplit.marketDefault();

    public Exomarket() {
        super("Exomarket", 2, 500, BuildingType.WORKPLACE);
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Trader; }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 50);
        addNeededRes(new Stone(), 50);
    }

    public SaleSplit getSplit() { return split; }

    /** Puts {@code quantity} of {@code itemClass} up for sale; null if the market doesn't buy it. */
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

    /**
     * Sells what this market holds towards {@code order}: the goods leave its inventory and the
     * order's count goes up. Returns the credits earned (0 if nothing was here to sell).
     */
    public synchronized int sell(SellOrder order) {
        if (!order.isOpen()) return 0;
        Inventory inv = getInv();
        int sold = 0;
        synchronized (inv) {
            for (ItemStack stack : inv.getByClass(order.getItemClass())) {
                int n = Math.min(stack.getQuantity(), order.remaining() - sold);
                if (n <= 0) break;
                sold += inv.take(stack, n);
            }
        }
        if (sold > 0) order.addSold(sold);
        return sold * PriceList.price(order.getItemClass());
    }

    @Override
    public BuildingStatPanel buildPanel() {
        return new ExomarketPanel(this);
    }
}
