package game.engine.inventory.items.consumable;

import game.engine.colonist.Colonist;

public interface Consumable {


    /** Apply effect to the colonist who consumed this item. */
    void consume(Colonist colonist);

    int getTime();
}
