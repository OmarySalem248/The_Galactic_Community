package game.engine.buildings.workplaces;

import game.engine.buildings.Workplace;

import game.engine.colonist.career.profession.Miner;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class Mine extends Workplace {
    public Mine() {

        super("Mine", 2, Miner.class, 500);

    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),2);
        addNeededRes(new Stone(),5);
    }

}
