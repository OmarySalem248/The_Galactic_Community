package game.engine.buildings.workplaces;

import game.engine.buildings.Workplace;

import game.engine.colonist.career.profession.Woodcutter;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class LumberMill extends Workplace {
    public LumberMill() {

        super("LumberMill", 2, Woodcutter.class, 500);

    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),3);
        addNeededRes(new Stone(),3);

    }
}
