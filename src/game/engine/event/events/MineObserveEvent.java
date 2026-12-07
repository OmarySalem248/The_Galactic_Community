package game.engine.event.events;

import game.engine.colonist.memory.MineMemory;
import game.engine.mine.MineCoords;

/** A miner at {@code at} looks around; the MineMap writes what they see into {@code memory}. */
public record MineObserveEvent(MineCoords at, MineMemory memory) {
}
