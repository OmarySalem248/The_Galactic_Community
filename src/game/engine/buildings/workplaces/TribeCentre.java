package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.Workplace;

import game.engine.colonist.career.profession.TribeLeader;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class TribeCentre extends Workplace {
    public TribeCentre(){
        super("Tribe Center", 1, TribeLeader.class, 1000, BuildingType.GOVERNMENT);

    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),10);
        addNeededRes(new Stone(),10);
    }


}
