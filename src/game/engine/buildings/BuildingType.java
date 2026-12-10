package game.engine.buildings;

import java.util.EnumSet;
import java.util.Set;

public enum BuildingType {
    WORKPLACE,
    STORAGE,
    RESTRAUNT,
    SOCIAL,
    DWELLING,
    GOVERNMENT,
    LAB,
    /** Internal Markets: where Utopians go to buy goods. The Exomarket is a plain WORKPLACE (Utopians can't buy there). */
    MARKET;

    /** Types colonists look for in memory when seeking recreation (Cafe, Park), employing or not. */
    public static final Set<BuildingType> RECREATION = EnumSet.of(RESTRAUNT, SOCIAL);
}
