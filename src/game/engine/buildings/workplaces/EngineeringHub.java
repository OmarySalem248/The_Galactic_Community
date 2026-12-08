package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;

import game.engine.buildings.projects.BuildingProject;
import game.engine.buildings.projects.Progress;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Builder;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

import java.util.*;

public class EngineeringHub extends EmployingBuilding {

    private final Map<Progress, List<BuildingProject>> projects = new HashMap<>();
    private final List<BuildingProject> completedProjects = new ArrayList<>();

    public EngineeringHub() {
        super("Engineering Hub", 4, 1000, BuildingType.WORKPLACE);
        for (Progress p : Progress.values()) {
            projects.put(p, new ArrayList<>());
        }
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Builder; }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 50);
        addNeededRes(new Stone(), 50);
    }

    public synchronized void addProject(BuildingProject project) {
        projects.get(Progress.COLLECTING).add(project);
    }

    public synchronized void advanceProject(BuildingProject project, Progress next) {
        if (next == Progress.DONE) {
            completeProject(project);
            return;
        }
        for (List<BuildingProject> list : projects.values()) {
            list.remove(project);
        }
        project.setProgress(next);
        projects.get(next).add(project);
    }

    public synchronized void completeProject(BuildingProject project) {
        for (List<BuildingProject> list : projects.values()) {
            list.remove(project);
        }
        project.setProgress(Progress.DONE);
        if (!completedProjects.contains(project)) completedProjects.add(project);
    }

    public synchronized boolean hasProjects() {
        return projects.values().stream().anyMatch(l -> !l.isEmpty());
    }

    public synchronized boolean isRecruting() {
        return !projects.get(Progress.RECRUITING).isEmpty();
    }

    public synchronized BuildingProject getHighPriorityProject(Progress state) {
        List<BuildingProject> list = projects.get(state);
        if (list == null || list.isEmpty()) return null;
        return list.stream()
                .max(Comparator.comparingInt(BuildingProject::getPriority))
                .orElse(null);
    }

    /** Highest-priority COLLECTING project that still has a material nobody is fetching. */
    public synchronized BuildingProject getProjectToHaulFor() {
        return projects.get(Progress.COLLECTING).stream()
                .filter(BuildingProject::hasUnclaimedMaterial)
                .max(Comparator.comparingInt(BuildingProject::getPriority))
                .orElse(null);
    }

    /** Highest-priority RECRUITING or BUILDING project with room for another builder. */
    public synchronized BuildingProject getProjectNeedingBuilders() {
        BuildingProject best = null;
        for (Progress p : List.of(Progress.RECRUITING, Progress.BUILDING)) {
            for (BuildingProject proj : projects.get(p)) {
                if (!proj.hasBuilderVacancy()) continue;
                if (best == null || proj.getPriority() > best.getPriority()) best = proj;
            }
            if (best != null) return best; // recruiting projects come first
        }
        return null;
    }

    public synchronized List<BuildingProject> getProjects(Progress state) {
        return new ArrayList<>(projects.getOrDefault(state, Collections.emptyList()));
    }

    public synchronized List<BuildingProject> getCompletedProjects() {
        return new ArrayList<>(completedProjects);
    }
}
