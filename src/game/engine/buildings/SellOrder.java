package game.engine.buildings;

import game.engine.inventory.items.Item;

/**
 * The player's order to sell {@code quantity} of an item at the Exomarket. Placed from the Swing
 * thread, worked on by traders on clock threads, so synchronized.
 */
public class SellOrder {

    private final Class<? extends Item> itemClass;
    private final int quantity;
    private int sold = 0;
    private boolean cancelled = false;

    public SellOrder(Class<? extends Item> itemClass, int quantity) {
        this.itemClass = itemClass;
        this.quantity = quantity;
    }

    public Class<? extends Item> getItemClass() { return itemClass; }
    public int getQuantity() { return quantity; }
    public synchronized int getSold() { return sold; }
    public synchronized int remaining() { return quantity - sold; }
    public synchronized boolean isOpen() { return !cancelled && sold < quantity; }
    public synchronized void cancel() { cancelled = true; }

    public synchronized void addSold(int n) { sold += n; }

    @Override
    public synchronized String toString() {
        return itemClass.getSimpleName() + "  " + sold + " / " + quantity + (cancelled ? " (cancelled)" : "");
    }
}
