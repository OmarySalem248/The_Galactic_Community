package game.engine.buildings;


import game.engine.buildings.recreation.Cafe;
import game.engine.buildings.workplaces.CraftsArea;
import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.workplaces.Factory;
import game.engine.buildings.workplaces.InternalMarket;
import game.engine.buildings.workplaces.Farm;
import game.engine.buildings.dwelling.House;
import game.engine.buildings.workplaces.LumberMill;
import game.engine.buildings.workplaces.Mine;
import game.engine.buildings.recreation.Park;
import game.engine.buildings.misc.Storage;
import game.engine.buildings.misc.Utopilab;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Every building the player can choose in the build menu. Add a constant here to make a building buildable;
 * the menu sorts it into a category from the building's own {@link Building#getCategory()}.
 */
public enum BuildableBuilding {
    HOUSE(House::new),
    FARM(Farm::new),
    LUMBER_MILL(LumberMill::new),
    MINE(Mine::new),
    ENGINEERING_HUB(EngineeringHub::new),
    CAFE(Cafe::new),
    PARK(Park::new),
    STORAGE(Storage::new),
    UTOPILAB(Utopilab::new),
    FACTORY(Factory::new),
    CRAFTS_AREA(CraftsArea::new),
    INTERNAL_MARKET(InternalMarket::new);

    private final Supplier<Building> factory;

    BuildableBuilding(Supplier<Building> factory) { this.factory = factory; }

    /** A fresh building of this kind, e.g. to hand to a new build project. */
    public Building create() { return factory.get(); }

    /** Fresh buildings of every buildable kind in the given category. */
    public static List<Building> inCategory(BuildCategory category) {
        List<Building> result = new ArrayList<>();
        for (BuildableBuilding b : values()) {
            Building building = b.create();
            if (building.getCategory() == category) result.add(building);
        }
        return result;
    }
}
