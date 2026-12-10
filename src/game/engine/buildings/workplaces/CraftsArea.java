package game.engine.buildings.workplaces;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Craftsman;
import game.engine.crafting.Recipe;
import game.engine.crafting.RecipeBook;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

import java.util.List;

/** Craftsmen make furniture here (tools later). */
public class CraftsArea extends Workshop {

    public CraftsArea() {
        super("Crafts Area", 2, 500);
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Craftsman; }

    @Override
    public List<Recipe> getRecipes() { return RecipeBook.CRAFTS_AREA; }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 100);
        addNeededRes(new Stone(), 20);
    }
}
