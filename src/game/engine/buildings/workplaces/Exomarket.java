package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.SellOrder;
import game.engine.economy.PriceList;
import game.engine.economy.SaleSplit;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

/**
 * Where traders sell the player's goods to outside buyers. Buyers pay the {@link PriceList} price
 * plus a {@value #EXPORT_TAX_PCT}% export tax, and the whole amount is divided by the sale split.
 * Comes with every new world.
 */
public class Exomarket extends Market {

    /** Added on top of the list price; paid by the outside buyer, so it's all colony income. */
    public static final int EXPORT_TAX_PCT = 10;

    public Exomarket() {
        super("Exomarket", 2, 500, BuildingType.WORKPLACE, SaleSplit.marketDefault());
    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 50);
        addNeededRes(new Stone(), 50);
    }

    /** List price plus the export tax (rounded down). */
    @Override
    public int buyerPrice(Class<? extends Item> itemClass) {
        return PriceList.price(itemClass) * (100 + EXPORT_TAX_PCT) / 100;
    }

    /**
     * Sells what this market holds towards {@code order}: the goods leave its inventory and the
     * order's count goes up. Returns the credits earned, tax included (0 if nothing was here to sell).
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
        return sold * buyerPrice(order.getItemClass());
    }
}
