package game.engine.buildings;

/** A building whose inventory holds the colony's goods. */
public abstract class StorageFacility extends Building {

    public StorageFacility(String name, int storage) {
        super(name, storage, BuildingType.STORAGE);
    }
}
