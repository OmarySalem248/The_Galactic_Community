package game.engine.buildings;

import game.engine.Game;
import game.engine.buildings.misc.Storage;
import game.engine.buildings.workplaces.CraftsArea;
import game.engine.buildings.workplaces.Factory;
import game.engine.colonist.Colonist;
import game.engine.colonist.ColonistAvatar;
import game.engine.colonist.career.WorkSchedule;
import game.engine.colonist.career.profession.ProfessionRegistry;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.Recipe;
import game.engine.crafting.RecipeBook;
import game.engine.economy.Industry;
import game.engine.inventory.items.furniture.WoodenChair;
import game.engine.inventory.items.ingots.IronIngot;
import game.engine.inventory.items.resources.IronOre;
import game.engine.inventory.items.resources.Wood;
import game.engine.map.GameMap;
import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WorkshopTest {

    private static Recipe recipeFor(Class<?> output, java.util.List<Recipe> book) {
        for (Recipe r : book) if (r.outputClass() == output) return r;
        throw new AssertionError("no recipe for " + output.getSimpleName());
    }

    @Test
    void recipesMatchTheAgreedValues() {
        Recipe iron = recipeFor(IronIngot.class, RecipeBook.FACTORY);
        assertEquals(1, iron.inputs().get(IronOre.class));
        assertEquals(30, new Factory().craftTicks(iron));
        Recipe chair = recipeFor(WoodenChair.class, RecipeBook.CRAFTS_AREA);
        assertEquals(10, chair.inputs().get(Wood.class));
        assertEquals(60, new CraftsArea().craftTicks(chair));
        assertEquals(Industry.MANUFACTURING, ProfessionRegistry.get("Smelter").getIndustry());
        assertEquals(Industry.MANUFACTURING, ProfessionRegistry.get("Craftsman").getIndustry());
    }

    @Test
    void ordersOnlyForThisWorkshopsRecipesAndCancellable() {
        Factory factory = new Factory();
        assertNull(factory.addOrder(RecipeBook.CRAFTS_AREA.getFirst(), 3), "a factory doesn't make furniture");
        assertNull(factory.addOrder(RecipeBook.FACTORY.getFirst(), 0));
        CraftOrder order = factory.addOrder(RecipeBook.FACTORY.getFirst(), 3);
        assertEquals(1, factory.getOrders().size());
        order.cancel();
        assertTrue(factory.getOrders().isEmpty());
    }

    @Test
    void takingInputsNeedsAllOfThem() {
        CraftsArea crafts = new CraftsArea();
        Recipe chair = recipeFor(WoodenChair.class, RecipeBook.CRAFTS_AREA);
        crafts.getInv().add(new Wood(), 9);
        assertFalse(crafts.takeInputsFor(chair));
        crafts.getInv().add(new Wood(), 6);
        assertTrue(crafts.takeInputsFor(chair));
        assertEquals(5, crafts.getInv().getByClass(Wood.class).getFirst().getQuantity());
    }

    @Test
    void smelterTurnsOneOreIntoOneIngotIn30Ticks() {
        Game game = new Game();
        GameMap map = game.getMap();
        ColonistAvatar av = map.getAvatars().get(0);
        Colonist smelter = av.getColonist();
        Tile tile = emptyTileNear(map, av.getCurrentTile());
        Factory factory = new Factory();
        map.placeBuilding(factory, tile.col, tile.row);
        factory.getInv().add(new IronOre(), 2);

        smelter.setProfession(ProfessionRegistry.get("Smelter"));
        smelter.unassignBuilding();
        smelter.assignBuilding(factory);
        smelter.setSchedule(WorkSchedule.everyDay(0, 24));
        moveTo(av, tile);
        smelter.modEnergy(1000);

        CraftOrder order = factory.addOrder(recipeFor(IronIngot.class, RecipeBook.FACTORY), 2);
        int firstIngotAt = -1;
        for (int t = 1; t <= 100 && order.isOpen(); t++) {
            GameTime time = new GameTime(t % 60, 10 + t / 60, 3, 3, 40_000 + t);
            av.getStatus().update(time);
            av.tick(time);
            if (firstIngotAt < 0 && factory.getInv().hasItem(IronIngot.class, 1)) firstIngotAt = t;
        }
        assertFalse(order.isOpen(), "never finished: " + order);
        assertTrue(firstIngotAt >= 30 && firstIngotAt <= 33, "first ingot at tick " + firstIngotAt);
        assertFalse(factory.getInv().hasItem(IronOre.class, 1), "both ores used");
    }

    @Test
    void smelterFetchesOreFromStorage() {
        Game game = new Game();
        GameMap map = game.getMap();
        Storage storage = null;
        for (Building b : game.getColony().getBuildings()) if (b instanceof Storage s) storage = s;
        assertNotNull(storage);
        storage.getInv().add(new IronOre(), 3);

        ColonistAvatar av = map.getAvatars().get(0);
        Colonist smelter = av.getColonist();
        Tile tile = emptyTileNear(map, storage.getCoords().getFirst());
        Factory factory = new Factory();
        map.placeBuilding(factory, tile.col, tile.row);
        av.getActionManager().getMemoryMap().observe(tile, 0);
        smelter.setProfession(ProfessionRegistry.get("Smelter"));
        smelter.unassignBuilding();
        smelter.assignBuilding(factory);
        smelter.setSchedule(WorkSchedule.everyDay(6, 22));
        CraftOrder order = factory.addOrder(recipeFor(IronIngot.class, RecipeBook.FACTORY), 3);

        for (int t = 0; t < 3 * 1440 && order.isOpen(); t++) game.getClock().tickOnce();
        assertFalse(order.isOpen(), "the smelter never made the ingots: " + order + ", " + smelter.getStatus());
    }

    public static void moveTo(ColonistAvatar av, Tile tile) {
        av.getActionManager().getMemoryMap().observe(tile, 0);
        av.getCurrentTile().colonistExit(av);
        tile.colonistEnter(av);
        av.setCurrentTile(tile);
    }

    public static Tile emptyTileNear(GameMap map, Tile start) {
        for (int r = 1; r <= 4; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    Tile tile = map.getTile(start.col + dx, start.row + dy);
                    if (tile != null && tile.isEmpty()) return tile;
                }
            }
        }
        throw new IllegalStateException("no empty tile near " + start);
    }
}
