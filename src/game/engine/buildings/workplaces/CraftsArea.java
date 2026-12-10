package game.engine.buildings.workplaces;

import game.engine.crafting.Recipe;
import game.engine.crafting.RecipeBook;
import game.engine.engineering.Discipline;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

import java.util.List;

/** Engineers make furniture here (tools later). */
public class CraftsArea extends Workshop {

    public CraftsArea() {
        super("Crafts Area", 500);
    }

    @Override
    public Discipline getDiscipline() { return Discipline.CRAFT; }

    @Override
    public List<Recipe> getRecipes() { return RecipeBook.CRAFTS_AREA; }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 100);
        addNeededRes(new Stone(), 20);
    }
}
