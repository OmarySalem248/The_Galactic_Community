package game.engine.economy;

/**
 * An industry with its own wage budget. Credits paid into an industry's budget can only pay the
 * wages of colonists whose profession belongs to it; the player can't take them back out.
 */
public enum Industry {
    FARMING, BUILDING, WOODCUTTING, MINING, MANUFACTURING;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
