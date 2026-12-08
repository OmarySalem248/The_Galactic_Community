package game.engine.buildings.recreation;

import game.engine.buildings.Building;
import game.engine.buildings.BuildingType;

import game.engine.buildings.EmployingBuilding;
import game.engine.colonist.Colonist;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class Cafe extends EmployingBuilding {
    public Cafe() {

        super("Cafe", 5,200, BuildingType.RESTRAUNT);

    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),100);
        addNeededRes(new Stone(),50);


    }

    @Override
    public boolean canAssign(Colonist c) {
        return false;
    }
}
