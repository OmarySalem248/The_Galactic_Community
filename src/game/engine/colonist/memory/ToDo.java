package game.engine.colonist.memory;

import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;

public class ToDo {
    private Tile where;

    private GameTime time;

    private TodoType type;

    public ToDo(Tile where, GameTime time, TodoType type){
        this.where = where;
        this.time = time;
        this.type = type;
    }

    public TodoType getType() {
        return type;
    }

    public GameTime getTime() {
        return time;
    }

    public Tile getDes() {
        return where;
    }
}
