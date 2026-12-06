package Game.Engine.Buildings;

import Game.Engine.Inventory.Items.Resources.Stone;
import Game.Engine.Inventory.Items.Resources.Wood;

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
