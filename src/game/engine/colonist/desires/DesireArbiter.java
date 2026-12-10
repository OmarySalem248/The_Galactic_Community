package game.engine.colonist.desires;

import game.engine.colonist.Colonist;

/**
 * Decides, off duty, between going after a desire and recreation. One place to tweak the rule
 * (personality weighting, mood...) without touching ActionManager.
 */
public class DesireArbiter {

    /** Recreation wins while their social battery (raw points) is above the desire's urgency. */
    public boolean prefersDesire(Desire desire, Colonist colonist, long now) {
        return desire.urgency(now) >= colonist.getSocialBattery();
    }
}
