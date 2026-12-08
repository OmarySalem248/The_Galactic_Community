package game.engine.actions.interactions;

import game.engine.actions.colonistActions.genericMacroActions.MacroAction;
import game.engine.colonist.Colonist;
import game.engine.relationships.Relationship;
import game.engine.relationships.RelationshipSet;

public abstract class InteractAction  extends MacroAction {

    protected final Colonist c1;
    protected final Colonist c2;
    protected final Relationship rel1;
    protected final Relationship rel2;
    protected final int duration; // in ticks
    protected int ticksElapsed = 0;

    public InteractAction(Colonist c1, Colonist c2, int duration) {
        super("interact", null);
        this.c1       = c1;
        this.c2       = c2;
        this.duration = duration;

        // Look up or create relationships internally
        this.rel1 = getOrCreate(c1, c2);
        this.rel2 = getOrCreate(c2, c1);
    }

    private static final Object CLAIM_LOCK = new Object();

    /**
     * Atomically reserve both colonists for this interaction, so a pair only ever has one
     * conversation going (both used to start their own, doubling the effect). The reservation
     * simply expires after the duration, so an interaction cut short can't leave anyone stuck.
     * Safe across clock threads: neighbours on different threads may both try at once.
     * Either one having an empty social battery stops it, unless they are close companions.
     * @return true if both were free and are now reserved
     */
    public boolean claim(long now) {
        synchronized (CLAIM_LOCK) {
            if (c1.isInteractingAt(now) || c2.isInteractingAt(now)) return false;
            if (!c1.canInteractWith(c2) || !c2.canInteractWith(c1)) return false;
            if (!rel1.canQueue(this, now) || !rel2.canQueue(this, now)) return false;
            c1.setInteractingUntil(now + duration);
            c2.setInteractingUntil(now + duration);
            rel1.recordInteraction(now);
            rel2.recordInteraction(now);
            return true;
        }
    }

    /** Ticks before the same pair can have this interaction again; the relationship scales it. */
    public abstract int baseCooldown();

    /** The action queue runs execute(); an interaction advances one tick per call. */
    @Override
    public boolean execute() {
        return tick();
    }

    /** Interactions have no micro actions. */
    @Override
    public void updateQueue() {}

    /** Called each tick — returns true when complete. */
    public boolean tick() {
        onTick();
        int cost = batteryCostPerTick();
        c1.drainSocialBattery(cost);
        c2.drainSocialBattery(cost);
        ticksElapsed++;
        if (ticksElapsed >= duration) {
            onComplete();
            return true;
        }
        return false;
    }

    /** Social battery each participant loses per tick of this interaction. */
    protected abstract int batteryCostPerTick();

    /** Partial effects applied each tick. */
    protected abstract void onTick();

    /** Final resolution when duration is reached. */
    protected abstract void onComplete();

    private Relationship getOrCreate(Colonist owner, Colonist other) {
        RelationshipSet rels = owner.getRelationships();
        synchronized (rels) { // same lock as RelationshipSet's methods: get-then-add is atomic
            Relationship rel = rels.get(other.getName());
            if (rel == null) {
                rel = new Relationship(owner, other, "None");
                rels.addRelationship(rel);
            }
            return rel;
        }
    }
}