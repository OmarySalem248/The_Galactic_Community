package Game.Engine.Actions.ColonistActions.WorkAction.Mining.MineMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Colonist.Memory.MineMemory;
import Game.Engine.Mine.MineCoords;

/**
 * Walk through the mine, one cave tile per tick (same style as MoveAction), using only the
 * caves the miner remembers. The deeper the mine, the longer the walk.
 * Cave tiles never fill back in, so a remembered cave is always walkable.
 */
public class MineMoveAction extends MicroAction {

    private final MineCoords destination;
    private final boolean adjacent;
    private final MineMemory mine;

    /** @param adjacent stop next to {@code destination} (to mine it) instead of on it */
    public MineMoveAction(ActionManager colonist, MineCoords destination, boolean adjacent) {
        super("Walking through the mine", colonist);
        this.destination = destination;
        this.adjacent = adjacent;
        this.mine = colonist.getMemory().getMineMemory();
    }

    @Override
    public boolean execute() {
        MineCoords pos = mine.getPosition();
        if (pos == null) return true;
        MineCoords step = mine.firstStep(pos, destination, adjacent);
        if (step == null || step.equals(pos)) return true; // arrived, or no known way: let the macro decide
        mine.setPosition(step);
        colonist.modEnergy(-1);
        return adjacent ? step.isNextTo(destination) : step.equals(destination);
    }
}
