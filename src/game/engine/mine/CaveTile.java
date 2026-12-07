package game.engine.mine;

/** A mined-out mine tile. Miners walk through these freely. */
public class CaveTile extends MineBase {

    public CaveTile(MineCoords coords) {
        super(coords);
    }

    @Override
    public boolean isCave() { return true; }
}
