package Game.Engine.Buildings;

import Game.Engine.Inventory.Items.Resources.Stone;
import Game.Engine.Inventory.Items.Resources.Wood;

public class Park extends Recreation {
    public Park() {
        super("Park", Integer.MAX_VALUE, 10, BuildingType.SOCIAL);
    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),10);
        addNeededRes(new Stone(),10);
    }

}
