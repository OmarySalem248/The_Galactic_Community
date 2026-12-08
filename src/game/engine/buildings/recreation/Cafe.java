package game.engine.buildings.recreation;

import game.engine.buildings.Restaurant;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Barista;
import game.engine.inventory.items.consumable.food.Muffin;
import game.engine.inventory.items.consumable.food.PreparableCafe;
import game.engine.inventory.items.consumable.food.Smoothie;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

public class Cafe extends Restaurant {
    public Cafe() {
        super("Cafe", 5, 200, PreparableCafe.class);
        getMenu().add(new Muffin());
        getMenu().add(new Smoothie());
    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),100);
        addNeededRes(new Stone(),50);
    }

    @Override
    public boolean canAssign(Colonist c) {
        return c.getProfession() instanceof Barista;
    }
}
