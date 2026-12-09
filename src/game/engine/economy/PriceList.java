package game.engine.economy;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.consumable.food.UtopiaBar;
import game.engine.inventory.items.consumable.food.Utopiberry;
import game.engine.inventory.items.resources.CopperOre;
import game.engine.inventory.items.resources.Diamond;
import game.engine.inventory.items.resources.GoldOre;
import game.engine.inventory.items.resources.IronOre;
import game.engine.inventory.items.resources.Ruby;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;
import game.engine.inventory.items.seed.UberrySeed;

import java.util.LinkedHashMap;
import java.util.Map;

/** What the Exomarket's outside buyers pay per item, in credits. Every price is a multiple of 10 so splits divide cleanly. */
public final class PriceList {

    private static final Map<Class<? extends Item>, Integer> PRICES = new LinkedHashMap<>();

    static {
        PRICES.put(Stone.class, 10);
        PRICES.put(Wood.class, 20);
        PRICES.put(UberrySeed.class, 10);
        PRICES.put(Utopiberry.class, 10);
        PRICES.put(UtopiaBar.class, 20);
        PRICES.put(CopperOre.class, 50);
        PRICES.put(IronOre.class, 60);
        PRICES.put(GoldOre.class, 150);
        PRICES.put(Ruby.class, 400);
        PRICES.put(Diamond.class, 600);
    }

    private PriceList() {}

    /** Credits per item, or 0 if the market doesn't buy it. */
    public static int price(Class<? extends Item> itemClass) {
        return PRICES.getOrDefault(itemClass, 0);
    }

    /** Everything the market buys, in list order, with its price. */
    public static Map<Class<? extends Item>, Integer> all() {
        return java.util.Collections.unmodifiableMap(PRICES);
    }
}
