package Game.Engine.Buildings;

import Game.Engine.Inventory.Items.Resources.Stone;
import Game.Engine.Inventory.Items.Resources.Wood;

public class Storage extends StorageFacility {

    public Storage() {

        super("Storage", 200000);

    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),5);
        addNeededRes(new Stone(),5);
    }

}
