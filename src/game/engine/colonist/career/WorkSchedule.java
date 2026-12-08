package game.engine.colonist.career;

import game.engine.time.GameTime;

/**
 * A colonist's weekly timetable: for each weekday (0-6, as {@link GameTime#weekday()}),
 * working hours [start, end), or none. Each colonist has their own copy, so it can be
 * changed per colonist; it's reset to the profession's default when the profession changes.
 */
public class WorkSchedule {

    private final int[] start = new int[7];
    private final int[] end = new int[7]; // start == end: day off

    public static WorkSchedule none() { return new WorkSchedule(); }

    public static WorkSchedule everyDay(int startHour, int endHour) {
        WorkSchedule s = new WorkSchedule();
        for (int d = 0; d < 7; d++) s.set(d, startHour, endHour);
        return s;
    }

    /** Weekdays 1-5. */
    public static WorkSchedule weekdays(int startHour, int endHour) {
        WorkSchedule s = new WorkSchedule();
        for (int d = 1; d <= 5; d++) s.set(d, startHour, endHour);
        return s;
    }

    /** Work from {@code startHour} until (not including) {@code endHour} on {@code weekday}. */
    public synchronized void set(int weekday, int startHour, int endHour) {
        if (startHour < 0 || endHour > 24 || startHour > endHour) {
            throw new IllegalArgumentException("bad hours " + startHour + "-" + endHour);
        }
        start[weekday] = startHour;
        end[weekday] = endHour;
    }

    public synchronized void clear(int weekday) { start[weekday] = end[weekday] = 0; }

    public synchronized boolean isWorkTime(GameTime time) {
        int d = time.weekday();
        return time.hour() >= start[d] && time.hour() < end[d];
    }

    public synchronized int getStart(int weekday) { return start[weekday]; }
    public synchronized int getEnd(int weekday)   { return end[weekday]; }
}
