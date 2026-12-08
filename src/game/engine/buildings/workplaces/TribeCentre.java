package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.TribeLeader;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class TribeCentre extends EmployingBuilding {
    public TribeCentre(){
        super("Tribe Center", 1, 1000, BuildingType.GOVERNMENT);

    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof TribeLeader; }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),10);
        addNeededRes(new Stone(),10);
    }


}
