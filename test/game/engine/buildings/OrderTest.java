package game.engine.buildings;

import game.engine.buildings.recreation.Cafe;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.job.BaristaJob;
import game.engine.colonist.career.profession.ProfessionRegistry;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.consumable.food.Muffin;
import game.engine.inventory.items.consumable.food.Smoothie;
import game.engine.inventory.items.consumable.food.Utopiberry;
import game.engine.colonist.personality.Personality;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    private static Colonist colonist(String name, String profession) {
        return new Colonist(null, name, ProfessionRegistry.get(profession), 30, 1000, 1, 'F', new Personality());
    }

    private static int berries(Restaurant r) {
        return r.getInv().getByClass(Utopiberry.class).stream().mapToInt(s -> s.getQuantity()).sum();
    }

    @Test
    void customersGetTheMostFillingItemInStock() {
        Cafe cafe = new Cafe();
        Colonist customer = colonist("C", "Unemployed");
        assertNull(cafe.chooseFor(customer), "nothing in stock");
        cafe.getInv().add(new Utopiberry(), 3);
        assertInstanceOf(Smoothie.class, cafe.chooseFor(customer));
        cafe.getInv().add(new Utopiberry(), 4);
        assertInstanceOf(Muffin.class, cafe.chooseFor(customer));
    }

    @Test
    void placingTakesIngredientsAndCancellingGivesThemBack() {
        Cafe cafe = new Cafe();
        cafe.getInv().add(new Utopiberry(), 7);
        Colonist barista = colonist("B", "Barista");
        Order order = new Order(cafe, colonist("C", "Unemployed"), barista, new Muffin());

        cafe.placeOrder(order);
        assertEquals(3, berries(cafe));
        assertSame(order, ((BaristaJob) barista.getJob()).nextOrder());
        assertEquals(1, cafe.getOrders().size());

        assertTrue(order.cancel());
        assertEquals(7, berries(cafe), "not started: ingredients go back");
        assertFalse(order.startPreparing());
        assertNull(((BaristaJob) barista.getJob()).nextOrder(), "cancelled orders drop off the barista's list");
    }

    @Test
    void placingFailsWhenTheIngredientsHaveGone() {
        Cafe cafe = new Cafe();
        cafe.getInv().add(new Utopiberry(), 3);
        Order order = new Order(cafe, colonist("C", "Unemployed"), colonist("B", "Barista"), new Muffin());
        cafe.placeOrder(order);
        assertEquals(Order.State.CANCELLED, order.getState());
        assertEquals(3, berries(cafe));
    }

    @Test
    void handOverAndCancelCantBothWin() {
        Cafe cafe = new Cafe();
        cafe.getInv().add(new Utopiberry(), 8);
        Order served = new Order(cafe, colonist("C", "Unemployed"), colonist("B", "Barista"), new Muffin());
        cafe.placeOrder(served);
        assertTrue(served.startPreparing());
        assertTrue(served.ready());
        assertTrue(served.deliver());
        assertFalse(served.cancel());
        Item food = served.takeFood();
        assertInstanceOf(Muffin.class, food);
        assertNull(served.takeFood(), "only once");

        Order abandoned = new Order(cafe, colonist("D", "Unemployed"), colonist("B", "Barista"), new Muffin());
        cafe.placeOrder(abandoned);
        abandoned.startPreparing();
        abandoned.ready();
        assertTrue(abandoned.cancel());
        assertFalse(abandoned.deliver());
        assertEquals(1, cafe.getInv().getByClass(Muffin.class).getFirst().getQuantity(), "made food stays in the cafe");
    }
}
