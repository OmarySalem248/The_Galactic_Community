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

        // Only if the building accepts this colonist and has room
        if (building.canAssign(colonist) && building.hasVacancy()) {
            colonist.unassignBuilding();
            colonist.assignBuilding(building);
            return true;
        }
        return false;
    }
}
