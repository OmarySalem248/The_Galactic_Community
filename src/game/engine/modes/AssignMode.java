package game.engine.modes;

import game.engine.colonist.Colonist;

/**
 * Tracks global assign mode state: the next building clicked on the map becomes this colonist's workplace.
 * Held on Game, like BuildMode.
 */
public class AssignMode {

    private boolean active = false;
    private Colonist colonist = null;

    public void enter(Colonist colonist) {
        this.active   = true;
        this.colonist = colonist;
    }

    public void exit() {
        this.active   = false;
        this.colonist = null;
    }

    public boolean isActive()      { return active; }
    public Colonist getColonist()  { return colonist; }
}
