package Game.Engine.Actions.ColonistActions.WorkAction.Building.BuildMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Buildings.EngineeringHub;
import Game.Engine.Buildings.Projects.BuildingProject;
import Game.Engine.Buildings.Projects.Progress;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Event.BuildingCompleteEvent;
import Game.Engine.Event.GameEvent;
import Game.Engine.Event.GameEventType;

/**
 * Work on a building project at its site, one unit of work per tick, until it's finished.
 * Stops early if the builder isn't on the site or the project is no longer being built.
 * The builder that finishes the work completes the project and has the building placed.
 */
public class ConstructAction extends MicroAction {
    private final BuildingProject project;
    private final EngineeringHub hub;

    public ConstructAction(ActionManager colonist, BuildingProject project, EngineeringHub hub) {
        super("Construct " + project.getName(), colonist);
        this.project = project;
        this.hub = hub;
    }

    @Override
    public boolean execute() {
        if (project.getProgress() != Progress.BUILDING) return true;
        if (!colonistam.getCurrentTile().same(project.getTargetTile().getCoords())) return true;

        colonist.modEnergy(-1);
        boolean done = project.doWork();
        setName("Construct " + project.getName() + " (" + project.getWorkProgress() + "%)");
        if (!done) return false;

        if (!project.isCompleted()) {
            if (hub != null) hub.completeProject(project);
            else project.setProgress(Progress.DONE);
            colonistam.getEventBus().fire(new GameEvent<>(GameEventType.BUILDING_COMPLETE,
                    new BuildingCompleteEvent(project)));
        }
        return true;
    }
}
