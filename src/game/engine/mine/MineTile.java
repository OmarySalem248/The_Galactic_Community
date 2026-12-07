package game.engine.mine;

import game.engine.inventory.items.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Solid rock in the MineMap. Holds its own health and drops (made by MineTileGen).
 * Several miners can hit the same tile from parallel tick groups: damage and taking items are
 * synchronized, so every item comes out exactly once and exactly one hit breaks the tile.
 * Items come out bit by bit as miners work it (see MineAction); the breaker gets whatever is left.
 */
public class MineTile extends MineBase {

    /** Damage a basic miner does per tick (skills and tools are a future feature). */
    public static final int BASIC_MINER_DAMAGE = 1;
    /**
     * One hit per item: a basic miner takes one item with every hit, so the last item comes out
     * with the hit that breaks the tile (1000 ticks, about 1.7 shifts, for one basic miner).
     */
    public static final int MAX_HEALTH = MineTileGen.ITEMS_PER_TILE * BASIC_MINER_DAMAGE;

    public enum Outcome { MISSED, HIT, BROKEN }

    private final int maxHealth;
    private volatile int health;
    private boolean broken = false;
    private final List<ItemStack> drops;

    public MineTile(MineCoords coords, List<ItemStack> drops) {
        this(coords, drops, MAX_HEALTH);
    }

    public MineTile(MineCoords coords, List<ItemStack> drops, int maxHealth) {
        super(coords);
        this.drops = new ArrayList<>(drops);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    @Override
    public boolean isCave() { return false; }

    public synchronized Outcome damage(int amount) {
        if (broken || amount <= 0) return Outcome.MISSED;
        health = Math.max(0, health - amount);
        if (health == 0) {
            broken = true;
            return Outcome.BROKEN;
        }
        return Outcome.HIT;
    }

    /**
     * Take up to {@code count} items off the tile's stack, picked at random from what's left
     * (so ore and stone come out mixed). Returns them grouped into stacks.
     */
    public synchronized List<ItemStack> takeDrops(int count) {
        List<ItemStack> taken = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int left = 0;
            for (ItemStack s : drops) left += s.getQuantity();
            if (left == 0) break;
            int pick = ThreadLocalRandom.current().nextInt(left);
            for (ItemStack s : drops) {
                if (pick < s.getQuantity()) {
                    s.remove(1);
                    addTo(taken, s);
                    break;
                }
                pick -= s.getQuantity();
            }
        }
        drops.removeIf(ItemStack::isEmpty);
        return taken;
    }

    private static void addTo(List<ItemStack> list, ItemStack from) {
        for (ItemStack t : list) {
            if (t.getItem().getClass() == from.getItem().getClass()) { t.add(1); return; }
        }
        list.add(new ItemStack(from.getItem(), 1));
    }

    /** Take everything left off the tile's stack (the miner who breaks it gets the rest). */
    public synchronized List<ItemStack> takeDrops() {
        List<ItemStack> taken = new ArrayList<>();
        for (ItemStack s : drops) if (!s.isEmpty()) taken.add(new ItemStack(s.getItem(), s.getQuantity()));
        drops.clear();
        return taken;
    }

    public int getHealth()    { return health; }
    public int getMaxHealth() { return maxHealth; }

    public synchronized List<ItemStack> getDrops() {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack s : drops) copy.add(new ItemStack(s.getItem(), s.getQuantity()));
        return copy;
    }
}
