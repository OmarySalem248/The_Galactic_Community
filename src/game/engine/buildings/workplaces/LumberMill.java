package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Woodcutter;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class LumberMill extends EmployingBuilding {
    public LumberMill() {

        super("LumberMill", 2, 500, BuildingType.WORKPLACE);

    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Woodcutter; }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),3);
        addNeededRes(new Stone(),3);

    }
}
