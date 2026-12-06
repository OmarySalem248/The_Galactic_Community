package Game.Engine.Environment;

import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.Coords;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A physical, non-building thing on the map (trees now, rocks later).
 * Occupies a tile the way a building does, and blocks movement and field of view.
 * Health and yield depend on the concrete type.
 */
public abstract class EnviroObject {

    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(0);

    private final int id;
    private final String name;
    private final EnviroType type;
    private final int maxHealth;
    // Several colonists can hit the same object from parallel tick groups: only touch it in damage()
    private volatile int health;
    private boolean depleted = false;
    private Coords coords;

    protected EnviroObject(String name, EnviroType type, int maxHealth) {
        this.id = ID_GENERATOR.incrementAndGet();
        this.name = name;
        this.type = type;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    /** What a single hit did. */
    public enum HitOutcome {
        /** Already depleted (or no damage): nothing happened. */
        MISSED,
        /** Landed, and the object is still standing. */
        HIT,
        /** Landed and brought health to zero. Exactly one caller ever gets this. */
        DEPLETED
    }

    /** Apply damage. Thread-safe: colonists tick in parallel groups and several may work one object. */
    public synchronized HitOutcome damage(int amount) {
        if (depleted || amount <= 0) return HitOutcome.MISSED;
        health = Math.max(0, health - amount);
        if (health == 0) {
            depleted = true;
            return HitOutcome.DEPLETED;
        }
        return HitOutcome.HIT;
    }

    /** What one landed hit gives (e.g. a chop's wood). Fresh stacks each call. */
    public abstract List<ItemStack> getYield();

    public int getId()          { return id; }
    public String getName()     { return name; }
    public EnviroType getType() { return type; }
    public int getHealth()      { return health; }
    public int getMaxHealth()   { return maxHealth; }
    public synchronized boolean isDepleted() { return depleted; }
    public Coords getCoords()   { return coords; }
    public void setCoords(Coords coords) { this.coords = coords; }

    @Override
    public String toString() { return name + " (" + health + "/" + maxHealth + ")"; }
}
