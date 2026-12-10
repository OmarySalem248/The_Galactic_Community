package game.engine.engineering;

/** The kinds of work an engineer can take on at their Engineering Hub. */
public enum Discipline {
    BUILD, SMELT, CRAFT;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
