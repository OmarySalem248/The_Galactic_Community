package game.engine.colonist.memory.search;

import game.engine.inventory.Inventory;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.map.tiles.Coords;

public class FakeSearch extends Search{
    public FakeSearch(int quantity, Coords origin, Coords dest) {
        super(quantity, origin, dest);
    }

    @Override
    public float getSuitability(Inventory inv) {
        return 0;
    }

    @Override
    public boolean matches(Item item) {
        return false;
    }

    @Override
    public String describe() {
        return "Fake";
    }

    @Override
    public ItemStack bestMatch(Inventory target) {
        return null;
    }
}
