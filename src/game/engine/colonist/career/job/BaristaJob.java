package game.engine.colonist.career.job;

import game.engine.buildings.Order;

import java.util.ArrayList;
import java.util.List;

/** A barista's orders, oldest first. Added from the customer's thread (via the event bus), read on the barista's. */
public class BaristaJob extends Job {

    private final List<Order> orders = new ArrayList<>();

    public synchronized void addOrder(Order order) { orders.add(order); }

    /** Oldest order still to be made or handed over; finished and cancelled ones are dropped. */
    public synchronized Order nextOrder() {
        orders.removeIf(o -> !o.isOpen());
        return orders.isEmpty() ? null : orders.getFirst();
    }

    public synchronized boolean hasOpenOrders() { return nextOrder() != null; }
}
