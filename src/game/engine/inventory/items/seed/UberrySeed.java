package game.engine.inventory.items.seed;

import game.engine.inventory.items.plant.Plant;
import game.engine.inventory.items.plant.UberryPlant;
import game.engine.inventory.items.seed.Seed;

public class UberrySeed extends Seed {
    public UberrySeed() {

        super("UtopiBerry Seed", 1);

    }
    @Override
    public Plant createPlant() {
        return new UberryPlant(); // fresh instance every call
    }
}
