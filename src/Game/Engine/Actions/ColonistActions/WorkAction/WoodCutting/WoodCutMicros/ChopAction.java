package Game.Engine.Actions.ColonistActions.WorkAction.WoodCutting.WoodCutMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Buildings.LumberMill;
import Game.Engine.Colonist.ActionManager;

/**
 * Chop down one tree the woodcutter has already claimed at the mill, one unit of work per tick.
 * Once felled, the logs go into the mill's inventory. Gives the tree back if the woodcutter
 * wanders off, or if the mill has filled up and the logs would have nowhere to go.
 */
public class ChopAction extends MicroAction {
    private final LumberMill mill;
    private int progress = 0;
    private boolean finished = false;

    public ChopAction(ActionManager colonist, LumberMill mill) {
        super("Chopping tree", colonist);
        this.mill = mill;
    }

    @Override
    public boolean execute() {
        if (finished) return true;
        if (colonistam.getCurrentTile().getBuilding() != mill) return giveBack();

        colonist.modEnergy(-1);
        progress++;
        setName("Chopping tree (" + (progress * 100 / LumberMill.CHOP_TICKS) + "%)");
        if (progress < LumberMill.CHOP_TICKS) return false;

        // Tree's down — but if the mill is full, leave it standing until the wood's been hauled off
        if (!mill.woodFits()) return giveBack();
        int now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
        mill.fellTree(now);
        finished = true;
        return true;
    }

    /** Release the claimed tree if this chop is being abandoned. Safe to call more than once. */
    public void cancel() {
        if (!finished) giveBack();
    }

    private boolean giveBack() {
        if (!finished) {
            mill.releaseTree();
            finished = true;
        }
        return true;
    }
}
