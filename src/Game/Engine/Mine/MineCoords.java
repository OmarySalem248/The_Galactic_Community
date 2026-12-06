package Game.Engine.Mine;

import java.util.List;

/** A position in the MineMap. z is the depth (level z + 1). */
public record MineCoords(int x, int y, int z) {

    public static final MineCoords DOWN = new MineCoords(0, 0, 1);

    public MineCoords plus(MineCoords d) {
        return new MineCoords(x + d.x, y + d.y, z + d.z);
    }

    public MineCoords minus(MineCoords o) {
        return new MineCoords(x - o.x, y - o.y, z - o.z);
    }

    /** The six tiles sharing a face with this one (no diagonals). */
    public List<MineCoords> neighbours() {
        return List.of(
                new MineCoords(x + 1, y, z), new MineCoords(x - 1, y, z),
                new MineCoords(x, y + 1, z), new MineCoords(x, y - 1, z),
                new MineCoords(x, y, z + 1), new MineCoords(x, y, z - 1));
    }

    public boolean isNextTo(MineCoords o) {
        return Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z) == 1;
    }
}
