package game.engine.actions.colonistActions;

import game.engine.colonist.ActionManager;
import game.engine.colonist.Colonist;
import game.engine.map.tiles.Tile;

public abstract class ColonistAction {
    protected String name;
    protected  ActionManager colonistam;
    protected Colonist colonist;

    private Tile destination;

    public ColonistAction(String name,ActionManager colonist) {
        this.colonistam      = colonist;
        // Interactions are built without an ActionManager (they involve two colonists)
        this.colonist = colonistam != null ? colonistam.getColonist() : null;
        this.name = name;
        this.destination = null;
    }

    public String getName() {
        return name;
    }

    public void setName(String name){
        this.name = name;
    }

    /**
     * Executes the action in the context of the colony.
     * Returns true if successful.
     */
    public abstract boolean  execute();

    public Tile getDest() {
        return destination;
    }




    protected void setDes(Tile tile) {
        this.destination = tile;
    }
}
