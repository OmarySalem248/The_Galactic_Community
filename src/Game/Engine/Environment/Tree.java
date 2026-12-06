package Game.Engine.Environment;

import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Inventory.Items.Resources.Wood;

import java.util.List;

/**
 * A cuttable tree. Each tree class sets its own health, wood per chop and regrowth time.
 * Every chop that lands gives wood; health decides how long the tree lasts (it can take a
 * woodcutter several days). When felled the tile gets a {@link GrowingTree} of the same class,
 * which becomes a new tree once grown.
 */
public abstract class Tree extends EnviroObject {

    private final int woodPerChop;
    private final long growthTicks;

    protected Tree(String name, int maxHealth, int woodPerChop, long growthTicks) {
        super(name, EnviroType.TREE, maxHealth);
        this.woodPerChop = woodPerChop;
        this.growthTicks = growthTicks;
    }

    /** The wood one chop gives. */
    @Override
    public List<ItemStack> getYield() {
        return List.of(new ItemStack(new Wood(), woodPerChop));
    }

    /** Ticks (minutes) a felled tree of this class takes to grow back. */
    public long getGrowthTicks() { return growthTicks; }

    /** A fresh, full-grown tree of the same class. */
    public abstract Tree regrow();

    /** The regrowth stage left on the tile when this tree is felled. */
    public GrowingTree createSapling() {
        return new GrowingTree(this);
    }
}
