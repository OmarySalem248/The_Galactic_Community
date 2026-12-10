package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;

import game.engine.buildings.projects.BuildingProject;
import game.engine.buildings.projects.Progress;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Engineer;
import game.engine.engineering.Discipline;
import game.engine.engineering.EngineeringChoice;
import game.engine.engineering.EngineeringRequest;
import game.engine.engineering.WorkshopTask;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;

import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.EngineeringHubPanel;

import java.util.*;

/**
 * Where engineers are staffed. Keeps three queues: building projects (placed from build mode),
 * smelting and crafting orders (requests from the nearest workshops, through the colony's
 * {@code ColonyEngineeringEventQueue}). Idle engineers here take the task they suit best
 * ({@link #chooseTask}). Shared by its engineers and the Swing thread: synchronized.
 */
public class EngineeringHub extends EmployingBuilding {

    /** A task's waiting bonus is capped below one skill level, so skill always decides first. */
    private static final int MAX_WAIT_BONUS = 99;

    private final Map<Progress, List<BuildingProject>> projects = new HashMap<>();
    private final List<BuildingProject> completedProjects = new ArrayList<>();
    private final EnumMap<Discipline, List<WorkshopTask>> workshopTasks = new EnumMap<>(Discipline.class);
    // When an engineer first saw each project or task waiting: older work scores a little higher
    private final Map<Object, Long> firstSeen = new IdentityHashMap<>();
    // Order each project and task was queued in: breaks ties, first come first served
    private final Map<Object, Long> queuedAt = new IdentityHashMap<>();
    private long nextQueued = 0;

    public EngineeringHub() {
        this(4);
    }

    public EngineeringHub(int engineers) {
        super("Engineering Hub", engineers, 1000, BuildingType.WORKPLACE);
        for (Progress p : Progress.values()) {
            projects.put(p, new ArrayList<>());
        }
        workshopTasks.put(Discipline.SMELT, new ArrayList<>());
        workshopTasks.put(Discipline.CRAFT, new ArrayList<>());
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Engineer; }

    @Override
    public BuildingStatPanel buildPanel() {
        return new EngineeringHubPanel(this);
    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 50);
        addNeededRes(new Stone(), 50);
    }

    public synchronized void addProject(BuildingProject project) {
        queuedAt.put(project, nextQueued++);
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
        firstSeen.remove(project);
        queuedAt.remove(project);
        if (!completedProjects.contains(project)) completedProjects.add(project);
    }

    public synchronized boolean hasProjects() {
        return projects.values().stream().anyMatch(l -> !l.isEmpty());
    }

    /** Any build project or open workshop order waiting here. */
    public synchronized boolean hasWork() {
        pruneTasks();
        return hasProjects() || workshopTasks.values().stream().anyMatch(l -> !l.isEmpty());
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

    // -------------------------------------------------------------------------
    // Smelting and crafting queues
    // -------------------------------------------------------------------------

    /** A workshop asked for an engineer: queue its order. */
    public synchronized WorkshopTask addWorkshopTask(EngineeringRequest request) {
        WorkshopTask task = new WorkshopTask(this, request.workshop(), request.order());
        workshopTasks.get(task.getDiscipline()).add(task);
        queuedAt.put(task, nextQueued++);
        return task;
    }

    /** Open orders in {@code discipline}'s queue, oldest first (closed, unclaimed ones are dropped). */
    public synchronized List<WorkshopTask> getWorkshopTasks(Discipline discipline) {
        pruneTasks();
        return new ArrayList<>(workshopTasks.getOrDefault(discipline, Collections.emptyList()));
    }

    /** Gives {@code task} to {@code c}: false if someone has it or its workshop has no room for another engineer. */
    public synchronized boolean claimWorkshopTask(WorkshopTask task, Colonist c) {
        if (task.getClaimedBy() != null || !task.getOrder().isOpen() || !task.getWorkshop().hasEngineerSlot()) return false;
        task.setClaimedBy(c);
        task.getWorkshop().addEngineer(c);
        return true;
    }

    /** The engineer stopped before the order was done: back in the queue, not to be picked up before {@code retryAt}. */
    public synchronized void releaseWorkshopTask(WorkshopTask task, long retryAt) {
        Colonist c = task.getClaimedBy();
        if (c != null) task.getWorkshop().removeEngineer(c);
        task.setClaimedBy(null);
        task.setNotBefore(retryAt);
    }

    /** The order is done or cancelled: drop it. */
    public synchronized void finishWorkshopTask(WorkshopTask task) {
        Colonist c = task.getClaimedBy();
        if (c != null) task.getWorkshop().removeEngineer(c);
        task.setClaimedBy(null);
        workshopTasks.get(task.getDiscipline()).remove(task);
        firstSeen.remove(task);
        queuedAt.remove(task);
    }

    private void pruneTasks() {
        for (List<WorkshopTask> list : workshopTasks.values()) {
            for (WorkshopTask t : list) {
                // Its engineer left this hub (reassigned, quit, changed profession): free the order
                Colonist c = t.getClaimedBy();
                if (c != null && c.getAssignedBuilding() != this) releaseWorkshopTask(t, 0);
            }
            list.removeIf(t -> {
                boolean gone = t.getClaimedBy() == null && !t.getOrder().isOpen();
                if (gone) {
                    firstSeen.remove(t);
                    queuedAt.remove(t);
                }
                return gone;
            });
        }
    }

    // -------------------------------------------------------------------------
    // Choosing a task
    // -------------------------------------------------------------------------

    /**
     * The most suitable work for {@code c}, an engineer idle at this hub, or null. Candidates: hauling
     * a material for a COLLECTING project (if {@code canHaul}), joining a project that needs builders
     * (if {@code canJoin}), and each workshop order nobody is on whose retry time has passed.
     * Score = skill in the discipline x 100 + minutes the work has waited since an engineer first saw
     * it (capped at 99), so skill decides and waiting breaks ties between equals; full ties go to the
     * work queued first. A chosen workshop order is claimed for {@code c} before returning.
     */
    public synchronized EngineeringChoice chooseTask(Colonist c, boolean canHaul, boolean canJoin, long now) {
        pruneTasks();
        List<EngineeringChoice> candidates = new ArrayList<>();
        if (canHaul) {
            BuildingProject haul = getProjectToHaulFor();
            if (haul != null) candidates.add(EngineeringChoice.haul(haul));
        }
        if (canJoin) {
            BuildingProject join = getProjectNeedingBuilders();
            if (join != null) candidates.add(EngineeringChoice.join(join));
        }
        for (List<WorkshopTask> list : workshopTasks.values()) {
            for (WorkshopTask t : list) {
                if (t.getClaimedBy() != null || now < t.getNotBefore() || !t.getWorkshop().hasEngineerSlot()) continue;
                candidates.add(EngineeringChoice.workshop(t));
            }
        }

        EngineeringChoice best = null;
        long bestScore = Long.MIN_VALUE, bestQueued = Long.MAX_VALUE;
        for (EngineeringChoice choice : candidates) {
            Object work = choice.task() != null ? choice.task() : choice.project();
            Discipline discipline = choice.task() != null ? choice.task().getDiscipline() : Discipline.BUILD;
            long score = score(c, discipline, work, now);
            long queued = queuedAt.getOrDefault(work, Long.MAX_VALUE);
            if (score > bestScore || (score == bestScore && queued < bestQueued)) {
                best = choice;
                bestScore = score;
                bestQueued = queued;
            }
        }
        if (best != null && best.kind() == EngineeringChoice.Kind.WORKSHOP && !claimWorkshopTask(best.task(), c)) {
            return null;
        }
        return best;
    }

    private long score(Colonist c, Discipline discipline, Object work, long now) {
        long seen = firstSeen.computeIfAbsent(work, k -> now);
        long waited = Math.max(0, Math.min(MAX_WAIT_BONUS, now - seen));
        return c.getSkills().get(discipline) * 100L + waited;
    }
}
