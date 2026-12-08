package game.engine.colonist;

import game.engine.Game;
import game.engine.actions.colonistActions.genericMacroActions.FoodSearchAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.inventory.items.ItemType;
import game.engine.map.GameMap;
import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge case: one colonist outside, getting famished and exhausted at the same time.
 * Finding food must come first: never a walk home queued alongside a food search.
 */
class HungerVsExhaustionTest {

    private static final int TICKS = 300;

    @Test
    void famishedAndExhaustedLooksForFoodBeforeGoingHome() {
        Game game = new Game();
        GameMap map = game.getMap();
        ColonistAvatar avatar = map.getAvatars().getFirst();
        Colonist colonist = avatar.getColonist();
        ActionManager am = avatar.getActionManager();
        assertNotNull(colonist.getDwelling(), "needs a home to be tempted to walk to");
        // Middle of the EXHAUSTED band (100 .. 100 + 2 x age), clear of COLLAPSED (sleeps on the spot regardless)
        int exhaustedEnergy = 100 + colonist.getAge();
        assertTrue(colonist.getAge() >= 10, "needs a wide enough EXHAUSTED band");

        // Look around from the start tile first: the memory map only grows as they observe,
        // so a tile they've never seen would have no memory tile to observe from
        Tile start = avatar.getCurrentTile();
        am.getMemory().observe(start.getCoords());
        // Outside: an empty tile near the start, not part of their house
        avatar.setCurrentTile(emptyTileNear(map, start, colonist));

        // Known start: rested, nearly famished (the default colonist may start tired, a step from bed)
        colonist.modEnergy(1000);
        colonist.modHunger(45 - colonist.getHunger());

        String firstBoth = "";
        boolean sawFoodSearch = false;
        boolean sawFamishedAndExhausted = false;
        for (int t = 1; t <= TICKS; t++) {
            // 23:xx: off duty for every profession, so work stays out of the way
            GameTime time = new GameTime(t % 60, 23, 1, 6, 10_000 + t);
            avatar.getStatus().update(time);

            // Energy plummets (which raises hunger through modEnergy) and is then held in the
            // exhausted band, topped up against what their own walking costs; plus extra hunger
            int energy = colonist.getEnergy();
            colonist.modEnergy(energy > exhaustedEnergy ? -Math.min(25, energy - exhaustedEnergy) : exhaustedEnergy - energy);
            colonist.modHunger(10); // famished within a few ticks, well before they're tired enough to head home

            avatar.tick(time);

            boolean searching = am.getQueue().isQueued(FoodSearchAction.class);
            sawFoodSearch |= searching;
            boolean both = colonist.getHungerLevel() == HungerLevel.FAMISHED
                    && colonist.getTiredness() == Tiredness.EXHAUSTED;
            if (both && !sawFamishedAndExhausted) {
                firstBoth = "tick " + t + ": hunger " + colonist.getHunger() + ", energy " + colonist.getEnergy()
                        + ", food " + colonist.getInventory().hasType(ItemType.FOOD)
                        + ", asleep " + avatar.getStatus().getIsAsleep() + ", home " + avatar.getStatus().getatHome()
                        + ", queue " + am.getQueue().print();
            }
            sawFamishedAndExhausted |= both;
            assertFalse(searching && am.getQueue().isQueued(MoveAction.class),
                    "tick " + t + ": walking home while looking for food");
            assertNotEquals(Tiredness.COLLAPSED, colonist.getTiredness(), "test drove energy too low");
        }

        assertTrue(sawFamishedAndExhausted, "the colonist never got famished and exhausted at once");
        assertTrue(sawFoodSearch, "a famished colonist never went looking for food. First famished+exhausted: " + firstBoth);
    }

    @Test
    void sleepingNeverMakesAColonistFamished() {
        ColonistAvatar avatar = new Game().getMap().getAvatars().getFirst();
        Colonist colonist = avatar.getColonist();
        colonist.modHunger(45 - colonist.getHunger());

        avatar.getActionManager().sleep();
        colonist.modHunger(10);
        assertEquals(50, colonist.getHunger(), "hunger capped at 50 while asleep");
        colonist.modEnergy(-100); // energy spent while asleep feeds hunger too: still capped
        assertEquals(50, colonist.getHunger());
        colonist.modHunger(-5);
        assertEquals(45, colonist.getHunger(), "eating still works while asleep");

        avatar.getActionManager().wake();
        colonist.modHunger(10);
        assertEquals(55, colonist.getHunger(), "no cap once awake");
    }

    private static Tile emptyTileNear(GameMap map, Tile start, Colonist colonist) {
        for (int r = 1; r <= 6; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    Tile tile = map.getTile(start.col + dx, start.row + dy);
                    if (tile != null && tile.isEmpty() && !colonist.getDwelling().getCoords().contains(tile)) return tile;
                }
            }
        }
        throw new IllegalStateException("no empty tile near the colonist");
    }
}
