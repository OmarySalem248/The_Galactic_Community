package game.engine.crafting;

import game.engine.inventory.items.furniture.WoodenChair;
import game.engine.inventory.items.furniture.WoodenTable;
import game.engine.inventory.items.ingots.CopperIngot;
import game.engine.inventory.items.ingots.GoldIngot;
import game.engine.inventory.items.ingots.IronIngot;
import game.engine.inventory.items.resources.CopperOre;
import game.engine.inventory.items.resources.GoldOre;
import game.engine.inventory.items.resources.IronOre;
import game.engine.inventory.items.resources.Wood;

import java.util.List;
import java.util.Map;

/** What each kind of workshop can make. Add a recipe to a list to make it available there. */
public final class RecipeBook {

    /** Factories smelt each ore into its ingot, one for one. */
    public static final List<Recipe> FACTORY = List.of(
            new Recipe(CopperIngot::new, Map.of(CopperOre.class, 1), 30),
            new Recipe(IronIngot::new, Map.of(IronOre.class, 1), 30),
            new Recipe(GoldIngot::new, Map.of(GoldOre.class, 1), 30));

    /** Crafts Areas make furniture. Tools go here too once skills exist. */
    public static final List<Recipe> CRAFTS_AREA = List.of(
            new Recipe(WoodenChair::new, Map.of(Wood.class, 10), 60),
            new Recipe(WoodenTable::new, Map.of(Wood.class, 20), 120));

    private RecipeBook() {}
}
