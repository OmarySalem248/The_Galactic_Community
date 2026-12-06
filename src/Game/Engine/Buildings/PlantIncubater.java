package Game.Engine.Buildings;

import Game.Engine.Colonist.Career.Job.FarmJob;
import Game.Engine.Colonist.Colonist;
import Game.Engine.Colonist.ColonistAvatar;
import Game.Engine.Event.GameEvent;
import Game.Engine.Event.GameEventBus;
import Game.Engine.Event.GameEventType;
import Game.Engine.Event.ScheduleRequest;
import Game.Engine.Inventory.Items.Plant.Plant;
import Game.Engine.Inventory.Items.Seed.Seed;
import Game.Engine.Time.GameTime;
import Game.Engine.Time.Tickable;

public class PlantIncubater implements Tickable {

    private static final long TEND_INTERVAL_TICKS = 60;
    private static final long DEATH_GRACE_TICKS   = 1440;


    private static final long DAY_TICKS           = 1440;

    private Plant plant;
    private Colonist assignedFarmer = null;

    private long ticksSinceLastTend = 0;
    private long ticksSinceDayStart = 0;
    private long ticksNeglected = 0;   // time spent needing a tend that it didn't get
    private int lastResetDay = -1;     // calendar day the daily tend allowance was last refilled
    private int tendsDue = 0;
    private boolean tendSched = false;
    private  boolean harvSched = false;

    private boolean dead = false;
    private boolean scheduled = false; // true while a tick chain for this incubator is queued in the clock

    public PlantIncubater() {}

    public void plantSeed(Seed seed, GameEventBus eventBus) {
        this.plant = seed.createPlant();

        this.plant.beginGrowth();
        this.ticksSinceLastTend = 0;
        this.ticksSinceDayStart = 0;
        this.ticksNeglected = 0;
        this.tendsDue = plant.getDailyMain();
        this.lastResetDay = -1; // first tick records the day without granting extra tends
        this.dead = false;
        // If the previous plant's tick chain is still alive (harvested + replanted within
        // one tick interval), reuse it. Scheduling again would make this incubator tick
        // twice as often, and every replant would stack another chain on top.
        if (!scheduled) {
            scheduled = true;
            eventBus.fire(new GameEvent<>(GameEventType.SCHEDULE_TICKABLE,
                    new ScheduleRequest(this, plant.getDelay())));
        }
    }

    @Override
    public long tick(GameTime time) {
        if (dead || plant == null) {
            scheduled = false; // chain ends here
            return -1;
        }

        ticksSinceLastTend += TEND_INTERVAL_TICKS;

        plant.tick();

        syncDay(time);

        // Only neglect counts toward death — not the hours where no tend was due
        if (needsTending()) ticksNeglected += TEND_INTERVAL_TICKS;
        if (ticksNeglected >= DEATH_GRACE_TICKS && !plant.isMatured()) {
            kill();
            scheduled = false;
            return -1;
        }

        return TEND_INTERVAL_TICKS;
    }

    /**
     * Refill the daily tend allowance when the calendar day has changed. Once today's tends
     * are used up the plant needs nothing until midnight, so the farmer can go home.
     * Called from tick() and by the farmer before checking, so a farmer arriving just after
     * midnight doesn't miss the refill while waiting for this incubator's next tick.
     */
    public void syncDay(GameTime time) {
        if (plant == null || time == null) return;
        if (lastResetDay == -1) {
            lastResetDay = time.day();
        } else if (time.day() != lastResetDay) {
            lastResetDay = time.day();
            tendsDue = plant.getDailyMain();
        }
    }

    public boolean tendto() {
        if (dead || plant == null) return false;
        if (!needsTending()) return false;
        tendsDue--;
        tendSched = false;
        ticksSinceLastTend = 0;
        ticksNeglected = 0;
        return true;
    }

    public void setTendSched(boolean tendSched){
        this.tendSched = tendSched;
    }

    public boolean isTendSched() {
        return tendSched;
    }

    public boolean needsTending() {
        return !dead && plant != null
                && ticksSinceLastTend >= plant.getDelay()
                && tendsDue > 0;
    }

    public boolean canHarvest() {
        return plant != null && plant.isMatured() && !harvSched;
    }

    public void setHarvSched(boolean sched){
        harvSched = sched;
    }

    public boolean isOverdue() {
        return ticksSinceLastTend > plant.getDelay();
    }

    // Assignment
    public void assign(Colonist farmer)  {
        this.assignedFarmer = farmer;
        FarmJob job = (FarmJob) farmer.getJob();
        job.assignInc(this);
    }
    public void unassign()                     {
        FarmJob job = (FarmJob) assignedFarmer.getJob();
        job.unassignInc(this);
        this.assignedFarmer = null;
    }
    public Colonist getAssignedFarmer()  { return assignedFarmer; }
    public boolean isAssigned()                { return assignedFarmer != null; }
    public boolean isAssignedTo(Colonist farmer) { return assignedFarmer == farmer; }

    public boolean isDead()  { return dead; }
    public boolean isEmpty() { return plant == null; }
    public Plant getPlant()  { return plant; }

    private void kill() {
        System.out.println("Skull emoji");
        dead  = true;
        plant = null;
    }

    public void clear() {

        plant = null;
        // Keep the farmer: the assignment is the player's choice (IncPanel) and FarmJob
        // still lists this incubator, so it will be replanted by the same farmer.
        tendSched = false;
        harvSched = false;
        ticksSinceLastTend = 0;
        ticksSinceDayStart = 0;
        tendsDue = 0;
        dead = false;
    }

    public boolean needsTendingToday() {
        return tendsDue >0;
    }

    /**
     * Minutes from {@code now} until this incubator next needs the farmer:
     * harvest, the next tend today, or (if today's tends are done) midnight.
     */
    public int getTimeTill(GameTime now) {
        if (plant == null) return 0;
        if (plant.isMatured()) return 0;
        int untilMature = (plant.getMATURE_AT() - plant.getProgress()) * (int) TEND_INTERVAL_TICKS;
        int untilNext;
        if (tendsDue > 0) {
            untilNext = (int) Math.max(0, plant.getDelay() - ticksSinceLastTend);
        } else {
            untilNext = (int) (DAY_TICKS - (now.hour() * 60L + now.minute()));
        }
        return Math.max(0, Math.min(untilMature, untilNext));
    }

    public boolean isHarvSched() {
        return harvSched;
    }
}