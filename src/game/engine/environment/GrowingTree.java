package game.engine.environment;

import game.engine.inventory.items.ItemStack;
import game.engine.time.GameTime;
import game.engine.time.Tickable;

import java.util.List;

/**
 * Regrowth stage left where a tree was felled. Not cuttable, but still blocks movement and view.
 * Scheduled on the clock for its tree class's growth time; when that fires, the map swaps it
 * back for a full-grown tree of the same class.
 */
public class GrowingTree extends EnviroObject implements Tickable {

    private final Tree felled;
    private Runnable onGrown;

    public GrowingTree(Tree felled) {
        super("Young " + felled.getName(), EnviroType.GROWING_TREE, 1);
        this.felled = felled;
    }

    /** Set by the map: what to do when growth finishes (replace this with a mature tree). */
    public void setOnGrown(Runnable onGrown) { this.onGrown = onGrown; }

    public long getGrowthTicks() { return felled.getGrowthTicks(); }

    /** A new full-grown tree of the class that was felled here. */
    public Tree grow() { return felled.regrow(); }

    /** Clock callback, runs once after the growth time. */
    @Override
    public long tick(GameTime time) {
        if (onGrown != null) onGrown.run();
        return -1; // one-shot
    }

    @Override
    public List<ItemStack> getYield() { return List.of(); }
}
