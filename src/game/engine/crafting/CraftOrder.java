package game.engine.crafting;

/**
 * The player's order to make {@code quantity} of a recipe at a workshop. Placed from the Swing
 * thread, worked on by engineers on clock threads, so synchronized.
 */
public class CraftOrder {

    private final Recipe recipe;
    private final int quantity;
    private int made = 0;
    private boolean cancelled = false;

    public CraftOrder(Recipe recipe, int quantity) {
        this.recipe = recipe;
        this.quantity = quantity;
    }

    public Recipe getRecipe() { return recipe; }
    public int getQuantity() { return quantity; }
    public synchronized int getMade() { return made; }
    public synchronized int remaining() { return quantity - made; }
    public synchronized boolean isOpen() { return !cancelled && made < quantity; }
    public synchronized void cancel() { cancelled = true; }

    public synchronized void addMade(int n) { made += n; }

    @Override
    public synchronized String toString() {
        return recipe.getName() + "  " + made + " / " + quantity + (cancelled ? " (cancelled)" : "");
    }
}
