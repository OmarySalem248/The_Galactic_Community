package Game.Engine.Inventory;

import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Inventory.Items.Consumable.Food.Utopiberry;
import Game.Engine.Inventory.Items.Resources.CopperOre;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {

    @Test
    void addIsLimitedByWeight() {
        Inventory inv = new Inventory(20);           // copper ore weighs 6
        assertEquals(3, inv.add(new CopperOre(), 10));
        assertEquals(18, inv.getCurrentWeight());
        assertEquals(0, inv.add(new CopperOre(), 1));
    }

    @Test
    void addMergesIntoOneStack() {
        Inventory inv = new Inventory(100);
        inv.add(new Utopiberry(), 3);
        inv.add(new Utopiberry(), 4);
        assertEquals(1, inv.getStacks().size());
        assertTrue(inv.hasItem(new Utopiberry(), 7));
    }

    @Test
    void removeAndTakeFreeWeightAndDropEmptyStacks() {
        Inventory inv = new Inventory(100);
        inv.add(new Utopiberry(), 5);                // berries weigh 2
        assertFalse(inv.remove(new Utopiberry(), 6));
        assertTrue(inv.remove(new Utopiberry(), 2));
        assertEquals(6, inv.getCurrentWeight());

        ItemStack stack = inv.getStacks().getFirst();
        assertEquals(3, inv.take(stack, 10));
        assertEquals(0, inv.getCurrentWeight());
        assertTrue(inv.isEmpty());
    }

    @Test
    void snapshotIsAnIndependentCopy() {
        Inventory inv = new Inventory(100);
        inv.add(new Utopiberry(), 5);
        Inventory copy = inv.snapshot();
        inv.remove(new Utopiberry(), 5);
        assertTrue(copy.hasItem(new Utopiberry(), 5));
    }

    @Test
    void stacksCopyCanBeIteratedWhileAnotherThreadWrites() throws Exception {
        Inventory inv = new Inventory(1_000_000);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread writer = new Thread(() -> {
            for (int i = 0; i < 100_000; i++) {
                inv.add(i % 2 == 0 ? new Utopiberry() : new CopperOre(), 1);
                inv.remove(i % 2 == 0 ? new Utopiberry() : new CopperOre(), 1);
            }
        });
        Thread reader = new Thread(() -> {
            try {
                for (int i = 0; i < 100_000; i++) {
                    for (ItemStack s : inv.stacksCopy()) s.getItem();
                }
            } catch (Throwable t) {
                failure.set(t);
            }
        });
        writer.start();
        reader.start();
        writer.join();
        reader.join();
        assertNull(failure.get());
    }
}
