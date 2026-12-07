package game.engine.colonist;

import game.engine.map.tiles.Tile;
import game.engine.time.GameTime;
/*
Physical representation of colonist, the shell that contains data in Colonist class and decision making in ActionManager
 */
public class ColonistAvatar {
    private final Colonist colonist;
    private Tile currentTile;
    private  ActionManager actionManager;

    private ColonistStatus status;

    public ColonistAvatar(Colonist colonist, Tile startingTile) {
        this.colonist    = colonist;
        this.currentTile = startingTile;
        this.status = new ColonistStatus(this);
    }

    public void setActionManager(ActionManager actionManager) {
        this.actionManager = actionManager;
    }

    public ColonistStatus getStatus(){
        return status;
    }

    public Colonist getColonist() { return colonist; }
    public Tile getCurrentTile()  { return currentTile; }

    public ActionManager getActionManager() {
        return actionManager;
    }

    public void tick(GameTime time) {
        actionManager.run(time,getCurrentTile());
        status.update(time);


    }
    public void setCurrentTile(Tile tile){

        this.currentTile = tile;
    }


}
