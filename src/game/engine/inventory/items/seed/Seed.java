package game.engine.inventory.items.seed;

import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemType;
import game.engine.inventory.items.plant.Plant;

public abstract class Seed extends Item {
    private Plant plant;
    public Seed(String name, float weight) {
        super(name, weight, ItemType.SEED);

    }
    public abstract Plant createPlant();

    public Plant getPlant(){
        return plant;
    }
}
