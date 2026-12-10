package game.engine.colonist.desires;

import game.engine.buildings.BuildingType;

/**
 * What's stopping a {@link Desire} from being pursued right now. A {@link DesireSet} files each
 * desire by its blocker so it's only looked at again when that blocker could have cleared.
 * New kinds can be added freely: a set that doesn't know a kind re-checks it on every decision.
 */
public interface Blocker {

    /** They don't know of a building of this type yet (e.g. no market remembered). */
    record NeedsBuilding(BuildingType type) implements Blocker {}

    /** Their wallet holds less than this. */
    record NeedsCredits(int credits) implements Blocker {}

    /** Tried recently and it didn't work out; leave it until this tick. */
    record Cooldown(long untilTick) implements Blocker {}
}
