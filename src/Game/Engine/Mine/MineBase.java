package Game.Engine.Mine;

/** A space in the MineMap: either solid rock still to be mined, or a mined-out cave. */
public abstract class MineBase {

    protected final MineCoords coords;

    protected MineBase(MineCoords coords) {
        this.coords = coords;
    }

    public MineCoords getCoords() { return coords; }

    /** Cave tiles can be walked through; everything else has to be mined first. */
    public abstract boolean isCave();
}
