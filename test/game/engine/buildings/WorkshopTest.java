package game.engine.buildings;

import game.engine.Game;
import game.engine.buildings.misc.Storage;
import game.engine.buildings.projects.BuildingProject;
import game.engine.buildings.workplaces.CraftsArea;
import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.workplaces.Factory;
import game.engine.colonist.Colonist;
import game.engine.colonist.ColonistAvatar;
import game.engine.colonist.career.WorkSchedule;
import game.engine.colonist.career.profession.ProfessionRegistry;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.Recipe;
import game.engine.crafting.RecipeBook;
import game.engine.economy.Industry;
import game.engine.engineering.Discipline;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.furniture.WoodenChair;
import game.engine.inventory.items.ingots.IronIngot;
import game.engine.inventory.items.resources.IronOre;
import game.engine.inventory.items.resources.Stone;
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
        assertEquals(Industry.ENGINEERING, ProfessionRegistry.get("Engineer").getIndustry());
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
    void engineerAtTheHubTakesASmeltOrderAndMakesOneIngotIn30Ticks() {
        Game game = new Game();
        GameMap map = game.getMap();
        EngineeringHub hub = colonyHub(game);
        ColonistAvatar av = map.getAvatars().get(0);
        Colonist engineer = av.getColonist();
        engineer.setProfession(ProfessionRegistry.get("Engineer"));
        engineer.unassignBuilding();
        engineer.assignBuilding(hub);
        engineer.setSchedule(WorkSchedule.everyDay(0, 24));
        moveTo(av, hub.getCoords().getFirst());
        engineer.modEnergy(1000);

        Tile tile = emptyTileNear(map, hub.getCoords().getFirst());
        Factory factory = new Factory();
        map.placeBuilding(factory, tile.col, tile.row);
        av.getActionManager().getMemoryMap().observe(tile, 0);
        factory.getInv().add(new IronOre(), 2);
        CraftOrder order = factory.addOrder(recipeFor(IronIngot.class, RecipeBook.FACTORY), 2, game.getEventBus());
        assertEquals(1, hub.getWorkshopTasks(Discipline.SMELT).size(), "the request reached the hub");

        int arrivedAt = -1, firstIngotAt = -1;
        for (int t = 1; t <= 200 && order.isOpen(); t++) {
            GameTime time = new GameTime(t % 60, 10 + t / 60, 3, 3, 40_000 + t);
            av.getStatus().update(time);
            av.tick(time);
            if (arrivedAt < 0 && av.getCurrentTile() == tile) arrivedAt = t;
            if (firstIngotAt < 0 && factory.getInv().hasItem(IronIngot.class, 1)) firstIngotAt = t;
        }
        assertFalse(order.isOpen(), "never finished: " + order + ", " + engineer.getStatus());
        assertTrue(arrivedAt > 0, "never went to the factory");
        int took = firstIngotAt - arrivedAt;
        assertTrue(took >= 30 && took <= 34, "first ingot " + took + " ticks after arriving");
        assertFalse(factory.getInv().hasItem(IronOre.class, 1), "both ores used");
    }

    @Test
    void theColonysEngineersFetchOreFromStorageAndSmeltIt() {
        Game game = new Game();
        GameMap map = game.getMap();
        Storage storage = null;
        for (Building b : game.getColony().getBuildings()) if (b instanceof Storage s) storage = s;
        assertNotNull(storage);
        storage.getInv().add(new IronOre(), 3);

        Tile tile = emptyTileNear(map, storage.getCoords().getFirst());
        Factory factory = new Factory();
        map.placeBuilding(factory, tile.col, tile.row);
        for (ColonistAvatar av : map.getAvatars()) av.getActionManager().getMemoryMap().observe(tile, 0);
        CraftOrder order = factory.addOrder(recipeFor(IronIngot.class, RecipeBook.FACTORY), 3, game.getEventBus());

        for (int t = 0; t < 3 * 1440 && order.isOpen(); t++) game.getClock().tickOnce();
        assertFalse(order.isOpen(), "the engineers never made the ingots: " + order);
        for (int t = 0; t < 240 && !factory.getEngineers().isEmpty(); t++) game.getClock().tickOnce();
        assertTrue(factory.getEngineers().isEmpty(), "the engineer went back to the hub");
        assertTrue(colonyHub(game).getWorkshopTasks(Discipline.SMELT).isEmpty(), "the task is finished");
    }

    @Test
    void oneEngineerSmeltsWhileTheOtherBuilds() {
        Game game = new Game();
        GameMap map = game.getMap();
        EngineeringHub hub = colonyHub(game);
        Storage storage = null;
        for (Building b : game.getColony().getBuildings()) if (b instanceof Storage s) storage = s;
        assertNotNull(storage);
        storage.getInv().add(new IronOre(), 3);
        storage.getInv().add(new Wood(), 100);
        storage.getInv().add(new Stone(), 20);

        Tile factoryTile = emptyTileNear(map, storage.getCoords().getFirst());
        Factory factory = new Factory();
        map.placeBuilding(factory, factoryTile.col, factoryTile.row);
        Tile site = emptyTileNear(map, hub.getCoords().getFirst());
        for (ColonistAvatar av : map.getAvatars()) {
            av.getActionManager().getMemoryMap().observe(factoryTile, 0);
            av.getActionManager().getMemoryMap().observe(site, 0);
        }
        // The order comes first, so with equal skills it's taken first; the other engineer builds
        CraftOrder order = factory.addOrder(recipeFor(IronIngot.class, RecipeBook.FACTORY), 3, game.getEventBus());
        BuildingProject project = new BuildingProject("Crafts Area", new CraftsArea(), site);
        assertTrue(game.getColony().addProject(project, hub));

        // The project moved on (materials delivered or work done) in a tick when someone was at the factory
        boolean overlapped = false;
        int before = projectState(project);
        for (int t = 0; t < 4 * 1440 && (order.isOpen() || !project.isCompleted()); t++) {
            game.getClock().tickOnce();
            int now = projectState(project);
            if (now > before && !factory.getEngineers().isEmpty()) overlapped = true;
            before = now;
        }
        assertFalse(order.isOpen(), "the ingots were never made: " + order);
        assertTrue(project.isCompleted(), "the crafts area was never built: " + project.getProgress());
        assertTrue(overlapped, "nobody worked on the project while someone was at the factory");
    }

    private static int projectState(BuildingProject project) {
        int delivered = project.getPartition().getStacks().stream().mapToInt(ItemStack::getQuantity).sum();
        return delivered + project.getWorkProgress() * 1000;
    }

    public static EngineeringHub colonyHub(Game game) {
        for (Building b : game.getColony().getBuildings()) if (b instanceof EngineeringHub h) return h;
        throw new AssertionError("no engineering hub");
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
