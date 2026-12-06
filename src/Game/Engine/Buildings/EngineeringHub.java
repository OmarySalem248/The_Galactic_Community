package Game.Engine.Buildings;

import Game.Engine.Buildings.Projects.BuildingProject;
import Game.Engine.Buildings.Projects.Progress;
import Game.Engine.Colonist.Career.Profession.Builder;
import Game.Engine.Inventory.Items.Resources.Stone;
import Game.Engine.Inventory.Items.Resources.Wood;

import java.util.*;

/**
 * Holds every building project and the materials gathered for them.
 * Builders tick on parallel threads, so the project lists are only touched while synchronized.
 */
public class EngineeringHub extends Building {

    private final Map<Progress, List<BuildingProject>> projects = new EnumMap<>(Progress.class);
    private final List<BuildingProject> completedProjects = new ArrayList<>();

    public EngineeringHub() {
        super("Engineering Hub", 4, Builder.class, 1000, BuildingType.WORKPLACE);
        for (Progress p : Progress.values()) {
            projects.put(p, new ArrayList<>());
        }
    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 50);
        addNeededRes(new Stone(), 50);
    }

    public synchronized void addProject(BuildingProject project) {
        project.setProgress(Progress.COLLECTING);
        projects.get(Progress.COLLECTING).add(project);
    }

    public synchronized void advanceProject(BuildingProject project, Progress next) {
        if (project.getProgress() == next && projects.get(next).contains(project)) return;
        for (List<BuildingProject> list : projects.values()) {
            list.remove(project);
        }
        if (next == Progress.DONE) {
            completeProject(project);
        } else {
            project.setProgress(next);
            projects.get(next).add(project);
        }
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

    /** Highest-priority COLLECTING project that still has materials nobody is fetching yet. */
    public synchronized BuildingProject getProjectNeedingMaterials() {
        return projects.get(Progress.COLLECTING).stream()
                .filter(p -> !p.getStillNeeded().isEmpty())
                .max(Comparator.comparingInt(BuildingProject::getPriority))
                .orElse(null);
    }

    /** Highest-priority project a builder could sign up to build (stocked, with a free slot). */
    public synchronized BuildingProject getProjectNeedingBuilders() {
        BuildingProject best = null;
        for (Progress state : List.of(Progress.RECRUITING, Progress.BUILDING)) {
            for (BuildingProject p : projects.get(state)) {
                if (p.hasBuilderSlot() && (best == null || p.getPriority() > best.getPriority())) best = p;
            }
        }
        return best;
    }

    public synchronized List<BuildingProject> getProjects(Progress state) {
        return new ArrayList<>(projects.getOrDefault(state, Collections.emptyList()));
    }

    public synchronized List<BuildingProject> getCompletedProjects() {
        return new ArrayList<>(completedProjects);
    }
}
