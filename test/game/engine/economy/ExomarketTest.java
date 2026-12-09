package game.engine.economy;

import game.engine.Game;
import game.engine.buildings.Building;
import game.engine.buildings.SellOrder;
import game.engine.buildings.workplaces.Exomarket;
import game.engine.colonist.Colonist;
import game.engine.inventory.items.resources.Diamond;
import game.engine.inventory.items.resources.Wood;
import game.engine.inventory.items.seed.UberrySeed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExomarketTest {

    private static Exomarket market(Game game) {
        for (Building b : game.getColony().getBuildings()) if (b instanceof Exomarket m) return m;
        throw new AssertionError("no Exomarket in a new world");
    }

    @Test
    void newWorldHasAnExomarketWithATrader() {
        Game game = new Game();
        Exomarket market = market(game);
        assertEquals(1, market.getColonists().size());
        assertEquals("Trader", market.getColonists().getFirst().getProfession().getName());
    }

    @Test
    void sellingTakesGoodsFromTheMarketAtTheListPrice() {
        Game game = new Game();
        Exomarket market = market(game);
        SellOrder order = market.addSellOrder(Diamond.class, 3);
        market.getInv().add(new Diamond(), 5);

        assertEquals(3 * 600, market.sell(order));
        assertFalse(order.isOpen());
        assertEquals(2, market.getInv().getByClass(Diamond.class).getFirst().getQuantity());
        assertNull(market.addSellOrder(Wood.class, 0), "nothing to sell");
    }

    @Test
    void traderHaulsGoodsFromStorageAndSellsThem() {
        Game game = new Game();
        Exomarket market = market(game);
        Colonist trader = market.getColonists().getFirst();
        SellOrder order = market.addSellOrder(UberrySeed.class, 5);

        for (int t = 0; t < 1440 && order.isOpen(); t++) game.getClock().tickOnce();

        assertFalse(order.isOpen(), "the trader never sold the seeds: " + order);
        Treasury treasury = game.getColony().getTreasury();
        assertTrue(treasury.getBudget(Industry.MINING) >= 5, "mining's 10% of 50 credits");
        assertTrue(trader.getWallet().getBalance() >= 100 + 5, "the trader's 10% on top of wages");
        assertTrue(treasury.recent().stream().anyMatch(l -> l.contains("UberrySeed")));
    }
}
