package game.engine.engineering;

import game.engine.buildings.projects.BuildingProject;

/**
 * What an idle engineer at the hub should do next ({@code EngineeringHub.chooseTask}): haul a
 * material for a project, join a project, or work a workshop order (already claimed for them).
 */
public record EngineeringChoice(Kind kind, BuildingProject project, WorkshopTask task) {

    public enum Kind { HAUL, JOIN, WORKSHOP }

    public static EngineeringChoice haul(BuildingProject p) { return new EngineeringChoice(Kind.HAUL, p, null); }
    public static EngineeringChoice join(BuildingProject p) { return new EngineeringChoice(Kind.JOIN, p, null); }
    public static EngineeringChoice workshop(WorkshopTask t) { return new EngineeringChoice(Kind.WORKSHOP, null, t); }
}
