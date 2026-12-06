package Game.Engine.Event;

import Game.Engine.Buildings.Projects.BuildingProject;

/** A builder finished a project: the building should now appear on its target tile. */
public record BuildingCompleteEvent(BuildingProject project) {
}
