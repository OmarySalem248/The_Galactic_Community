package game.engine.colonist;
import game.engine.actions.colonistActions.genericMicroActions.*;
import game.engine.actions.colonistActions.genericMicroActions.consumeActions.ConsumeAction;



import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.event.events.ColonistObserveEvent;
import game.engine.event.GameEvent;
import game.engine.event.GameEventType;
import game.engine.actions.colonistActions.genericMacroActions.RecreationAction;
import game.engine.actions.interactions.ChitChatAction;
import game.engine.actions.interactions.CoworkerInteract;
import game.engine.actions.interactions.InteractAction;
import game.engine.buildings.Recreation;
import game.engine.colonist.memory.search.SearchResult;
import game.engine.map.tiles.BuildingSnapshot;
import game.engine.actions.queue.ActionQueue;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.Building;
import game.engine.buildings.BuildingType;
import game.engine.colonist.memory.ColonistMemory;
import game.engine.event.GameEventBus;
import game.engine.inventory.items.*;
import game.engine.inventory.items.consumable.Consumable;
import game.engine.map.GameMap;
import game.engine.map.MemoryMap;
import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;

import java.util.ArrayList;
import java.util.List;

public class ActionManager {


    private final ColonistAvatar colonistav;
    private final Colonist colonist;
    private final GameEventBus eventBus;
    private final ColonistMemory memory;
    private final ActionQueue queue = new ActionQueue();


    private static final int PRIORITY_SEARCH = 15;
    private static final int PRIORITY_MOVE   = 10;
    private static final int PRIORITY_WORK   = 5;
    private static final int PRIORITY_RECREATION = 4;
    private static final int PRIORITY_SOCIAL = 3;

    /** Ticks per +1 social battery while alone. TODO author: placeholder rate. */
    private static final int BATTERY_RECHARGE_INTERVAL = 10;

    private RecreationAction recreation = null;

    private boolean workDone = false;
    private GameTime mentaltime = null;

    private ArrayList<Tile> interactable;

    private MemoryMap memoryMap;

    private int handfull;

    // Search state
    private ItemType searchingFor = null;
    private BuildingType searchSource = null;

    public ActionManager(ColonistAvatar avatar, Tile startingTile, GameEventBus eventBus) {
        this.colonistav  = avatar;
        this.colonist    = avatar.getColonist();
        this.eventBus    = eventBus;
        memoryMap = new MemoryMap(startingTile);
        this.memory      = new ColonistMemory(memoryMap,eventBus);
        this.handfull = (100 - colonist.getAge())*2;
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------
    public Colonist getColonist()       { return colonist; }
    public ColonistAvatar getAvatar()   { return colonistav; }
    public ColonistStatus status()      { return colonistav.getStatus(); }
    public GameEventBus getEventBus()   { return eventBus; }
    public Tile getCurrentTile()        { return colonistav.getCurrentTile(); }
    public int getHandfull() {return handfull;}

    public ColonistMemory getMemory()   { return memory; }
    public boolean getSearching()       { return status().getisSearching(); }
    public GameTime getTime()           { return mentaltime; }
    public ActionQueue getQueue()       { return queue; }
    public boolean getWorkDone()        { return workDone; }


    // -------------------------------------------------------------------------
    // Main run loop
    // -------------------------------------------------------------------------
    public void run(GameTime time, Tile location) {
        memory.observe(location.getCoords());
        eventBus.fire(new GameEvent<>(GameEventType.COLONIST_OBSERVE, new ColonistObserveEvent(this,location)));
        this.mentaltime = time;
        memory.updateTime(mentaltime);

        // Work reminder due (e.g. plants need tending again) — back to work, even if asleep:
        // SleepAction wakes a colonist with work to do once they're rested enough.
        if (workDone && memory.anyWorkToDo() != null) {
            workDone = false;
        }

        // Social battery recharges whenever nobody else shares our tile (asleep or not)
        if (time.tick() % BATTERY_RECHARGE_INTERVAL == 0 && location.getColonists().size() <= 1) {
            colonist.rechargeSocialBattery(1);
        }

        if (!status().getIsAsleep()) {
            evaluatePriorities(time);

            // Top queued action drives destination
            var top = queue.peek();
            if (top != null && top.getDestination() != null) {

            }

        }
        if(queue.peek() != null){
            colonist.setStatus(queue.peek().toString());
        }else{
            colonist.setStatus("bored");
        }

        queue.tick();

    }

    // -------------------------------------------------------------------------
    // Priority evaluation
    // -------------------------------------------------------------------------
    private void evaluatePriorities(GameTime time) {
        boolean onDuty = status().getshouldWork() && !workDone;
        boolean tired = isTired(time);

        // -1. Collapsed: sleep on the spot. Exhausted: head home, even mid-shift
        // (the move outranks work, so the WorkAction just waits until they've slept).
        Tiredness tiredness = colonist.getTiredness();
        if (tiredness == Tiredness.COLLAPSED && !queue.isQueued(SleepAction.class)) {
            queue.add(new QueuedAction(new ExhaustionSleepAction(this), Integer.MAX_VALUE, false, true));
            return;
        }
        boolean exhausted = tiredness == Tiredness.EXHAUSTED || tiredness == Tiredness.COLLAPSED;
        if (exhausted && !status().getatHome()) goHome();

        // 0. Leave recreation when tired (home to sleep) or when work is due
        if (recreation != null && !recreation.getComplete() && queue.isQueued(RecreationAction.class)
                && (tired || onDuty)) {
            recreation.setComplete(true);
            if (tired) goHome();
        }

        // 1. Sleep
        // Don't lie down if SleepAction would wake us straight away (rested enough + work to do),
        // otherwise a colonist at home sleeps/wakes every tick and never leaves for work.
        // Nor while just setting out for recreation (energy is still under 1000 at the door).
        boolean restedForWork = colonist.getEnergy() >= 900 && status().getshouldWork() && !workDone;
        if (status().getatHome() && colonist.getEnergy() < 1000 && !restedForWork
                && !queue.isQueued(SleepAction.class) && !queue.isQueued(RecreationAction.class)) {
            Tile homeTile = getFirstTile(colonist.getDwelling());
            queue.add(new QueuedAction(
                    new SleepAction(this), Integer.MAX_VALUE, false, true));
            return;
        }



        // 4. Early leave check
        if (status().getshouldWork() && !getSearching() && !workDone) {
            WorkAction currentWork = queue.getWork();
            if (currentWork != null && currentWork.hasNothingLeftToDo()) {
                currentWork.setReminder(colonist.getAssignedBuilding());
                workDone = true;
                // Not tired: the recreation step below decides where to go
                if (tired) goHome();
            }
        }

        // Shift over: wrap up once nothing is in hand, then head home.
        if (!status().getshouldWork()) {
            WorkAction currentWork = queue.getWork();
            if (currentWork != null && currentWork.canStopNow()) {
                // Work with its own reminders stays off until it's next needed;
                // other work simply resumes next shift.
                if (currentWork.setReminder(colonist.getAssignedBuilding())) workDone = true;
                currentWork.setComplete(true);
                // Not tired: the recreation step below decides where to go
                if (tired) goHome();
            }
        }

        // 5. Work
        if (status().getshouldWork() && !exhausted
                && !queue.isQueued(WorkAction.class) && !workDone) {

            queueWorkAction();

        }


        // 6. Hunger
        if (colonist.getHunger() > 40 && !queue.isQueued(ConsumeAction.class)) {
            List<ItemStack> food = colonist.getInventory().getByType(ItemType.FOOD);
            if (food != null && !food.isEmpty()) {
                queue.add(new QueuedAction(
                        new ConsumeAction(this, (Consumable) food.get(0).getItem()),
                        PRIORITY_WORK, true, false));
                colonist.getInventory().remove(food.get(0).getItem(), 1);
            }
        }

        // 7. Recreation: off duty, not tired, and not still wrapping up a shift
        // (after an early leave the WorkAction stays queued, as it did when they walked home)
        boolean wrappingUp = !workDone && queue.isQueued(WorkAction.class);
        if (!onDuty && !wrappingUp && !queue.isQueued(RecreationAction.class)) {
            if (tired) {
                if (!status().getatHome()) goHome();
            } else {
                seekRecreation(time);
            }
        }

        // 8. Social
        checkSocialOpportunities(time);

    }

    /** Tired enough to head home when off duty: the night threshold only counts from 22:00 to 06:00. */
    private boolean isTired(GameTime time) {
        return switch (colonist.getTiredness()) {
            case RESTED -> false;
            case NIGHT_TIRED -> time.hour() >= 22 || time.hour() < 6;
            case TIRED, EXHAUSTED, COLLAPSED -> true;
        };
    }

    // -------------------------------------------------------------------------
    // Recreation
    // -------------------------------------------------------------------------
    /** Head for the nearest remembered park or cafe; with none in memory, go home. */
    private void seekRecreation(GameTime time) {
        // Memory first, so a park or cafe spotted since a failed search is used straight away
        BuildingSnapshot venue = getMemoryMap().nearestBuilding(Recreation.TYPES, getCurrentTile().getCoords());
        if (venue == null) {
            if (!memory.isRecreationOnCooldown(time.tick())) {
                memory.recordRecreationSearch(SearchResult.FAILED, time.tick(), null);
            }
            if (!status().getatHome()) goHome();
            return;
        }
        memory.recordRecreationSearch(SearchResult.SUCCESS, time.tick(), getMemoryMap().getTile(venue.coords()));
        recreation = new RecreationAction(this, venue);
        queue.add(new QueuedAction(recreation, PRIORITY_RECREATION, false, true));
    }

    // -------------------------------------------------------------------------
    // Search arrival
    // -------------------------------------------------------------------------

    // -------------------------------------------------------------------------
    // Search initiation
    // -------------------------------------------------------------------------



    public void clearSearch() {
        status().setIsSearching(false);
        searchingFor = null;
        searchSource = null;
    }

    // -------------------------------------------------------------------------
    // Destination management
    // -------------------------------------------------------------------------




    // -------------------------------------------------------------------------
    // Social
    // -------------------------------------------------------------------------
    private void checkSocialOpportunities(GameTime time) {
        // How often a pair talks is up to their Relationship's cooldown (see InteractAction.claim)
        if (colonist.isInteractingAt(time.tick())) return;
        // Anyone on the 3x3 tiles around us (from the observe pass), not just our own tile
        List<Tile> nearby = interactable != null ? interactable : List.of(getCurrentTile());
        Building here = getCurrentTile() != null ? getCurrentTile().getBuilding() : null;
        for (Tile tile : nearby) {
            if (tile == null) continue;
            // Walls between: only talk to someone in the same building, or both outdoors (null == null)
            if (tile.getBuilding() != here) continue;
            for (ColonistAvatar other : tile.getColonists()) {
                if (other == colonistav || other.getStatus().getIsAsleep()) continue;
                Colonist them = other.getColonist();
                // Both in their shared workplace: talk shop instead of small talk
                boolean coworkers = here != null && colonist.getAssignedBuilding() == here
                        && them.getAssignedBuilding() == here;
                InteractAction chat = coworkers
                        ? new CoworkerInteract(colonist, them)
                        : new ChitChatAction(colonist, them);
                if (chat.claim(time.tick())) {
                    queue.add(new QueuedAction(chat, PRIORITY_SOCIAL, true, true));
                    return; // one conversation at a time
                }
                // Busy or on cooldown with this one: try the next person nearby
            }
        }
    }

    // -------------------------------------------------------------------------
    // Sleep
    // -------------------------------------------------------------------------
    public void sleep() { status().setSleep(true); }
    public void wake()  { status().setSleep(false); }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private void queueWorkAction() {
        try {
            Class<? extends WorkAction> actionClass = colonist.getProfession().getWorkAction();
            WorkAction workAction = actionClass
                    .getDeclaredConstructor(ActionManager.class).newInstance(this);
            queue.add(new QueuedAction(workAction, PRIORITY_WORK, true, false));
        } catch (NoSuchMethodException e) {
            throw new RuntimeException("Work action missing ActionManager constructor", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to queue work action", e);
        }
    }

    private void goHome() {
        Tile homeTile = getFirstTile(colonist.getDwelling());
        if (homeTile != null && !queue.isQueued(MoveAction.class)) {
            queue.add(new QueuedAction(new MoveAction(this, homeTile.getCoords()), PRIORITY_MOVE, false, true));
        }
    }

    public Tile getFirstTile(Building building) {
        if (building == null) return null;
        if (building.getCoords().isEmpty()) return null;
        return building.getCoords().get(0);
    }

    public MemoryMap getMemoryMap() {
        return memory.getMemoryMap();
    }

    public void setInteractable(ArrayList<Tile> tiles) {
        this.interactable = tiles;
    }


}