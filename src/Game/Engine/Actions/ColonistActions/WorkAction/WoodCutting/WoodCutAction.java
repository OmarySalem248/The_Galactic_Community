package Game.Engine.Actions.ColonistActions.WorkAction.WoodCutting;

import Game.Engine.Actions.ColonistActions.GenericMacroActions.StoreAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.ColonistActions.WorkAction.WoodCutting.WoodCutMicros.ChopAction;
import Game.Engine.Actions.ColonistActions.WorkAction.WorkAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.LumberMill;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Colonist.Memory.ToDo;
import Game.Engine.Colonist.Memory.TodoType;
import Game.Engine.Inventory.Items.ItemType;
import Game.Engine.Time.GameTime;

/**
 * A woodcutter's shift, run the same way as farming: each tick it looks at the mill and queues
 * the next step as a micro/macro action.
 * <ul>
 *   <li>not at the mill: walk there</li>
 *   <li>mill nearly full: haul the wood to storage (StoreAction)</li>
 *   <li>a standing tree is free and its logs will fit: claim it and chop it down (ChopAction)</li>
 *   <li>forest cut down but wood left over: haul it to storage</li>
 * </ul>
 * With nothing left to do, it leaves a reminder for when the next tree has grown back.
 */
public class WoodCutAction extends WorkAction {

    private static final float NEAR_FULL_RATIO = 0.85f;
    /** After finding storage full, wait this many ticks (minutes) before trying again. */
    private static final int STORAGE_FULL_RETRY_TICKS = 120;
    /** With the forest full but nothing to do (e.g. mill and storage full), check back this often. */
    private static final int IDLE_CHECK_TICKS = 240;

    private ChopAction chop = null;
    private StoreAction lastStore = null;
    private int storeRetryTick = Integer.MIN_VALUE;

    public WoodCutAction(ActionManager colonist) {
        super("Cut Wood", colonist);
    }

    @Override
    public void updateQueue() {
        LumberMill mill = getMill();
        if (mill == null) {
            setName("No lumber mill to work at");
            return;
        }
        if (chop != null && !getMicroQueue().isQueued(ChopAction.class)) chop = null; // finished

        if (colonistam.getCurrentTile().getBuilding() != mill) {
            if (!getMicroQueue().isQueued(MoveAction.class) && !getMicroQueue().isQueued(StoreAction.class)) {
                queueAction(new QueuedAction(new MoveAction(colonistam, mill.getRealCoords()), 10, true, true));
            }
            return;
        }

        int now = now();

        // Mill near full — haul wood off first so chopping isn't blocked (but finish the current tree)
        if (chop == null && isNearFull(mill)) {
            queueStore(mill, 200);
        }

        // Chop the next tree
        if (chop == null && colonistam.status().getshouldWork()
                && !getMicroQueue().isQueued(StoreAction.class)
                && mill.woodFits() && mill.claimTree(now)) {
            chop = new ChopAction(colonistam, mill);
            queueAction(new QueuedAction(chop, 50, true, false));
            return;
        }

        // Nothing left standing (or no room) — take what's been cut to storage
        if (chop == null && mill.getInv().hasAvailableType(ItemType.RESOURCE)) {
            queueStore(mill, 100);
        }
        setStatusName(mill, now);
    }

    /**
     * Queue a store trip unless one is already running, or the last one found storage
     * full recently — otherwise the woodcutter walks back and forth with logs that can't fit.
     */
    private void queueStore(LumberMill mill, int priority) {
        if (getMicroQueue().isQueued(StoreAction.class)) return;
        if (!colonistam.status().getshouldWork()) return; // shift over: no new trips
        int now = now();
        if (lastStore != null && lastStore.getComplete()) {
            if (lastStore.wasStorageFull()) storeRetryTick = now + STORAGE_FULL_RETRY_TICKS;
            lastStore = null;
        }
        if (now < storeRetryTick) return;
        lastStore = new StoreAction(colonistam, mill.getPreferredStorage(), mill, ItemType.RESOURCE);
        queueAction(new QueuedAction(lastStore, priority, true, true));
    }

    private void setStatusName(LumberMill mill, int now) {
        if (chop != null || getMicroQueue().isQueued(StoreAction.class)) {
            setName("Cut Wood");
        } else if (mill.getFreeTrees(now) <= 0) {
            setName("Waiting for trees to regrow");
        } else if (!mill.woodFits()) {
            setName("Lumber mill full");
        } else {
            setName("Cut Wood");
        }
    }

    // -------------------------------------------------------------------------
    // Leaving work
    // -------------------------------------------------------------------------

    @Override
    public boolean hasNothingLeftToDo() {
        LumberMill mill = getMill();
        if (mill == null || colonistam.getCurrentTile().getBuilding() != mill) return false;
        if (chop != null || !getMicroQueue().isEmpty() || colonist.getInventory().hasDeliveries()) return false;

        int now = now();
        boolean canChop = mill.getFreeTrees(now) > 0 && mill.woodFits();
        // Wood waiting while storage is known to be full doesn't keep the woodcutter here
        boolean hasGoodsToMove = mill.getInv().hasAvailableType(ItemType.RESOURCE) && now >= storeRetryTick;
        return !canChop && !hasGoodsToMove;
    }

    /** Come back when the next tree has grown back (or after a while, if something else blocked work). */
    @Override
    public boolean setReminder(Building building) {
        if (!(building instanceof LumberMill mill)) return false;
        GameTime present = colonistam.getTime();
        if (present == null) return false;
        int wait = mill.getFreeTrees(present.tick()) <= 0 ? mill.ticksUntilRegrow(present.tick()) : IDLE_CHECK_TICKS;
        GameTime todoTime = colonistam.getMemory().setTime(present, Math.max(1, wait));
        colonistam.getMemory().addToDo(new ToDo(mill.getCoords().get(0), todoTime, TodoType.WORK));
        setComplete(true); // leave the mill; ActionManager queues a fresh WoodCutAction when the reminder is due
        return true;
    }

    /** Stop at shift end, but not mid-haul: a store trip carries logs that would be lost. */
    @Override
    public boolean canStopNow() {
        return !getMicroQueue().isQueued(StoreAction.class);
    }

    @Override
    public void setComplete(boolean complete) {
        // Leaving mid-chop: give the tree back so the other woodcutter (or tomorrow's shift) can fell it
        if (complete && chop != null) {
            chop.cancel();
            chop = null;
        }
        super.setComplete(complete);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private LumberMill getMill() {
        return colonist.getAssignedBuilding() instanceof LumberMill mill ? mill : null;
    }

    private boolean isNearFull(LumberMill mill) {
        float max = mill.getInv().getMaxWeight();
        return max > 0 && mill.getInv().getCurrentWeight() / max >= NEAR_FULL_RATIO;
    }

    private int now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }
}
