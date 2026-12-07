package game.engine.government;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Leader;
import game.engine.Colony;

public abstract class Government {
    protected Colony colony;
    protected Colonist leader;
    protected Leader leadership;


    public Government(Colony colony, Colonist leader) {
        this.colony = colony;
        this.leader = leader;

    }


    public abstract GovernmentType getType();

    public abstract boolean setLeader(Colony colony);

    public abstract void assignJobs();

    public Colonist getLeader() {
        return leader;
    }
}
