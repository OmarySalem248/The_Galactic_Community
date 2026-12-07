package game.engine.buildings.dwelling;

import game.engine.buildings.Dwelling;

import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class House extends Dwelling{
    public House() {

        super("House", 5, 5, Integer.MAX_VALUE,null,2, 400);

    }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),5);
        addNeededRes(new Stone(),5);

    }


}
