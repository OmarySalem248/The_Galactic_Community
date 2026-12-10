package game.engine.economy;

import game.engine.Game;
import game.engine.buildings.Building;
import game.engine.buildings.SellOrder;
import game.engine.buildings.workplaces.Exomarket;
import game.engine.colonist.Colonist;
import game.engine.inventory.items.furniture.WoodenChair;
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
    void sellingTakesGoodsFromTheMarketAtTheListPricePlusExportTax() {
        Game game = new Game();
        Exomarket market = market(game);
        SellOrder order = market.addSellOrder(Diamond.class, 3);
        market.getInv().add(new Diamond(), 5);

        assertEquals(3 * 660, market.sell(order), "600 list + 10% export tax");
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
        // 5 seeds at 10 + 10% tax = 55
        assertTrue(treasury.getBudget(Industry.MINING) >= 5, "mining's 10% of 55 credits");
        assertTrue(treasury.getBudget(Industry.MANUFACTURING) >= 11, "manufacturing's 20% of 55 credits");
        assertTrue(trader.getWallet().getBalance() >= 100 + 5, "the trader's 10% on top of wages");
        assertTrue(treasury.recent().stream().anyMatch(l -> l.contains("UberrySeed")));
    }

    @Test
    void aChairSellsFor330AndAllOfItIsSplit() {
        Game game = new Game();
        Exomarket market = market(game);
        Colonist trader = market.getColonists().getFirst();
        Treasury treasury = game.getColony().getTreasury();
        int pool = treasury.getPlayerPool();
        int wallet = trader.getWallet().getBalance();
        SellOrder order = market.addSellOrder(WoodenChair.class, 1);
        market.getInv().add(new WoodenChair(), 1);

        int credits = market.sell(order);
        assertEquals(330, credits);
        treasury.applySale(credits, market.getSplit(), trader, "chair");
        assertEquals(pool + 198, treasury.getPlayerPool(), "60%");
        assertEquals(wallet + 33, trader.getWallet().getBalance(), "10%");
        assertEquals(66, treasury.getBudget(Industry.MANUFACTURING), "20%");
        assertEquals(33, treasury.getBudget(Industry.MINING), "10%");
    }
}
