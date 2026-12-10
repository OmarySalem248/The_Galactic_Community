package game.engine.buildings.workplaces;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Smelter;
import game.engine.crafting.Recipe;
import game.engine.crafting.RecipeBook;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

import java.util.List;

/** Smelters turn ores into ingots here. */
public class Factory extends Workshop {

    public Factory() {
        super("Factory", 2, 500);
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Smelter; }

    @Override
    public List<Recipe> getRecipes() { return RecipeBook.FACTORY; }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 60);
        addNeededRes(new Stone(), 120);
    }
}
