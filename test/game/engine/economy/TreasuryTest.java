package game.engine.economy;

import game.engine.Game;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.ProfessionRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TreasuryTest {

    private static Colonist colonist(Game game, String profession) {
        return game.getColony().getColonists().stream()
                .filter(c -> c.getProfession() == ProfessionRegistry.get(profession))
                .findFirst().orElseThrow();
    }

    @Test
    void startsWith1000PlayerCreditsAnd100PerColonist() {
        Game game = new Game();
        assertEquals(1000, game.getColony().getTreasury().getPlayerPool());
        for (Colonist c : game.getColony().getColonists()) assertEquals(100, c.getWallet().getBalance());
    }

    @Test
    void transferIsOneWayAndLimitedToThePool() {
        Treasury t = new Treasury(100);
        assertFalse(t.transferToIndustry(Industry.MINING, 101));
        assertTrue(t.transferToIndustry(Industry.MINING, 60));
        assertEquals(40, t.getPlayerPool());
        assertEquals(60, t.getBudget(Industry.MINING));
    }

    @Test
    void wagesComeFromTheIndustryFirstThenThePlayer() {
        Game game = new Game();
        Treasury t = new Treasury(10);
        Colonist miner = colonist(game, "Miner");
        t.transferToIndustry(Industry.MINING, 3); // pool 7, mining 3

        assertTrue(t.payWage(miner, 5));
        assertEquals(0, t.getBudget(Industry.MINING));
        assertEquals(5, t.getPlayerPool());
        assertEquals(105, miner.getWallet().getBalance());
    }

    @Test
    void industryCreditsOnlyPayThatIndustrysWages() {
        Game game = new Game();
        Treasury t = new Treasury(10);
        t.transferToIndustry(Industry.MINING, 10); // pool 0
        Colonist farmer = colonist(game, "Farmer");
        Colonist miner = colonist(game, "Miner");

        assertFalse(t.payWage(farmer, 5), "mining credits can't pay a farmer");
        assertEquals(100, farmer.getWallet().getBalance());
        assertTrue(t.payWage(miner, 5));
    }

    @Test
    void saleSharesGoToPlayerSellerAndIndustries() {
        Game game = new Game();
        Treasury t = new Treasury(0);
        Colonist trader = colonist(game, "Trader");
        t.applySale(600, SaleSplit.marketDefault(), trader, "Diamond");
        assertEquals(360, t.getPlayerPool());
        assertEquals(60, t.getBudget(Industry.MINING));
        assertEquals(120, t.getBudget(Industry.MANUFACTURING));
        assertEquals(160, trader.getWallet().getBalance());
    }

    @Test
    void raisesScaleWithTheBaseWage() {
        Game game = new Game();
        Treasury t = game.getColony().getTreasury();
        Colonist farmer = colonist(game, "Farmer");
        t.setWage(farmer.getProfession(), 8);
        assertEquals(Math.round(8 * farmer.getCareer().getPayMultiplier()), t.hourlyPay(farmer));
        t.setWage(farmer.getProfession(), 4);
        assertEquals(Math.round(4 * farmer.getCareer().getPayMultiplier()), t.hourlyPay(farmer));
    }
}
