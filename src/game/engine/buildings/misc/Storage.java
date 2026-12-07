package game.engine.buildings.misc;

import game.engine.buildings.StorageFacility;

import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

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
