package game.engine.event.timeline;

/**
 * What area of a colonist's life a timeline entry is about; the timeline panels get a tick box per
 * constant, so a new category only needs a constant here and the actions that should use it.
 * OTHER is the default for anything not (yet) given one.
 */
public enum Category {
    JOB, SOCIAL, HEALTH, OTHER;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
