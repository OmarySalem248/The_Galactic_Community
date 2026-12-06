package Game.Engine.Colonist;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.*;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.ConsumeActions.ConsumeAction;



import Game.Engine.Actions.ColonistActions.WorkAction.WorkAction;
import Game.Engine.Event.ColonistObserveEvent;
import Game.Engine.Event.GameEvent;
import Game.Engine.Event.GameEventType;
import Game.Engine.Actions.Interactions.ChitChatAction;
import Game.Engine.Actions.Queue.ActionQueue;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.BuildingType;
import Game.Engine.Colonist.Memory.ColonistMemory;
import Game.Engine.Event.GameEventBus;
import Game.Engine.Inventory.Items.*;
import Game.Engine.Inventory.Items.Consumable.Consumable;
import Game.Engine.Map.GameMap;
import Game.Engine.Map.MemoryMap;
import Game.Engine.Map.Tiles.Tile;
import Game.Engine.Time.GameTime;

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
    private static final int PRIORITY_SOCIAL = 3;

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
        if(colonist.getName().equals("Annie")){
            System.out.println("Sfdf");
        }
        this.mentaltime = time;
        memory.updateTime(mentaltime);

        // Work reminder due (e.g. plants need tending again) — back to work, even if asleep:
        // SleepAction wakes a colonist with work to do once they're rested enough.
        if (workDone && memory.anyWorkToDo() != null) {
            workDone = false;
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


        // 1. Sleep
        // Don't lie down if SleepAction would wake us straight away (rested enough + work to do),
        // otherwise a colonist at home sleeps/wakes every tick and never leaves for work.
        boolean restedForWork = colonist.getEnergy() >= 900 && status().getshouldWork() && !workDone;
        if (status().getatHome() && colonist.getEnergy() < 1000 && !restedForWork
                && !queue.isQueued(SleepAction.class)) {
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
                goHome();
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
                goHome();
            }
        }

        // 5. Work
        if (status().getshouldWork()
                && !queue.isQueued(WorkAction.class) && !workDone) {
            if(colonist.getName().equals("Annie")){
                System.out.println("ERRFEF");
            }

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

        // 7. Social
        checkSocialOpportunities(time);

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
        if (!(time.minute() == 0 && time.hour() % 2 == 0)) return;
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
                ChitChatAction chat = new ChitChatAction(colonist, other.getColonist());
                if (chat.claim(time.tick())) {
                    queue.add(new QueuedAction(chat, PRIORITY_SOCIAL, true, true));
                }
                return; // one conversation at a time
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