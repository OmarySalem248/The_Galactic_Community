package Game.Engine.Colonist.Memory.Search;

import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.Item;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.Coords;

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
