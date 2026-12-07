package game.engine.buildings;

import game.engine.colonist.career.profession.Profession;

/** A building colonists of a matching profession are assigned to work at. */
public abstract class Workplace extends Building {

    public Workplace(String name, int limit, Class<? extends Profession> compatible, int storage) {
        this(name, limit, compatible, storage, BuildingType.WORKPLACE);
    }

    public Workplace(String name, int limit, Class<? extends Profession> compatible, int storage, BuildingType type) {
        super(name, limit, compatible, storage, type);
    }

    @Override
    public BuildCategory getCategory() { return BuildCategory.WORKPLACES; }
}
