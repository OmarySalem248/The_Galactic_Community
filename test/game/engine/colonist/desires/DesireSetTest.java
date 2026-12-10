package game.engine.colonist.desires;

import game.engine.actions.colonistActions.genericMacroActions.MacroAction;
import game.engine.buildings.BuildingType;
import game.engine.colonist.ActionManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The bucketed set, with desires whose blockers the test controls (no colonist needed). */
class DesireSetTest {

    /** A desire whose blocker, wantedness and urgency are set by the test. */
    static class Fake extends Desire {
        final String key;
        final int base;
        Blocker blocker = null;
        boolean wanted = true;
        int checks = 0;

        Fake(String key, int base) { super(0); this.key = key; this.base = base; }

        @Override public String key() { return key; }
        @Override public String describe() { return key; }
        @Override protected int baseUrgency() { return base; }
        @Override protected int growthPerDay() { return 10; }
        @Override public boolean stillWanted(ActionManager am) { return wanted; }
        @Override protected Blocker currentBlocker(ActionManager am) { checks++; return blocker; }
        @Override public MacroAction pursue(ActionManager am) { return null; }
    }

    @Test
    void mostUrgentReadyDesireComesFirstAndKeysAreUnique() {
        DesireSet set = new BucketedDesireSet();
        Fake low = new Fake("low", 10), high = new Fake("high", 30);
        assertTrue(set.add(low, null, 0));
        assertTrue(set.add(high, null, 0));
        assertFalse(set.add(new Fake("high", 99), null, 0), "same key: not noted twice");
        assertSame(high, set.best(null, 0));
        set.remove("high");
        assertSame(low, set.best(null, 0));
    }

    @Test
    void creditsBlockedDesireWakesOnlyOnceTheWalletReachesItsPrice() {
        DesireSet set = new BucketedDesireSet();
        Fake d = new Fake("table", 20);
        d.blocker = new Blocker.NeedsCredits(600);
        set.add(d, null, 0);
        assertNull(set.best(null, 0));

        int checks = d.checks;
        set.onWalletChanged(599, null, 0);
        assertEquals(checks, d.checks, "not even looked at below its price");

        d.blocker = null;
        set.onWalletChanged(600, null, 0);
        assertSame(d, set.best(null, 0));
    }

    @Test
    void buildingBlockedDesireWakesWhenThatTypeIsRemembered() {
        DesireSet set = new BucketedDesireSet();
        Fake d = new Fake("chair", 15);
        d.blocker = new Blocker.NeedsBuilding(BuildingType.MARKET);
        set.add(d, null, 0);

        int checks = d.checks;
        set.onBuildingRemembered(BuildingType.STORAGE, null, 0);
        assertEquals(checks, d.checks, "another type doesn't touch it");

        d.blocker = null;
        set.onBuildingRemembered(BuildingType.MARKET, null, 0);
        assertSame(d, set.best(null, 0));
    }

    @Test
    void failedDesireCoolsDownThenComesBack() {
        DesireSet set = new BucketedDesireSet();
        Fake d = new Fake("chair", 15);
        set.add(d, null, 0);
        assertSame(d, set.best(null, 0));
        d.failedAt(100, 360);
        assertNull(set.best(null, 200), "cooling down");
        assertSame(d, set.best(null, 460));
    }

    @Test
    void staleDesireIsDroppedWhenItReachesTheTop() {
        DesireSet set = new BucketedDesireSet();
        Fake d = new Fake("chair", 15);
        set.add(d, null, 0);
        d.wanted = false;
        assertNull(set.best(null, 0));
        assertFalse(set.has("chair"));
        assertTrue(set.all().isEmpty());
    }

    @Test
    void urgencyGrowsDailyAndReordersTheReadyQueue() {
        Desire table = new Fake("table", 20);
        assertEquals(20, table.urgency(0));
        assertEquals(20, table.urgency(1439));
        assertEquals(30, table.urgency(1440));
        assertEquals(250, table.urgency(1440L * 1000), "capped at the top of the battery scale");

        DesireSet set = new BucketedDesireSet();
        Fake old = new Fake("old", 10); // noticed at 0
        Fake fresh = new Fake("fresh", 25);
        set.add(old, null, 0);
        set.add(fresh, null, 0);
        assertSame(fresh, set.best(null, 0));
        // Two days on both grew by 20: fresh still leads (equal rates never reorder)
        assertSame(fresh, set.best(null, 2 * 1440));
    }
}
