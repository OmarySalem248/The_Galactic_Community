package game.engine.buildings.workplaces;

import game.engine.crafting.Recipe;
import game.engine.crafting.RecipeBook;
import game.engine.engineering.Discipline;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

import java.util.List;

/** Engineers smelt ores into ingots here. */
public class Factory extends Workshop {

    public Factory() {
        super("Factory", 500);
    }

    @Override
    public Discipline getDiscipline() { return Discipline.SMELT; }

    @Override
    public List<Recipe> getRecipes() { return RecipeBook.FACTORY; }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 60);
        addNeededRes(new Stone(), 120);
    }
}
