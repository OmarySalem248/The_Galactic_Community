package game.engine.colonist.career;

import game.engine.time.GameTime;

/**
 * A colonist's weekly timetable: for each weekday (0-6, as {@link GameTime#weekday()}) and hour
 * (0-23), whether they work. Each colonist has their own copy, so it can be changed per colonist
 * (the Advanced Stats grid); it's reset to the profession's default when the profession changes.
 * Edited on the Swing thread, read on clock threads, hence synchronized.
 */
public class WorkSchedule {

    private final boolean[][] hours = new boolean[7][24];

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
        for (int h = startHour; h < endHour; h++) hours[weekday][h] = true;
    }

    public synchronized void clear(int weekday) {
        java.util.Arrays.fill(hours[weekday], false);
    }

    public synchronized void setHour(int weekday, int hour, boolean working) {
        hours[weekday][hour] = working;
    }

    public synchronized boolean isWorking(int weekday, int hour) {
        return hours[weekday][hour];
    }

    public synchronized boolean isWorkTime(GameTime time) {
        return hours[time.weekday()][time.hour()];
    }
}
