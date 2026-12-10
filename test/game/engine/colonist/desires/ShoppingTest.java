package game.engine.colonist.desires;

import game.engine.Game;
import game.engine.buildings.Dwelling;
import game.engine.buildings.workplaces.InternalMarket;
import game.engine.colonist.Colonist;
import game.engine.colonist.ColonistAvatar;
import game.engine.colonist.career.WorkSchedule;
import game.engine.colonist.career.profession.Trader;
import game.engine.economy.Industry;
import game.engine.economy.Treasury;
import game.engine.inventory.items.furniture.WoodenChair;
import game.engine.inventory.items.furniture.WoodenTable;
import game.engine.map.GameMap;
import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;
import org.junit.jupiter.api.Test;

import java.util.List;

import static game.engine.buildings.WorkshopTest.emptyTileNear;
import static game.engine.buildings.WorkshopTest.moveTo;
import static org.junit.jupiter.api.Assertions.*;

/** End to end: a Utopian notices their empty home, goes to an Internal Market, buys a chair and brings it home. */
class ShoppingTest {

    private record World(Game game, ColonistAvatar customerAv, ColonistAvatar traderAv, InternalMarket market, Dwelling home) {
        Colonist customer() { return customerAv.getColonist(); }
        Colonist trader() { return traderAv.getColonist(); }
        DesireSet desires() { return customerAv.getActionManager().getMemory().getDesires(); }
    }

    /** A customer at home and a trader on duty at an Internal Market next to it, stocked with 2 chairs. */
    private static World world() {
        Game game = new Game();
        GameMap map = game.getMap();
        ColonistAvatar traderAv = null, customerAv = null;
        for (ColonistAvatar av : map.getAvatars()) {
            if (av.getColonist().getProfession() instanceof Trader) traderAv = av;
            else if (customerAv == null) customerAv = av;
        }
        assertNotNull(traderAv);
        Dwelling home = customerAv.getColonist().getDwelling();
        assertNotNull(home);
        Tile homeTile = home.getCoords().getFirst();

        Tile tile = emptyTileNear(map, homeTile);
        InternalMarket market = new InternalMarket();
        map.placeBuilding(market, tile.col, tile.row);
        market.addSellOrder(WoodenChair.class, 2);
        market.getInv().add(new WoodenChair(), 2);

        Colonist trader = traderAv.getColonist();
        trader.unassignBuilding();
        trader.assignBuilding(market);
        trader.setSchedule(WorkSchedule.everyDay(0, 24));
        moveTo(traderAv, tile);
        trader.modEnergy(1000);

        Colonist customer = customerAv.getColonist();
        customer.setSchedule(WorkSchedule.none());
        customer.modEnergy(1000);
        customer.modHunger(-customer.getHunger());
        customer.getWallet().add(1000, "test");
        moveTo(customerAv, homeTile);
        customerAv.getActionManager().getMemoryMap().observe(tile, 0);
        return new World(game, customerAv, traderAv, market, home);
    }

    private static void run(World w, int ticks) {
        for (int t = 1; t <= ticks; t++) {
            GameTime time = new GameTime(t % 60, 12 + t / 60, 3, 3, 50_000 + t);
            for (ColonistAvatar av : List.of(w.customerAv(), w.traderAv())) {
                av.getStatus().update(time);
                av.tick(time);
            }
        }
    }

    @Test
    void emptyHomeIsNoticedAsWantsSizedByResidents() {
        World w = world();
        w.customer().drainSocialBattery(10_000);
        w.customer().rechargeSocialBattery(10_000); // full battery: recreation wins, nothing is bought
        run(w, 2);
        assertTrue(w.desires().has("furnish:WoodenTable"));
        assertTrue(w.desires().has("furnish:WoodenChair"));
        assertEquals(1, w.home().getResidentCount(), "one resident: wants 1 table and 1 chair");
        assertEquals(20, w.desires().all().stream().filter(d -> d.key().equals("furnish:WoodenTable"))
                .findFirst().orElseThrow().urgency(50_002));
    }

    @Test
    void recreationWinsWhileTheBatteryIsAboveUrgency() {
        World w = world();
        w.customer().rechargeSocialBattery(10_000);
        run(w, 120);
        assertFalse(w.home().getInv().hasItem(WoodenChair.class, 1));
        assertEquals(1100, w.customer().getWallet().getBalance(), "nothing bought");
    }

    @Test
    void customerBuysAChairAndBringsItHome() {
        World w = world();
        Treasury treasury = w.game().getColony().getTreasury();
        int traderWallet = w.trader().getWallet().getBalance();
        w.customer().drainSocialBattery(10_000); // 0 battery: any desire beats recreation

        run(w, 240);

        assertTrue(w.home().getInv().hasItem(WoodenChair.class, 1), "no chair at home; customer: "
                + w.customer().getStatus() + ", wants " + w.desires().all());
        assertEquals(1100 - 300, w.customer().getWallet().getBalance());
        assertEquals(traderWallet + 90, w.trader().getWallet().getBalance(), "trader's 30%");
        assertEquals(90, treasury.getBudget(Industry.MANUFACTURING));
        assertEquals(30, treasury.getBudget(Industry.WOODCUTTING));
        assertFalse(w.desires().has("furnish:WoodenChair"), "fulfilled");
        assertEquals(1, w.market().getInv().getByClass(WoodenChair.class).getFirst().getQuantity());

        // No tables for sale: that trip failed and the want is resting
        Desire table = w.desires().all().stream().filter(d -> d.key().equals("furnish:WoodenTable")).findFirst().orElseThrow();
        assertTrue(table.getCooldownUntil() > 0, "the table trip should have failed and cooled down");
        assertFalse(w.home().getInv().hasItem(WoodenTable.class, 1));
    }
}
