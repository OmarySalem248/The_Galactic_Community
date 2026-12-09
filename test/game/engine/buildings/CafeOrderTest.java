package game.engine.buildings;

import game.engine.Game;
import game.engine.buildings.recreation.Cafe;
import game.engine.colonist.Colonist;
import game.engine.colonist.ColonistAvatar;
import game.engine.colonist.career.WorkSchedule;
import game.engine.colonist.career.profession.ProfessionRegistry;
import game.engine.economy.Industry;
import game.engine.inventory.items.consumable.food.Muffin;
import game.engine.inventory.items.consumable.food.Smoothie;
import game.engine.inventory.items.consumable.food.Utopiberry;
import game.engine.map.GameMap;
import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** End to end: a hungry Utopian in a stocked cafe with a barista on shift orders, gets served and eats. */
class CafeOrderTest {

    private static final int TICKS = 200;

    @Test
    void hungryCustomerIsServedByTheBarista() {
        Game game = new Game();
        GameMap map = game.getMap();
        ColonistAvatar customerAv = map.getAvatars().get(0);
        ColonistAvatar baristaAv = map.getAvatars().get(1);
        Colonist customer = customerAv.getColonist();
        Colonist barista = baristaAv.getColonist();

        // Both look around from where they start, so their memory maps cover the cafe's tile
        customerAv.getActionManager().getMemory().observe(customerAv.getCurrentTile().getCoords());
        baristaAv.getActionManager().getMemory().observe(baristaAv.getCurrentTile().getCoords());

        Tile cafeTile = emptyTileNear(map, customerAv.getCurrentTile());
        Cafe cafe = new Cafe();
        map.placeBuilding(cafe, cafeTile.col, cafeTile.row);
        cafe.getInv().add(new Utopiberry(), 20);

        barista.setProfession(ProfessionRegistry.get("Barista"));
        barista.unassignBuilding();
        barista.assignBuilding(cafe);
        assertSame(cafe, barista.getAssignedBuilding());

        for (ColonistAvatar av : List.of(customerAv, baristaAv)) {
            // They know the cafe's tile (their memory map grows to include it), so they can look around from it
            av.getActionManager().getMemoryMap().observe(cafeTile, 0);
            av.getCurrentTile().colonistExit(av);
            cafeTile.colonistEnter(av);
            av.setCurrentTile(cafeTile);
            av.getColonist().modEnergy(1000); // wide awake: no one heads home to bed
        }
        customer.modHunger(40 - customer.getHunger()); // HUNGRY: orders when in a restaurant, off duty
        customer.setSchedule(WorkSchedule.none());     // a day off
        barista.modHunger(-barista.getHunger());

        int lowestBerries = 20;
        int lowestHunger = 100;
        StringBuilder trace = new StringBuilder();
        String last = "";
        for (int t = 1; t <= TICKS; t++) {
            GameTime time = new GameTime(t % 60, 15 + t / 60, 3, 3, 20_000 + t); // barista on shift
            for (ColonistAvatar av : List.of(customerAv, baristaAv)) {
                av.getStatus().update(time);
                av.tick(time);
            }
            lowestBerries = Math.min(lowestBerries, berries(cafe));
            lowestHunger = Math.min(lowestHunger, customer.getHunger());
            String line = "orders " + cafe.getOrders() + " | C " + customerAv.getActionManager().getQueue().print()
                    + " @" + customerAv.getCurrentTile() + " | B " + baristaAv.getActionManager().getQueue().print()
                    + " " + barista.getStatus();
            if (!line.equals(last)) trace.append("\n").append(t).append(": ").append(line);
            last = line;
        }

        assertTrue(lowestBerries <= 16, "a muffin's 4 berries were never used (lowest " + lowestBerries + ")");
        assertTrue(lowestHunger < 15, "the customer never ate (lowest hunger " + lowestHunger + ")" + trace);

        // A muffin costs 10: 20% player, 40% the barista, 40% farming
        assertEquals(90, customer.getWallet().getBalance());
        assertEquals(104, barista.getWallet().getBalance());
        assertEquals(4, game.getColony().getTreasury().getBudget(Industry.FARMING));
        assertEquals(1002, game.getColony().getTreasury().getPlayerPool());
    }

    @Test
    void customerOnlyOrdersWhatTheyCanAfford() {
        Game game = new Game();
        Colonist customer = game.getMap().getAvatars().get(0).getColonist();
        Cafe cafe = new Cafe();
        cafe.getInv().add(new Utopiberry(), 20);
        assertInstanceOf(Muffin.class, cafe.chooseFor(customer), "most filling, and affordable");
        customer.getWallet().trySpend(93, "test"); // 7 left: a smoothie (5) but not a muffin (10)
        assertInstanceOf(Smoothie.class, cafe.chooseFor(customer));
        customer.getWallet().trySpend(3, "test"); // 4 left
        assertNull(cafe.chooseFor(customer));
        assertInstanceOf(Muffin.class, cafe.chooseFor(customer, true), "staff meals are free");
    }

    @Test
    void hungryBaristaWithNoCustomersMakesThemselvesAMeal() {
        Game game = new Game();
        GameMap map = game.getMap();
        ColonistAvatar baristaAv = map.getAvatars().get(1);
        Colonist barista = baristaAv.getColonist();
        baristaAv.getActionManager().getMemory().observe(baristaAv.getCurrentTile().getCoords());

        Tile cafeTile = emptyTileNear(map, baristaAv.getCurrentTile());
        Cafe cafe = new Cafe();
        map.placeBuilding(cafe, cafeTile.col, cafeTile.row);
        cafe.getInv().add(new Utopiberry(), 20);
        barista.setProfession(ProfessionRegistry.get("Barista"));
        barista.unassignBuilding();
        barista.assignBuilding(cafe);

        baristaAv.getActionManager().getMemoryMap().observe(cafeTile, 0);
        baristaAv.getCurrentTile().colonistExit(baristaAv);
        cafeTile.colonistEnter(baristaAv);
        baristaAv.setCurrentTile(cafeTile);
        barista.modEnergy(1000);
        barista.modHunger(40 - barista.getHunger()); // HUNGRY, on shift, nobody to serve

        int lowestBerries = 20;
        int lowestHunger = 100;
        for (int t = 1; t <= 60; t++) {
            GameTime time = new GameTime(t % 60, 15 + t / 60, 3, 3, 30_000 + t);
            baristaAv.getStatus().update(time);
            baristaAv.tick(time);
            lowestBerries = Math.min(lowestBerries, berries(cafe));
            lowestHunger = Math.min(lowestHunger, barista.getHunger());
        }
        assertEquals(16, lowestBerries, "one muffin's worth of berries used");
        assertTrue(lowestHunger < 15, "the barista never ate (lowest hunger " + lowestHunger + ")");
    }

    private static int berries(Restaurant r) {
        return r.getInv().getByClass(Utopiberry.class).stream().mapToInt(s -> s.getQuantity()).sum();
    }

    private static Tile emptyTileNear(GameMap map, Tile start) {
        for (int r = 1; r <= 3; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    Tile tile = map.getTile(start.col + dx, start.row + dy);
                    if (tile != null && tile.isEmpty()) return tile;
                }
            }
        }
        throw new IllegalStateException("no empty tile near the customer");
    }
}
