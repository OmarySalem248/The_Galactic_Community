package game.engine.colonist.desires;

import game.engine.buildings.Building;
import game.engine.buildings.Dwelling;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.event.timeline.Importance;
import game.engine.inventory.Inventory;
import game.engine.map.tiles.BuildingSnapshot;
import game.engine.time.GameTime;

import java.util.EnumSet;
import java.util.Set;

/**
 * At home, a Utopian looks around (refreshing their memory of what's in it) and notes any furniture
 * the home is short of: one table per house, one chair per resident.
 */
public class HomeFurnishingNoticer implements Noticer {

    @Override
    public Set<NoticeTrigger> triggers() {
        return EnumSet.of(NoticeTrigger.ARRIVED_HOME, NoticeTrigger.HOME_CONTENTS_CHANGED);
    }

    @Override
    public void notice(ActionManager am, DesireSet desires, GameTime time) {
        Dwelling home = am.getColonist().getDwelling();
        Building here = am.getCurrentTile().getBuilding();
        if (home == null || here != home) return;
        BuildingSnapshot snap = FurnishHomeDesire.homeSnapshot(am);
        if (snap == null) return;
        snap.updateInventory(here.getInv(), time.tick()); // they're standing in it: they see what's there
        Inventory seen = snap.getInventory();

        for (FurnishHomeDesire.Want want : FurnishHomeDesire.HOME_WANTS) {
            String key = FurnishHomeDesire.keyFor(want);
            boolean short_ = FurnishHomeDesire.count(seen, want.piece()) < want.wanted(home.getResidentCount());
            if (!short_) {
                desires.remove(key);
                continue;
            }
            FurnishHomeDesire desire = new FurnishHomeDesire(want, time.tick());
            if (desires.add(desire, am, time.tick())) {
                am.record(Importance.PERSONAL, Category.OTHER, am.getColonist(), "would like " + desire.describe());
            }
        }
    }
}
