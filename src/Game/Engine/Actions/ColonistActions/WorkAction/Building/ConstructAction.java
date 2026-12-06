package Game.Engine.Actions.ColonistActions.WorkAction.Building;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Buildings.EngineeringHub;
import Game.Engine.Buildings.Projects.BuildingProject;
import Game.Engine.Buildings.Projects.Progress;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Event.BuildingCompletedEvent;
import Game.Engine.Event.GameEvent;
import Game.Engine.Event.GameEventType;

/**
 * Puts one tick of work into a building project while standing on its site.
 * Finishes when the project is done (or no longer being built); the builder that
 * completes it fires BUILDING_COMPLETED so the building gets placed on the map.
 */
public class ConstructAction extends MicroAction {

    private final BuildingProject project;
    private final EngineeringHub hub;

    public ConstructAction(ActionManager colonist, BuildingProject project, EngineeringHub hub) {
        super("Construct", colonist);
        this.project = project;
        this.hub = hub;
    }

    @Override
    public boolean execute() {
        if (project.getProgress() != Progress.BUILDING) return true;
        if (!colonistam.getCurrentTile().sameCoords(project.getTargetTile())) return true; // moved off site

        boolean finished = project.doWork(colonist.getProductivity());
        colonist.modEnergy(-1);
        setName("Building " + project.getName() + " (" + project.getWorkProgress() + "%)");

        if (finished) {
            colonistam.getEventBus().fire(new GameEvent<>(GameEventType.BUILDING_COMPLETED,
                    new BuildingCompletedEvent(project, hub)));
            return true;
        }
        return false;
    }
}
