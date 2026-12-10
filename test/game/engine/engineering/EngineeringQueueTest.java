package game.engine.engineering;

import game.engine.Game;
import game.engine.buildings.workplaces.CraftsArea;
import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.workplaces.Factory;
import game.engine.buildings.workplaces.Workshop;
import game.engine.colonist.Colonist;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.RecipeBook;
import game.engine.map.tiles.Coords;
import org.junit.jupiter.api.Test;

import java.util.List;

import static game.engine.buildings.WorkshopTest.colonyHub;
import static org.junit.jupiter.api.Assertions.*;

public class EngineeringQueueTest {

    private static <T extends Workshop> T at(T workshop, int x, int y) {
        workshop.setCoords(new Coords(x, y));
        return workshop;
    }

    private static EngineeringHub hubAt(int x, int y) {
        EngineeringHub hub = new EngineeringHub();
        hub.setCoords(new Coords(x, y));
        return hub;
    }

    /** The starting colony's engineers (assigned to its hub). */
    private static List<Colonist> engineers(Game game, EngineeringHub hub) {
        return List.copyOf(hub.getColonists());
    }

    @Test
    void aRequestGoesToTheNearestHub() {
        ColonyEngineeringEventQueue queue = new ColonyEngineeringEventQueue();
        EngineeringHub near = hubAt(2, 2), far = hubAt(20, 20);
        queue.hubAdded(far);
        queue.hubAdded(near);
        Factory factory = at(new Factory(), 4, 3);
        queue.submit(new EngineeringRequest(factory, factory.addOrder(RecipeBook.FACTORY.getFirst(), 1)));
        assertEquals(1, near.getWorkshopTasks(Discipline.SMELT).size());
        assertTrue(far.getWorkshopTasks(Discipline.SMELT).isEmpty());
    }

    @Test
    void aRequestWaitsUntilThereIsAHub() {
        ColonyEngineeringEventQueue queue = new ColonyEngineeringEventQueue();
        CraftsArea crafts = at(new CraftsArea(), 4, 3);
        queue.submit(new EngineeringRequest(crafts, crafts.addOrder(RecipeBook.CRAFTS_AREA.getFirst(), 1)));
        assertEquals(1, queue.getPending().size());
        EngineeringHub hub = hubAt(1, 1);
        queue.hubAdded(hub);
        assertTrue(queue.getPending().isEmpty());
        assertEquals(1, hub.getWorkshopTasks(Discipline.CRAFT).size());
    }

    @Test
    void orderingThroughTheBusReachesTheColonysHub() {
        Game game = new Game();
        EngineeringHub hub = colonyHub(game);
        Factory factory = at(new Factory(), 3, 3);
        factory.addOrder(RecipeBook.FACTORY.getFirst(), 2, game.getEventBus());
        assertEquals(1, hub.getWorkshopTasks(Discipline.SMELT).size());
    }

    @Test
    void oneEngineerPerOrder() {
        Game game = new Game();
        EngineeringHub hub = colonyHub(game);
        List<Colonist> engineers = engineers(game, hub);
        assertTrue(engineers.size() >= 2, "the starting colony has two engineers");
        Factory factory = at(new Factory(), 3, 3);
        hub.addWorkshopTask(new EngineeringRequest(factory, factory.addOrder(RecipeBook.FACTORY.getFirst(), 5)));

        EngineeringChoice first = hub.chooseTask(engineers.get(0), false, false, 0);
        assertNotNull(first);
        assertEquals(EngineeringChoice.Kind.WORKSHOP, first.kind());
        assertSame(engineers.get(0), first.task().getClaimedBy());
        assertNull(hub.chooseTask(engineers.get(1), false, false, 0), "the only order is taken");
        assertEquals(List.of(engineers.get(0)), factory.getEngineers());
    }

    @Test
    void aBlockedOrderComesBackAfterItsRetryTime() {
        Game game = new Game();
        EngineeringHub hub = colonyHub(game);
        Colonist c = engineers(game, hub).get(0);
        Factory factory = at(new Factory(), 3, 3);
        hub.addWorkshopTask(new EngineeringRequest(factory, factory.addOrder(RecipeBook.FACTORY.getFirst(), 5)));

        WorkshopTask task = hub.chooseTask(c, false, false, 0).task();
        hub.releaseWorkshopTask(task, 500);
        assertNull(task.getClaimedBy());
        assertTrue(factory.getEngineers().isEmpty());
        assertNull(hub.chooseTask(c, false, false, 100), "not before its retry time");
        assertSame(task, hub.chooseTask(c, false, false, 500).task());
    }

    @Test
    void aCancelledOrderLeavesTheQueue() {
        EngineeringHub hub = hubAt(1, 1);
        Factory factory = at(new Factory(), 3, 3);
        CraftOrder order = factory.addOrder(RecipeBook.FACTORY.getFirst(), 5);
        hub.addWorkshopTask(new EngineeringRequest(factory, order));
        order.cancel();
        assertTrue(hub.getWorkshopTasks(Discipline.SMELT).isEmpty());
        assertFalse(hub.hasWork());
    }

    @Test
    void engineersPickWhatTheyAreBestAt() {
        Game game = new Game();
        EngineeringHub hub = colonyHub(game);
        Colonist c = engineers(game, hub).get(0);
        Factory factory = at(new Factory(), 3, 3);
        CraftsArea crafts = at(new CraftsArea(), 5, 3);
        hub.addWorkshopTask(new EngineeringRequest(factory, factory.addOrder(RecipeBook.FACTORY.getFirst(), 5)));
        hub.addWorkshopTask(new EngineeringRequest(crafts, crafts.addOrder(RecipeBook.CRAFTS_AREA.getFirst(), 5)));

        c.getSkills().set(Discipline.CRAFT, 3);
        EngineeringChoice choice = hub.chooseTask(c, false, false, 0);
        assertEquals(Discipline.CRAFT, choice.task().getDiscipline(), "the better skill wins");
        hub.releaseWorkshopTask(choice.task(), 0);

        c.getSkills().set(Discipline.CRAFT, 1);
        assertEquals(Discipline.SMELT, hub.chooseTask(c, false, false, 0).task().getDiscipline(),
                "equal skills, equal waits: the one queued first");
    }
}
