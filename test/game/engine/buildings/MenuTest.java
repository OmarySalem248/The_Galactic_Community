package game.engine.buildings;

import game.engine.buildings.recreation.Cafe;
import game.engine.inventory.items.consumable.food.Muffin;
import game.engine.inventory.items.consumable.food.Smoothie;
import game.engine.inventory.items.consumable.food.Utopiberry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MenuTest {

    @Test
    void cafeMenuStartsWithMuffinAndSmoothieStockedForTwoEach() {
        Menu menu = new Cafe().getMenu();
        assertTrue(menu.contains(new Muffin()));
        assertTrue(menu.contains(new Smoothie()));
        // 2 muffins x 4 berries + 2 smoothies x 3 berries
        assertEquals(14, menu.ingredientTargets().get(Utopiberry.class));
    }

    @Test
    void servingsNeverGoBelowTwo() {
        Menu menu = new Cafe().getMenu();
        menu.setServings(new Muffin(), 0);
        assertEquals(Menu.MIN_SERVINGS, menu.entries().getFirst().servings());
        menu.setServings(new Muffin(), 5);
        assertEquals(5 * 4 + 2 * 3, menu.ingredientTargets().get(Utopiberry.class));
    }

    @Test
    void removingAnItemDropsItsIngredients() {
        Menu menu = new Cafe().getMenu();
        menu.remove(new Muffin());
        assertEquals(6, menu.ingredientTargets().get(Utopiberry.class));
        menu.remove(new Smoothie());
        assertTrue(menu.ingredientTargets().isEmpty());
        assertTrue(menu.add(new Muffin()));
        assertFalse(menu.add(new Muffin()), "no duplicates");
    }
}
