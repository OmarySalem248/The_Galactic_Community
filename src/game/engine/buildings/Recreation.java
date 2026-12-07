package game.engine.buildings;

import java.util.EnumSet;
import java.util.Set;

/** A building colonists visit in their free time (cafes, parks...). */
public abstract class Recreation extends Building {

    /** Building types colonists look for in memory when seeking recreation (Cafe, Park). */
    public static final Set<BuildingType> TYPES = EnumSet.of(BuildingType.RESTRAUNT, BuildingType.SOCIAL);

    public Recreation(String name, int limit, int storage, BuildingType type) {
        super(name, limit, null, storage, type);
    }

    @Override
    public BuildCategory getCategory() { return BuildCategory.RECREATION; }
}
