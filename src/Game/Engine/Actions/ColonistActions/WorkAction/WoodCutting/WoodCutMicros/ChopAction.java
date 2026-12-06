package Game.Engine.Actions.ColonistActions.WorkAction.WoodCutting.WoodCutMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Event.EnviroDamageEvent;
import Game.Engine.Event.GameEvent;
import Game.Engine.Event.GameEventType;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.EnviroSnapshot;
import Game.Engine.Map.Tiles.Tile;

/**
 * Chop the remembered tree, one chop per tick. Every chop that lands puts its wood into
 * {@code wood}, the woodcutter's delivery (carried in the colonist's inventory).
 * Stops when the load is full enough to take back, the tree falls or turns out to be gone,
 * or the shift is over.
 * The chop goes through the event bus (the colonist never touches the real map).
 */
public class ChopAction extends MicroAction {

    private final EnviroSnapshot tree;
    private final Delivery wood;
    private final int loadSize;
    private boolean felled = false;

    /** @param loadSize stop chopping once more than this many pieces are being carried */
    public ChopAction(ActionManager colonist, EnviroSnapshot tree, Delivery wood, int loadSize) {
        super("Cutting " + tree.name(), colonist);
        this.tree = tree;
        this.wood = wood;
        this.loadSize = loadSize;
    }

    public boolean wasFelled() { return felled; }

    @Override
    public boolean execute() {
        Tile here = colonistam.getCurrentTile();
        // Must be standing next to it
        if (here == null || Math.max(Math.abs(here.col - tree.coords().x()), Math.abs(here.row - tree.coords().y())) > 1) {
            return true;
        }
        if (!colonistam.status().getshouldWork()) return true; // shift over: take what's in hand back

        EnviroDamageEvent hit = new EnviroDamageEvent(tree.coords(), tree.id(), Math.max(1, colonist.getProductivity()));
        colonistam.getEventBus().fire(new GameEvent<>(GameEventType.ENVIRO_DAMAGE, hit));
        colonist.modEnergy(-1);

        for (ItemStack s : hit.result().yield) wood.addItems(s.getItem(), s.getQuantity());
        if (hit.result().felled) {
            felled = true;
            return true;
        }
        return hit.result().gone || wood.count() > loadSize;
    }
}
