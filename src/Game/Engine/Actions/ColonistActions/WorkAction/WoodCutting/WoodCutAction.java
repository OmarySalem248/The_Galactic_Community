package Game.Engine.Actions.ColonistActions.WorkAction.WoodCutting;

import Game.Engine.Actions.ColonistActions.GenericMacroActions.EnviroSearchAction;
import Game.Engine.Actions.ColonistActions.GenericMacroActions.StoreAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.DepositDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.ColonistActions.WorkAction.WoodCutting.WoodCutMicros.ChopAction;
import Game.Engine.Actions.ColonistActions.WorkAction.WorkAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Colonist.Memory.Search.SearchRecord;
import Game.Engine.Colonist.Memory.ToDo;
import Game.Engine.Colonist.Memory.TodoType;
import Game.Engine.Environment.EnviroType;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Inventory.Items.ItemType;
import Game.Engine.Map.MemoryMap;
import Game.Engine.Map.Tiles.Coords;
import Game.Engine.Map.Tiles.EnviroSnapshot;
import Game.Engine.Map.Tiles.Tile;
import Game.Engine.Time.GameTime;

/**
 * Woodcutter's work:
 * 1. report to the lumber mill;
 * 2. go to the nearest remembered tree, or leave the mill and run an EnviroSearchAction for TREE;
 * 3. cut it (ChopAction) until it falls and its wood is in hand;
 * 4. carry the wood back and deposit it in the mill;
 * 5. only when the mill is nearly full, take wood to storage (StoreAction).
 */
public class WoodCutAction extends WorkAction {

    private static final float NEAR_FULL_RATIO = 0.85f;
    /** After finding storage full, wait this many ticks before trying again. */
    private static final int STORAGE_FULL_RETRY_TICKS = 120;
    /** How far (Manhattan, from the mill) a tree counts as nearby, and how far a search explores. */
    private static final int TREE_RADIUS = 40;
    /** With nothing to do (no trees found), check back this often. */
    private static final int IDLE_CHECK_TICKS = 240;

    /** Wood in hand, from felling until it's deposited at the mill. */
    private final Delivery wood = new Delivery();

    private boolean reported = false;
    private EnviroSnapshot target = null;
    private EnviroSearchAction search = null;
    private StoreAction lastStore = null;
    private int storeRetryTick = Integer.MIN_VALUE;

    public WoodCutAction(ActionManager colonist) {
        super("Cutting wood", colonist);
        carries(wood);
    }

    private Building mill() {
        return colonist.getAssignedBuilding();
    }

    @Override
    public void updateQueue() {
        Building mill = mill();
        if (mill == null) return;

        // Let running trips finish before deciding anything new
        if (search != null) {
            if (!search.getComplete()) return;
            target = search.getFound(); // null if it failed (cooldown is now recorded)
            search = null;
        }
        if (getMicroQueue().isQueued(StoreAction.class)
                || getMicroQueue().isQueued(ChopAction.class)
                || getMicroQueue().isQueued(DepositDeliveryAction.class)
                || getMicroQueue().isQueued(MoveAction.class)) {
            return;
        }

        Tile here = colonistam.getCurrentTile();
        Coords millCoords = mill.getRealCoords();
        boolean atMill = here.same(millCoords);

        // 4. Wood in hand: take it to the mill
        if (!wood.isEmpty()) {
            setName("Carrying wood to the mill");
            if (!atMill) {
                moveTo(millCoords, false);
            } else if (canAcceptAny(mill.getInv())) {
                queueAction(new QueuedAction(new DepositDeliveryAction(colonistam, wood, mill.getInv()), 30, true, false));
            } else {
                // Mill is full: clear some of it to storage, then deposit
                queueStore(mill);
            }
            return;
        }

        // 1. Report to the mill first
        if (!reported) {
            if (!atMill) {
                setName("Going to the lumber mill");
                moveTo(millCoords, false);
                return;
            }
            reported = true;
        }

        // 5. Mill nearly full: take wood to storage (only between trips, while at the mill)
        if (atMill && isNearFull(mill.getInv()) && queueStore(mill)) {
            setName("Storing wood");
            return;
        }

        // 2. Pick a tree: keep the current one while it's still remembered as a tree
        MemoryMap memoryMap = colonistam.getMemoryMap();
        if (target != null) {
            target = memoryMap.getEnviroSnap(EnviroType.TREE, target.id());
        }
        if (target == null) {
            target = memoryMap.nearestEnviro(EnviroType.TREE, millCoords, TREE_RADIUS);
        }
        if (target == null) {
            // Nothing remembered nearby: go looking, unless a recent search came up empty
            if (!colonistam.getMemory().isEnviroOnCooldown(EnviroType.TREE, now())
                    && colonistam.status().getshouldWork()) {
                setName("Searching for trees");
                search = new EnviroSearchAction(colonistam, EnviroType.TREE, millCoords, TREE_RADIUS);
                queueAction(new QueuedAction(search, 100, true, true));
            }
            return;
        }

        if (!isNextTo(here, target.coords())) {
            setName("Going to a tree");
            moveTo(target.coords(), true);
            return;
        }

        // 3. Cut it
        setName("Cutting wood");
        queueAction(new QueuedAction(new ChopAction(colonistam, target, wood), 50, true, false));
    }

    private void moveTo(Coords dest, boolean adjacent) {
        queueAction(new QueuedAction(new MoveAction(colonistam, dest, adjacent), 10, true, true));
    }

    /**
     * Queue a store trip unless the last one found storage full recently.
     * @return true if a trip was queued
     */
    private boolean queueStore(Building mill) {
        if (!colonistam.status().getshouldWork()) return false; // shift over: no new trips
        int now = now();
        if (lastStore != null && lastStore.getComplete()) {
            if (lastStore.wasStorageFull()) storeRetryTick = now + STORAGE_FULL_RETRY_TICKS;
            lastStore = null;
        }
        if (now < storeRetryTick) return false;
        lastStore = new StoreAction(colonistam, mill.getPreferredStorage(), mill, ItemType.RESOURCE);
        queueAction(new QueuedAction(lastStore, 100, true, true));
        return true;
    }

    private boolean canAcceptAny(Inventory inv) {
        for (ItemStack s : wood.getItems()) {
            if (!s.isEmpty() && inv.canFit(s.getItem()) > 0) return true;
        }
        return false;
    }

    private static boolean isNearFull(Inventory inv) {
        float max = inv.getMaxWeight();
        return max > 0 && inv.getCurrentWeight() / max >= NEAR_FULL_RATIO;
    }

    private static boolean isNextTo(Tile here, Coords c) {
        return Math.max(Math.abs(here.col - c.x()), Math.abs(here.row - c.y())) <= 1;
    }

    private int now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }

    // -------------------------------------------------------------------------
    // WorkAction hooks
    // -------------------------------------------------------------------------

    /** Not while carrying wood (or mid store/deposit trip): it would be lost. */
    @Override
    public boolean canStopNow() {
        return wood.isEmpty()
                && !getMicroQueue().isQueued(StoreAction.class)
                && !getMicroQueue().isQueued(DepositDeliveryAction.class);
    }

    /** Leave early only when there's no tree to cut and the last search for one came up empty. */
    @Override
    public boolean hasNothingLeftToDo() {
        Building mill = mill();
        if (mill == null) return true;
        if (!colonistam.getCurrentTile().same(mill.getRealCoords())) return false;
        if (!wood.isEmpty() || search != null || !getMicroQueue().isEmpty()) return false;
        if (isNearFull(mill.getInv()) && now() >= storeRetryTick) return false;
        boolean treeKnown = colonistam.getMemoryMap()
                .nearestEnviro(EnviroType.TREE, mill.getRealCoords(), TREE_RADIUS) != null;
        return !treeKnown && colonistam.getMemory().isEnviroOnCooldown(EnviroType.TREE, now());
    }

    /** Come back when the failed tree search's cooldown is over (or after a while), at the mill. */
    @Override
    public boolean setReminder(Building building) {
        if (building == null) {
            setComplete(true);
            return false;
        }
        GameTime present = colonistam.getTime();
        int wait = IDLE_CHECK_TICKS;
        SearchRecord rec = colonistam.getMemory().getEnviroSearchRecord(EnviroType.TREE);
        if (rec != null && rec.isOnCooldown(now())) {
            wait = (int) Math.max(1, rec.cooldownExpiresTick() - now());
        }
        GameTime todoTime = colonistam.getMemory().setTime(present, wait);
        colonistam.getMemory().addToDo(new ToDo(building.getCoords().get(0), todoTime, TodoType.WORK));
        setComplete(true); // ActionManager queues a fresh WoodCutAction when the reminder is due
        return true;
    }
}
