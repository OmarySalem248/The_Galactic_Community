package Game.Engine.Buildings.Projects;

import Game.Engine.Buildings.Building;
import Game.Engine.Colonist.Colonist;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.Item;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.Tile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A building waiting to be built.
 *
 * Lifecycle (held on an EngineeringHub):
 *   COLLECTING  builders haul the required materials from storage into the project's partition at the hub
 *   RECRUITING  fully stocked, waiting for a builder to sign up
 *   BUILDING    assigned builders go to the target tile and put work in until it's done
 *   DONE        the resulting building is placed on the map
 *
 * Builders tick on parallel threads, so everything that changes shared state is synchronized.
 */
public class BuildingProject {
    /** Minimum construction time in ticks (minutes) for one builder. */
    private static final int MIN_WORK = 300;
    /** Work ticks per unit of material weight. */
    private static final int WORK_PER_WEIGHT = 20;

    private final String name;
    private final int requiredWork;
    private final Inventory partition;     // materials delivered so far (lives at the hub)
    private final Inventory requiredResources; // total materials needed — never mutated
    private final Building resultingBuilding;
    private final int maxBuilders;
    private final Tile target;

    private final Map<Class<? extends Item>, Integer> inTransit = new HashMap<>();
    private final List<Colonist> builders = new ArrayList<>();

    private int priority;
    private Progress progress;
    private int workProg;

    public BuildingProject(String name, Building resultingBuilding, Tile target) {
        this.name = name;
        this.resultingBuilding = resultingBuilding;
        this.target = target;
        // Copy so delivering materials never changes the prototype building's cost
        this.requiredResources = new Inventory(Float.MAX_VALUE);
        for (ItemStack s : resultingBuilding.getNeededResources().getStacks()) {
            requiredResources.add(s.getItem(), s.getQuantity());
        }
        float weight = requiredResources.getCurrentWeight();
        this.partition = new Inventory(weight);
        this.maxBuilders = Math.max(1, (int) (weight / 50));
        this.requiredWork = Math.max(MIN_WORK, (int) (weight * WORK_PER_WEIGHT));
        this.progress = Progress.COLLECTING;
        this.workProg = 0;
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------
    public String getName()                 { return name; }
    public synchronized Progress getProgress() { return progress; }
    public synchronized boolean isCompleted()  { return progress == Progress.DONE; }
    public Inventory getPartition()         { return partition; }
    public Inventory getReqRes()            { return requiredResources; }
    public Building getResultingBuilding()  { return resultingBuilding; }
    public Tile getTargetTile()             { return target; }
    public int getPriority()                { return priority; }
    public void setPriority(int priority)   { this.priority = priority; }
    public int getMaxBuilders()             { return maxBuilders; }
    public synchronized List<Colonist> getBuilders() { return new ArrayList<>(builders); }

    public synchronized void setProgress(Progress progress) { this.progress = progress; }

    /** Construction progress as a percentage. */
    public synchronized int getWorkProgress() {
        return Math.min(100, workProg * 100 / requiredWork);
    }

    // -------------------------------------------------------------------------
    // Builders
    // -------------------------------------------------------------------------
    public synchronized boolean addBuilder(Colonist colonist) {
        if (builders.contains(colonist)) return true;
        if (builders.size() >= maxBuilders) return false;
        builders.add(colonist);
        return true;
    }

    public synchronized void removeBuilder(Colonist colonist) {
        builders.remove(colonist);
    }

    public synchronized boolean hasBuilder(Colonist colonist) {
        return builders.contains(colonist);
    }

    public synchronized boolean hasBuilderSlot() {
        return builders.size() < maxBuilders;
    }

    // -------------------------------------------------------------------------
    // Materials
    // -------------------------------------------------------------------------

    /** Materials not yet delivered and not already on their way with another builder. */
    public synchronized List<ItemStack> getStillNeeded() {
        List<ItemStack> needed = new ArrayList<>();
        for (ItemStack required : requiredResources.getStacks()) {
            Class<? extends Item> cls = required.getItem().getClass();
            int deficit = required.getQuantity() - delivered(cls) - inTransit.getOrDefault(cls, 0);
            if (deficit > 0) needed.add(new ItemStack(required.getItem(), deficit));
        }
        return needed;
    }

    /**
     * Reserve up to {@code max} of a still-needed material for one hauling trip,
     * so two builders don't fetch the same wood. Returns how many were reserved (0 = none needed).
     */
    public synchronized int claimMaterial(Class<? extends Item> itemClass, int max) {
        for (ItemStack s : getStillNeeded()) {
            if (s.getItem().getClass() == itemClass) {
                int amount = Math.min(max, s.getQuantity());
                if (amount <= 0) return 0;
                inTransit.merge(itemClass, amount, Integer::sum);
                return amount;
            }
        }
        return 0;
    }

    /** End a hauling trip's reservation — whatever was delivered is already in the partition. */
    public synchronized void releaseClaim(Class<? extends Item> itemClass, int amount) {
        int left = inTransit.getOrDefault(itemClass, 0) - amount;
        if (left > 0) inTransit.put(itemClass, left);
        else inTransit.remove(itemClass);
    }

    /** All materials delivered to the hub. */
    public synchronized boolean isFullyStocked() {
        for (ItemStack required : requiredResources.getStacks()) {
            if (delivered(required.getItem().getClass()) < required.getQuantity()) return false;
        }
        return true;
    }

    private int delivered(Class<? extends Item> cls) {
        return partition.getByClass(cls).stream().mapToInt(ItemStack::getQuantity).sum();
    }

    // -------------------------------------------------------------------------
    // Construction
    // -------------------------------------------------------------------------

    /**
     * Put {@code amount} work into the project.
     * Returns true only for the call that finishes it, so exactly one builder completes the project.
     */
    public synchronized boolean doWork(int amount) {
        if (progress != Progress.BUILDING) return false;
        workProg += Math.max(1, amount);
        if (workProg >= requiredWork) {
            workProg = requiredWork;
            progress = Progress.DONE;
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return name + " [" + progress + "]";
    }
}
