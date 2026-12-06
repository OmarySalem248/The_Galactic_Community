package Game.Engine.Map.Tiles;

import Game.Engine.Environment.EnviroObject;
import Game.Engine.Environment.EnviroType;

/**
 * A colonist's memory of an environmental object, as it was when the tile was last in view.
 * Like BuildingSnapshot, it is only corrected when the colonist sees the tile again, so it can be stale
 * (e.g. a tree someone else has since felled).
 */
public record EnviroSnapshot(int id, String name, EnviroType type, Coords coords,
                             int health, int maxHealth, long observedTick) {

    public static EnviroSnapshot of(EnviroObject obj, Coords coords, long tick) {
        return new EnviroSnapshot(obj.getId(), obj.getName(), obj.getType(), coords,
                obj.getHealth(), obj.getMaxHealth(), tick);
    }
}
