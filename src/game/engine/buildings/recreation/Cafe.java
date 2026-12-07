package game.engine.buildings.recreation;

import game.engine.buildings.BuildingType;
import game.engine.buildings.Recreation;

import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class Cafe extends Recreation {
    public Cafe() {

        super("Cafe", Integer.MAX_VALUE, 200, BuildingType.RESTRAUNT);

    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),100);
        addNeededRes(new Stone(),50);


    }
}
