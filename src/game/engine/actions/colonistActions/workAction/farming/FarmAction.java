package game.engine.actions.colonistActions.workAction.farming;

import game.engine.actions.colonistActions.genericMacroActions.SearchAction;
import game.engine.actions.colonistActions.genericMacroActions.StoreAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.colonistActions.workAction.farming.farmMicros.HarvestAction;
import game.engine.actions.colonistActions.workAction.farming.farmMicros.PlantAction;
import game.engine.actions.colonistActions.workAction.farming.farmMicros.TendAction;
import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.Building;
import game.engine.buildings.workplaces.Farm;
import game.engine.buildings.workplaces.PlantIncubater;
import game.engine.colonist.ActionManager;
import game.engine.colonist.career.job.FarmJob;
import game.engine.colonist.memory.search.Search;
import game.engine.colonist.memory.search.TypeSearch;
import game.engine.colonist.memory.ToDo;
import game.engine.colonist.memory.TodoType;
import game.engine.inventory.items.ItemType;
import game.engine.inventory.items.seed.Seed;
import game.engine.time.GameTime;

import java.util.ArrayList;
import java.util.List;

public class FarmAction extends WorkAction {

    private static final float NEAR_FULL_RATIO = 0.85f;
    /** After finding storage full, wait this many ticks (minutes) before trying again. */
    private static final int STORAGE_FULL_RETRY_TICKS = 120;
    private final FarmJob job;

    private StoreAction lastStore = null;
    private int storeRetryTick = Integer.MIN_VALUE;

    public FarmAction(ActionManager colonist) {
        super("Farming", colonist);
        job = (FarmJob) this.colonist.getJob();
    }

    @Override
    public void updateQueue() {

        if (job.getLoc() == null) {
            job.setLocation(colonist.getAssignedBuilding().getCoords().get(0));
        }
        if (!(colonistam.getCurrentTile().getBuilding() instanceof Farm farm)) {
            if (!getMicroQueue().isQueued(MoveAction.class) && !getMicroQueue().isQueued(SearchAction.class)
                    && !getMicroQueue().isQueued(StoreAction.class)) {
                queueAction(new QueuedAction(new MoveAction(colonistam, job.getLocCoords()), 10, true, true));
            }
            return;
        }

        // Farm near full — store goods (highest priority so harvests don't get blocked)
        if (isFarmNearFull(farm)) {
            ItemType t = farm.getInv().hasType(ItemType.FOOD) ? ItemType.FOOD : ItemType.SEED;
            queueStore(farm, t, 200);
        }

        // No seeds anywhere, nothing growing, and somewhere to plant — go search for seeds
        boolean noSeeds = !colonist.getInventory().hasType(ItemType.SEED)
                && !farm.getInv().hasType(ItemType.SEED)
                && myIncubators(farm).isEmpty()
                && job.anyFreeIncs();
        if (noSeeds) {
            int now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
            // A failed search sets a cooldown — respect it rather than re-searching every tick
            if (getMicroQueue().isEmpty() && !colonistam.getSearching()
                    && !getMicroQueue().isQueued(SearchAction.class)
                    && !colonistam.getMemory().isTypeOnCooldown(ItemType.SEED, now)
                    && colonistam.status().getshouldWork()) {
                colonist.setStatus("Out of seeds, searching for storage...");
                Search seedSearch = new TypeSearch(10, farm.getRealCoords(), farm.getRealCoords(), ItemType.SEED);
                getMicroQueue().add(new QueuedAction(new SearchAction(colonistam, seedSearch), 100, true, true));
            }
            return;
        }

        // Plant
        if (job.anyFreeIncs() && !getMicroQueue().isQueued(PlantAction.class)
                && farm.getInv().hasType(ItemType.SEED)) {
            Seed seed = (Seed) farm.getInv().getByType(ItemType.SEED).get(0).getItem();
            farm.getInv().remove(seed, 1);
            PlantIncubater inc = job.getFreeInc();
            farm.getFreeInc().remove(inc);
            if (!farm.getActiveInc().contains(inc)) farm.getActiveInc().add(inc);
            queueAction(new QueuedAction(new PlantAction(colonistam, inc, seed), 50, true, false));
            return;
        }

        // Tend + harvest own incubators
        if (job.anyIncs()) {
            GameTime now = colonistam.getTime();
            // Room left once this farmer's already-queued harvests land, so one pass doesn't
            // queue more harvests than the farm inventory can take
            float room = farm.getInv().getMaxWeight() - farm.getInv().getCurrentWeight();
            for (PlantIncubater inc : job.getIncs()) {
                if (inc.isHarvSched() && !inc.isEmpty()) room -= HarvestAction.yieldWeight(inc);
            }
            for (PlantIncubater inc : job.getIncs()) {
                if (!inc.isTendSched() && !inc.isEmpty() && inc.needsTending(now)) {
                    inc.setTendSched(true);
                    queueAction(new QueuedAction(new TendAction(colonistam, inc), 100, true, true));
                }
                if (!inc.isHarvSched() && !inc.isEmpty() && inc.canHarvest()
                        && HarvestAction.yieldWeight(inc) <= room) {
                    room -= HarvestAction.yieldWeight(inc);
                    inc.setHarvSched(true);
                    queueAction(new QueuedAction(new HarvestAction(colonistam, inc, farm), 100, true, true));
                }
            }
        }

        // Last resort — store leftover food
        if (farm.getInv().hasAvailableType(ItemType.FOOD)) {
            queueStore(farm, ItemType.FOOD, 100);
        }
    }

    /**
     * Queue a store trip unless one is already running, or the last one found storage
     * full recently — otherwise the farmer walks back and forth with goods that can't fit.
     */
    private void queueStore(Farm farm, ItemType type, int priority) {
        if (getMicroQueue().isQueued(StoreAction.class)) return;
        if (!colonistam.status().getshouldWork()) return; // shift over: no new trips
        int now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
        if (lastStore != null && lastStore.getComplete()) {
            if (lastStore.wasStorageFull()) storeRetryTick = now + STORAGE_FULL_RETRY_TICKS;
            lastStore = null;
        }
        if (now < storeRetryTick) return;
        lastStore = new StoreAction(colonistam, farm.getPreferredStorage(), farm, type);
        queueAction(new QueuedAction(lastStore, priority, true, true));
    }

    /** With nothing planted, check back this often in case seeds or incubators show up. */
    private static final int IDLE_CHECK_TICKS = 240;

    @Override
    public boolean setReminder(Building building) {
        // Lost the job or the farm (fired, reassigned, building gone): no reminder, just stop
        if (!(building instanceof Farm farm)) {
            setComplete(true);
            return false;
        }
        GameTime present = colonistam.getTime();
        List<PlantIncubater> myIncs = myIncubators(farm);
        int soonest = myIncs.isEmpty() ? IDLE_CHECK_TICKS : Integer.MAX_VALUE;
        for (PlantIncubater inc : myIncs) {
            soonest = Math.min(soonest, inc.getTimeTill(present));
        }
        GameTime todoTime = colonistam.getMemory().setTime(present, Math.max(1, soonest));
        colonistam.getMemory().addToDo(new ToDo(farm.getCoords().get(0), todoTime, TodoType.WORK));
        setComplete(true); // leave the farm; ActionManager queues a fresh FarmAction when the reminder is due
        return true;
    }

    /** Stop at shift end, but not mid-trip: store and seed-search trips carry goods that would be lost. */
    @Override
    public boolean canStopNow() {
        return !getMicroQueue().isQueued(StoreAction.class) && !getMicroQueue().isQueued(SearchAction.class);
    }

    private List<PlantIncubater> myIncubators(Farm farm) {
        List<PlantIncubater> mine = new ArrayList<>();
        for (PlantIncubater inc : farm.getActiveInc()) {
            if (inc.isAssignedTo(colonist) && !inc.isEmpty()) mine.add(inc);
        }
        return mine;
    }

    private boolean isFarmNearFull(Farm farm) {
        float weight = farm.getInv().getCurrentWeight();
        float max = farm.getInv().getMaxWeight();
        return max > 0 && (weight / max) >= NEAR_FULL_RATIO;
    }

    @Override
    public boolean hasNothingLeftToDo() {
        if (!(colonistam.getCurrentTile().getBuilding() instanceof Farm farm)) return false;

        int now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
        boolean seedsHere = colonist.getInventory().hasType(ItemType.SEED) || farm.getInv().hasType(ItemType.SEED);
        // Only the farmer's OWN empty incubators count — not every free slot on the farm
        boolean canPlant = job.anyFreeIncs() && seedsHere;
        boolean shouldSearch = job.anyFreeIncs() && !seedsHere && myIncubators(farm).isEmpty()
                && !colonistam.getMemory().isTypeOnCooldown(ItemType.SEED, now);
        // Daily tend cap: once today's tends are used up, nothing is due until midnight
        boolean myIncNeedTend = myIncubators(farm).stream().anyMatch(inc -> inc.needsTendingToday(colonistam.getTime()));
        boolean myIncMature = myIncubators(farm).stream().anyMatch(PlantIncubater::canHarvest);
        // Food waiting while storage is known to be full doesn't keep the farmer here
        boolean hasGoodsToMove = (farm.getInv().hasAvailableType(ItemType.FOOD) && now >= storeRetryTick)
                || colonist.getInventory().hasDeliveries();

        return !canPlant && !shouldSearch && !myIncNeedTend && !myIncMature && !hasGoodsToMove
                && !colonistam.getSearching() && getMicroQueue().isEmpty();
    }
}