package Game.Engine.Buildings;

/** A building colonists visit in their free time (cafes, parks...). */
public abstract class Recreation extends Building {

    public Recreation(String name, int limit, int storage, BuildingType type) {
        super(name, limit, null, storage, type);
    }

    @Override
    public BuildCategory getCategory() { return BuildCategory.RECREATION; }
}
