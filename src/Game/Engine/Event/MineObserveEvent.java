package Game.Engine.Event;

import Game.Engine.Colonist.Memory.MineMemory;
import Game.Engine.Mine.MineCoords;

/** A miner at {@code at} looks around; the MineMap writes what they see into {@code memory}. */
public record MineObserveEvent(MineCoords at, MineMemory memory) {
}
