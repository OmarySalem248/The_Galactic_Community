package game.engine.actions.colonyActions;

import game.engine.buildings.EmployingBuilding;
import game.engine.Colony;
import game.engine.colonist.Colonist;

public class AssignAction extends ColonyAction{
    private Colonist colonist;
    private EmployingBuilding building;

    public AssignAction(Colonist colonist, EmployingBuilding building) {
        super("Assign " + colonist.getName() + " to " + (building == null ? "None" : building.getName()));
        this.colonist = colonist;
        this.building = building;
    }

    @Override
    public boolean execute(Colony colony) {
        // Unassign if null
        if (building == null) {
            colonist.unassignBuilding();
            return true;
        }

        // Only if the building accepts this colonist, has room, and 24 hours of their pay can be covered
        if (building.canAssign(colonist) && building.hasVacancy() && canPay(colony)) {
            colonist.unassignBuilding();
            colonist.assignBuilding(building);
            return true;
        }
        return false;
    }

    /** The industry budget and player pool together hold 24 hours of this colonist's pay. */
    private boolean canPay(Colony colony) {
        return colony.getTreasury().canCover(colonist, HIRING_HOURS);
    }

    public static final int HIRING_HOURS = 24;
}
