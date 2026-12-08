package game.engine.buildings;

import game.engine.inventory.items.consumable.food.Preparable;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.RestaurantPanel;

/** A building that serves food from a player-editable {@link Menu}. */
public abstract class Restaurant extends EmployingBuilding {

    private final Menu menu;

    /** @param menuKind what may go on the menu, e.g. PreparableCafe.class */
    public Restaurant(String name, int limit, int storage, Class<? extends Preparable> menuKind) {
        super(name, limit, storage, BuildingType.RESTRAUNT);
        this.menu = new Menu(menuKind);
    }

    public Menu getMenu() { return menu; }

    @Override
    public BuildingStatPanel buildPanel() {
        return new RestaurantPanel(this);
    }
}
