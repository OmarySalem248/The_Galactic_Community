package game.engine.colonist.career.job;

import game.engine.map.tiles.Coords;
import game.engine.map.tiles.Tile;

public abstract class Job {
    private Tile location;

    public void setLocation(Tile location){
        this.location = location;
    }
    public Tile getLoc() {
        return location;
    }
    public Coords getLocCoords() {
        return location.getCoords();
    }
}
