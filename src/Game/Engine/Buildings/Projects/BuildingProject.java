package Game.Engine.Buildings.Projects;

import Game.Engine.Buildings.Building;
import Game.Engine.Colonist.Colonist;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.Item;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.Tile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BuildingProject {
    /** Work ticks needed per unit of material weight. */
    private static final float WORK_PER_WEIGHT = 0.5f;

    private final String name;
    private final int requiredWork;

    /** Materials delivered so far; the project is stocked once this covers requiredResources. */
    private final Inventory partition;

    private int priority;

    /** Totals needed to build. Never mutated: shared with the building's own recipe. */
    private final Inventory requiredResources;
    private boolean completed;

    private Progress progress;
    private final Building resultingBuilding;
    private final int maxBuilders;

    private int workProg;
    private final List<Colonist> builders = new ArrayList<>();

    /** Material classes a builder is currently out fetching, so two builders don't fetch the same thing. */
    private final Set<Class<? extends Item>> claimed = new HashSet<>();

    private final Tile target;

    public BuildingProject(String name, Building resultingBuilding, Tile target) {
        this.name = name;
        this.requiredResources = resultingBuilding.getNeededResources();
        this.progress = Progress.COLLECTING;
        this.completed = false;
        this.partition = new Inventory(resultingBuilding.getNeededResourcesWeight());
        this.resultingBuilding = resultingBuilding;
        this.maxBuilders = Math.max(1, (int) (resultingBuilding.getNeededResourcesWeight() / 50));
        this.requiredWork = Math.max(60, (int) (resultingBuilding.getNeededResourcesWeight() * WORK_PER_WEIGHT));
        this.target = target;
        this.workProg = 0;
    }

    public void setPriority(int priority) { this.priority = priority; }
    public int getPriority() { return priority; }

    public String getName() { return name; }
    public Progress getProgress() { return progress; }
    public boolean isCompleted() { return completed; }
    public Building getResultingBuilding() { return resultingBuilding; }
    public Inventory getPartition() { return partition; }
    public Tile getTargetTile() { return target; }
    public Inventory getReqRes() { return requiredResources; }
    public List<Colonist> getBuilders() { return builders; }

    public synchronized boolean addBuilder(Colonist colonist) {
        if (builders.contains(colonist)) return true;
        if (builders.size() < maxBuilders) {
            builders.add(colonist);
            return true;
        }
        return false;
    }

    public synchronized boolean hasBuilderVacancy() {
        return builders.size() < maxBuilders;
    }

    public synchronized void removeBuilder(Colonist colonist) {
        builders.remove(colonist);
    }

    /** One tick of building work. Returns true once the work is finished. */
    public synchronized boolean doWork() {
        if (workProg < requiredWork) workProg++;
        return workProg >= requiredWork;
    }

    /** Work done, as a percentage. */
    public synchronized int getWorkProgress() {
        return (int) (100L * workProg / requiredWork);
    }

    public void setProgress(Progress progress) {
        this.progress = progress;
        if (progress == Progress.DONE) completed = true;
    }

    /** Materials still missing from the partition. */
    public synchronized List<ItemStack> getStillNeeded() {
        List<ItemStack> needed = new ArrayList<>();
        for (ItemStack required : requiredResources.getStacks()) {
            int have = partition.getByClass(required.getItem().getClass()).stream()
                    .mapToInt(ItemStack::getQuantity).sum();
            int deficit = required.getQuantity() - have;
            if (deficit > 0) {
                needed.add(new ItemStack(required.getItem(), deficit));
            }
        }
        return needed;
    }

    /**
     * Claim the next still-needed material nobody else is fetching.
     * Returns the stack to fetch (item and deficit), or null if there's nothing left to claim.
     * Call {@link #releaseMaterial} once the fetch is over, whether it worked or not.
     */
    public synchronized ItemStack claimNextMaterial() {
        for (ItemStack stack : getStillNeeded()) {
            Class<? extends Item> c = stack.getItem().getClass();
            if (claimed.add(c)) return stack;
        }
        return null;
    }

    /** Claim a specific material class. Returns its deficit, or null if not needed or already claimed. */
    public synchronized ItemStack claimMaterial(Class<? extends Item> itemClass) {
        for (ItemStack stack : getStillNeeded()) {
            if (stack.getItem().getClass() == itemClass && claimed.add(itemClass)) return stack;
        }
        return null;
    }

    public synchronized void releaseMaterial(Class<? extends Item> itemClass) {
        claimed.remove(itemClass);
    }

    /** True if some still-needed material isn't being fetched by anyone yet. */
    public synchronized boolean hasUnclaimedMaterial() {
        for (ItemStack stack : getStillNeeded()) {
            if (!claimed.contains(stack.getItem().getClass())) return true;
        }
        return false;
    }

    public synchronized boolean isFullyStocked() {
        return getStillNeeded().isEmpty();
    }
}
