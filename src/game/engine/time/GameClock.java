package game.engine.time;

import game.engine.colonist.ColonistAvatar;
import game.engine.map.GameMap;
import game.engine.Game;

import javax.swing.Timer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * GameClock.java
 * Drives the real-time simulation.
 * Each tick = 1 in-game minute.
 * Scheduled Tickables run only when due (TickScheduler), avatars run every tick,
 * TickListeners (UI/observers) fire last.
 */
public class GameClock {

    private static final int TICK_MS = 50; // real ms per in-game tick — tweak freely

    private final GameMap map;

    private int weekday;
    private long tick;
    private int ticc;

    private final List<TickListener> listeners = new ArrayList<>();
    private final TickScheduler scheduler = new TickScheduler();

    private int minute = 0;
    private int hour = 8;
    private int day  = 1;

    private final ExecutorService pool = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors()
    );
    private Game game;

    private final Timer timer;

    public GameClock(Game game) {
        this.game = game;
        this.map  = game.getMap();
        this.tick = 0;
        this.ticc = 0;
        this.timer = new Timer(TICK_MS, e -> tick());
    }

    /**
     * Run at {@code multiplier} times the base speed (1 = base). Always derived from TICK_MS, so
     * changing TICK_MS rescales every speed button; rounded to whole ms, the Swing Timer's resolution.
     */
    public void setSpeedMultiplier(int multiplier) {
        int delay = (int) Math.max(1, Math.round(TICK_MS / (double) Math.max(1, multiplier)));
        timer.setDelay(delay);
        timer.setInitialDelay(delay);
    }

    public void start()    { timer.start(); }
    public void stop()     { timer.stop();  }
    public boolean isRunning() { return timer.isRunning(); }
    public GameMap getMap()    { return map; }
    public void tickOnce() { tick(); }
    public int getHour()   { return hour; }
    public int getDay()    { return day; }
    public int getWeekday() { return day % 7; }
    public int getMinute() { return minute; }
    public long getTick()  { return tick; }
    public int getTicc()   { return ticc; }

    /** The current game time, for stamping things that happen outside a tick. */
    public GameTime now() {
        return new GameTime(minute, hour, day, getWeekday(), ticc);
    }

    public void addTickListener(TickListener l) { listeners.add(l); }

    public void removeTickListener(TickListener l) { listeners.remove(l); }

    public void schedule(Tickable target, long delay) {
        scheduler.schedule(target, tick, delay);
    }

    private void tick() {
        tick++;
        ticc++;
        minute++;
        if (minute >= 60) { minute = 0; hour++; }
        if (hour   >= 24) { hour   = 0; day++;  }
        GameTime time = new GameTime(minute, hour, day, getWeekday(), ticc);
        game.getMap().updateTime(time);

        // Only run scheduled Tickables that are actually due this tick
        scheduler.runDue(tick, time);

        // Build conflict graph — group colonists that could interact or
        // race for the same resource onto the same thread
        List<ColonistAvatar> avatars = map.getAvatars();
        ConflictGraph graph = new ConflictGraph(avatars);

        // Dispatch each conflict group as a single task
        // — colonists within a group run sequentially (safe, no races)
        // — groups themselves run in parallel (fully independent)
        // Shared across the parallel groups, so it must be thread-safe
        Set<ColonistAvatar> done = ConcurrentHashMap.newKeySet();
        List<Future<?>> tasks = new ArrayList<>();
        for (List<ColonistAvatar> group : graph.getGroups()) {
            tasks.add(pool.submit(() -> {
                for (ColonistAvatar avatar : group) {
                    if (done.add(avatar)) avatar.tick(time);
                }
            }));
        }

        // Wait for all groups to finish
        for (Future<?> f : tasks) {
            try { f.get(); } catch (Exception e) { e.printStackTrace(); }
        }

        for (TickListener l : listeners) l.onTick(time);
    }
}