package game.engine.event.timeline;

import game.engine.colonist.Colonist;
import game.engine.time.GameTime;

/** One thing a colonist did; the data of a TIMELINE event. {@code time} is null before the first tick. */
public record TimelineEntry(GameTime time, Importance importance, Category category, Colonist colonist, String text) {

    @Override
    public String toString() {
        String when = time == null ? "--" : String.format("D%d %02d:%02d", time.day(), time.hour(), time.minute());
        return when + "  " + colonist.getName() + " " + text;
    }
}
