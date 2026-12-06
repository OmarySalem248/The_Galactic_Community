package Game.Engine.Buildings;

/** A building whose inventory holds the colony's goods. */
public abstract class StorageFacility extends Building {

    public StorageFacility(String name, int storage) {
        super(name, Integer.MAX_VALUE, null, storage, BuildingType.STORAGE);
    }

    @Override
    public BuildCategory getCategory() { return BuildCategory.MISC; }
}
