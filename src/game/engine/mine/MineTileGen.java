package game.engine.mine;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.resources.*;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Makes a mine tile's drops from its coordinates, as the MineMap is made.
 * Every tile holds 1000 items. The tile rolls once (0 to 1) against its level's table:
 * landing on an ore or gem gives 250 of it plus 750 stone; landing in the remainder gives 1000 stone.
 */
public class MineTileGen {

    public static final int ITEMS_PER_TILE = 1000;
    public static final int ORE_PER_TILE = 250;
    /** Levels 1 to this use the shallow table, deeper levels the deep one. */
    public static final int LAST_SHALLOW_LEVEL = 25;

    private record Chance(double upTo, Supplier<Item> item) {}

    /** Levels 1-25, in roll order: 30% copper, 25% iron, 15% gold, rest stone. */
    private static final List<Chance> SHALLOW = List.of(
            new Chance(0.30, CopperOre::new),
            new Chance(0.55, IronOre::new),
            new Chance(0.70, GoldOre::new));

    /** Levels 26-50, in roll order: 20% diamond, 10% ruby, 15% gold, 15% iron, rest stone. */
    private static final List<Chance> DEEP = List.of(
            new Chance(0.20, Diamond::new),
            new Chance(0.30, Ruby::new),
            new Chance(0.45, GoldOre::new),
            new Chance(0.60, IronOre::new));

    private final long seed;

    public MineTileGen(long seed) {
        this.seed = seed;
    }

    /** z is 0-based; level = z + 1. */
    public static int level(int z) {
        return z + 1;
    }

    public List<ItemStack> generate(int x, int y, int z) {
        Random rand = new Random(seed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L));
        Item ore = pick(level(z), rand.nextDouble());
        if (ore == null) return List.of(new ItemStack(new Stone(), ITEMS_PER_TILE));
        return List.of(new ItemStack(ore, ORE_PER_TILE),
                       new ItemStack(new Stone(), ITEMS_PER_TILE - ORE_PER_TILE));
    }

    /** The ore or gem the roll lands on, or null for the stone remainder. */
    static Item pick(int level, double roll) {
        for (Chance c : level <= LAST_SHALLOW_LEVEL ? SHALLOW : DEEP) {
            if (roll < c.upTo()) return c.item().get();
        }
        return null;
    }
}
