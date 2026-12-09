package game.engine.economy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SaleSplitTest {

    @Test
    void cafeDefaultIs20PlayerAnd40BaristaAnd40Farming() {
        SaleSplit.Payout p = SaleSplit.cafeDefault().divide(10);
        assertEquals(2, p.player());
        assertEquals(4, p.seller());
        assertEquals(Map.of(Industry.FARMING, 4), p.industries());
    }

    @Test
    void marketDefaultIs80PlayerAnd10TraderAnd10Mining() {
        SaleSplit.Payout p = SaleSplit.marketDefault().divide(600);
        assertEquals(480, p.player());
        assertEquals(60, p.seller());
        assertEquals(Map.of(Industry.MINING, 60), p.industries());
    }

    @Test
    void roundingRemainderGoesToThePlayer() {
        SaleSplit.Payout p = SaleSplit.cafeDefault().divide(5); // a smoothie: 40% of 5 is 2
        assertEquals(2, p.seller());
        assertEquals(2, p.industries().get(Industry.FARMING));
        assertEquals(1, p.player());
    }

    @Test
    void playerCanAddIndustriesButSharesMustTotal100() {
        SaleSplit split = SaleSplit.marketDefault();
        assertFalse(split.set(80, 10, Map.of(Industry.MINING, 10, Industry.WOODCUTTING, 10)));
        assertEquals(80, split.getPlayerPct(), "refused: unchanged");

        assertTrue(split.set(70, 10, Map.of(Industry.MINING, 10, Industry.WOODCUTTING, 10)));
        SaleSplit.Payout p = split.divide(100);
        assertEquals(70, p.player());
        assertEquals(Map.of(Industry.MINING, 10, Industry.WOODCUTTING, 10), p.industries());
    }

    @Test
    void everyMarketPriceIsAMultipleOf10() {
        PriceList.all().forEach((item, price) ->
                assertTrue(price > 0 && price % 10 == 0, item.getSimpleName() + " costs " + price));
    }
}
