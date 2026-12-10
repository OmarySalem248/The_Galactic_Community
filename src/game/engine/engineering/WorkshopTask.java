package game.engine.engineering;

import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.workplaces.Workshop;
import game.engine.colonist.Colonist;
import game.engine.crafting.CraftOrder;

/**
 * One workshop order in a hub's smelting or crafting queue. At most one engineer works it at a time
 * ({@link #getClaimedBy()}); a blocked attempt puts it back with a retry tick ({@link #getNotBefore()}).
 * Change it only through the hub's synchronized methods (claim, release, finish); the fields are
 * volatile so the UI and the chosen engineer read them safely.
 */
public class WorkshopTask {

    private final EngineeringHub hub;
    private final Workshop workshop;
    private final CraftOrder order;
    private volatile Colonist claimedBy;
    private volatile long notBefore;

    public WorkshopTask(EngineeringHub hub, Workshop workshop, CraftOrder order) {
        this.hub = hub;
        this.workshop = workshop;
        this.order = order;
    }

    public EngineeringHub getHub() { return hub; }
    public Workshop getWorkshop() { return workshop; }
    public CraftOrder getOrder() { return order; }
    public Discipline getDiscipline() { return workshop.getDiscipline(); }

    public Colonist getClaimedBy() { return claimedBy; }
    public void setClaimedBy(Colonist c) { claimedBy = c; }

    /** Not to be picked up again before this tick (after an engineer found its inputs missing). */
    public long getNotBefore() { return notBefore; }
    public void setNotBefore(long tick) { notBefore = tick; }

    @Override
    public String toString() {
        return order + " at the " + workshop.getType();
    }
}
