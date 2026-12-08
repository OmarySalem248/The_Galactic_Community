package game.engine.event.timeline;

/** How much a timeline entry matters, lowest first. MINUTE entries go to the advanced timeline. */
public enum Importance {
    MINUTE, PERSONAL, NOTABLE, IMPORTANT, URGENT;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
