package Game.Engine.Buildings;

import Game.Engine.Colonist.Career.Profession.Woodcutter;
import Game.Engine.Inventory.Items.Resources.Stone;
import Game.Engine.Inventory.Items.Resources.Wood;
import Game.Windows.BuildingPanels.BuildingStatPanel;
import Game.Windows.BuildingPanels.LumberMillPanel;

/**
 * Where woodcutters work. The mill looks after a small patch of forest: woodcutters claim a
 * standing tree, chop it down (ChopAction) and the logs land in the mill's inventory, ready to be
 * hauled to storage. Felled trees regrow one at a time, so a mill can't produce wood endlessly.
 *
 * Regrowth is worked out lazily from the game tick whenever the forest is looked at, so the mill
 * doesn't need to be ticked itself.
 */
public class LumberMill extends Workplace {

    /** Trees the mill's forest can hold. */
    public static final int MAX_TREES = 10;
    /** Ticks (minutes) for one felled tree to grow back. */
    public static final int REGROW_TICKS = 180;
    /** Ticks of chopping to fell one tree. */
    public static final int CHOP_TICKS = 60;
    /** Wood produced by one felled tree. */
    public static final int WOOD_PER_TREE = 4;

    private static final Wood WOOD = new Wood();

    private int trees = MAX_TREES;   // standing trees, including ones being chopped
    private int claimed = 0;         // standing trees a woodcutter is currently chopping
    private int regrowFrom = -1;     // tick the next tree started regrowing, -1 while the forest is full

    public LumberMill() {
        super("LumberMill", 2, Woodcutter.class, 500);
    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 3);
        addNeededRes(new Stone(), 3);
    }

    // -------------------------------------------------------------------------
    // Forest
    // -------------------------------------------------------------------------

    /** Catch the forest up to {@code now}: every REGROW_TICKS since the last regrowth adds a tree. */
    public synchronized void regrow(int now) {
        if (trees >= MAX_TREES) { regrowFrom = -1; return; }
        if (regrowFrom < 0) { regrowFrom = now; return; }
        int grown = (now - regrowFrom) / REGROW_TICKS;
        if (grown <= 0) return;
        trees = Math.min(MAX_TREES, trees + grown);
        regrowFrom = trees >= MAX_TREES ? -1 : regrowFrom + grown * REGROW_TICKS;
    }

    /** Standing trees nobody is chopping yet. */
    public synchronized int getFreeTrees(int now) {
        regrow(now);
        return trees - claimed;
    }

    public synchronized int getTrees() { return trees; }

    /** Ticks until the next tree has grown back, or 0 if the forest is full. */
    public synchronized int ticksUntilRegrow(int now) {
        regrow(now);
        if (regrowFrom < 0) return 0;
        return Math.max(1, REGROW_TICKS - (now - regrowFrom));
    }

    /** Reserve a standing tree for one woodcutter. Returns false if none are free. */
    public synchronized boolean claimTree(int now) {
        if (getFreeTrees(now) <= 0) return false;
        claimed++;
        return true;
    }

    /** Give back a claimed tree without felling it (chopping was interrupted). */
    public synchronized void releaseTree() {
        if (claimed > 0) claimed--;
    }

    /** True if a felled tree's logs would fit in the mill right now. */
    public boolean woodFits() {
        return getInv().canFit(WOOD) >= WOOD_PER_TREE;
    }

    /**
     * Fell a claimed tree: the tree is gone (and starts regrowing) and its logs go into the mill.
     * Returns how much wood was added.
     */
    public synchronized int fellTree(int now) {
        if (claimed <= 0 || trees <= 0) return 0;
        claimed--;
        trees--;
        if (regrowFrom < 0) regrowFrom = now;
        return getInv().add(new Wood(), WOOD_PER_TREE);
    }

    @Override
    public BuildingStatPanel buildPanel() {
        return new LumberMillPanel(this);
    }
}
