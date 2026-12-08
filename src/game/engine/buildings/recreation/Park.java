package game.engine.buildings.recreation;

import game.engine.buildings.Building;
import game.engine.buildings.BuildingType;

import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class Park extends Building {
    public Park() {
        super("Park", 10, BuildingType.SOCIAL);
    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),10);
        addNeededRes(new Stone(),10);
    }

}
