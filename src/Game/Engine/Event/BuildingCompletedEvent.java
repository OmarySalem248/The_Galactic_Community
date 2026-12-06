package Game.Engine.Event;

import Game.Engine.Buildings.EngineeringHub;
import Game.Engine.Buildings.Projects.BuildingProject;

/** A builder finished a project — its building should be placed on the map. */
public record BuildingCompletedEvent(BuildingProject project, EngineeringHub hub) {
}
