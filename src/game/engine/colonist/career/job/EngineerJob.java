package game.engine.colonist.career.job;

import game.engine.buildings.projects.BuildingProject;
import game.engine.engineering.WorkshopTask;

import java.util.ArrayList;

/** An engineer's work in hand: the building projects they've joined and the workshop order they're on. */
public class EngineerJob extends Job {
    private final ArrayList<BuildingProject> projectList = new ArrayList<>();
    private WorkshopTask current;

    public void addProject(BuildingProject project) {
        projectList.add(project);
    }

    public void removeProject(BuildingProject project) {
        projectList.remove(project);
    }

    public boolean isAssigned() {
        return !projectList.isEmpty() || current != null;
    }

    public BuildingProject getTopProj() {
        if (projectList.isEmpty()) return null;
        return projectList.get(0);
    }

    /** The workshop order this engineer has claimed, or null. */
    public WorkshopTask getCurrentTask() { return current; }

    public void setCurrentTask(WorkshopTask task) { current = task; }
}
