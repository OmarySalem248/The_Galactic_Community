package game.engine.actions.colonistActions.workAction.building;

import game.engine.actions.colonistActions.genericMacroActions.FetchAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.colonistActions.workAction.building.buildMicros.ConstructAction;
import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.actions.colonistActions.workAction.crafting.WorkshopTaskAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.projects.BuildingProject;
import game.engine.buildings.projects.Progress;
import game.engine.colonist.ActionManager;
import game.engine.colonist.career.job.EngineerJob;
import game.engine.colonist.memory.search.ClassSearch;
import game.engine.engineering.EngineeringChoice;
import game.engine.engineering.WorkshopTask;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.map.tiles.Coords;

/**
 * An engineer's shift. Each tick it picks one step and queues it as a micro/macro action:
 * <ul>
 *   <li>a workshop order in hand: keep working it ({@link WorkshopTaskAction})</li>
 *   <li>assigned project BUILDING: walk to the site and queue a ConstructAction there</li>
 *   <li>otherwise, at the hub: take the most suitable task ({@code EngineeringHub.chooseTask}):
 *       haul a missing material for a COLLECTING project (FetchAction), join a project that needs
 *       builders, or claim a smelting/crafting order and go to its workshop</li>
 * </ul>
 */
public class EngineerAction extends WorkAction {

    private final EngineerJob job;

    // The workshop order being worked, as a nested macro
    private WorkshopTaskAction workshopWork;

    // The fetch in progress, and what it was for, so its material claim can be released afterwards
    private FetchAction fetch;
    private BuildingProject fetchProject;
    private Class<? extends Item> fetchClass;

    public EngineerAction(ActionManager colonist) {
        super("Engineering", colonist);
        this.job = (EngineerJob) this.colonist.getJob();
    }

    @Override
    public void updateQueue() {
        if (workshopWork != null) {
            if (!workshopWork.getComplete()) {
                setName(workshopWork.getName());
                return; // still on the order
            }
            workshopWork = null;
            job.setCurrentTask(null); // finished or handed back: back to the hub
        }
        if (job.getCurrentTask() != null) { // claimed before (e.g. a previous shift's action): carry on
            startWorkshopTask(job.getCurrentTask());
            return;
        }
        if (fetch != null) {
            if (!fetch.getComplete()) return; // still hauling
            finishFetch();
        }
        if (getMicroQueue().isQueued(ConstructAction.class)) {
            if (job.getTopProj() != null) showBuildProgress(job.getTopProj());
            return; // still building
        }
        if (!getMicroQueue().isEmpty()) return; // still walking somewhere

        EngineeringHub hub = getHub();
        BuildingProject top = job.getTopProj();

        if (top != null) {
            switch (top.getProgress()) {
                case BUILDING -> {
                    build(top, hub);
                    return;
                }
                case DONE -> {
                    leaveProject(top);
                    return;
                }
                default -> { } // still collecting/recruiting: help out at the hub below
            }
        }

        if (hub == null) {
            setName("No engineering hub to work at");
            return;
        }
        if (!colonistam.getCurrentTile().same(hub.getRealCoords())) {
            moveTo(hub.getRealCoords());
            return;
        }

        // At the hub: take the most suitable task. A haul can fall through (material on search
        // cooldown for this engineer), so choose again without hauling in that case.
        long now = now();
        EngineeringChoice choice = hub.chooseTask(colonist, true, top == null, now);
        if (choice != null && choice.kind() == EngineeringChoice.Kind.HAUL && !startHauling(choice.project())) {
            choice = hub.chooseTask(colonist, false, top == null, now);
        }
        if (choice != null) {
            switch (choice.kind()) {
                case HAUL -> { return; } // queued above
                case JOIN -> {
                    if (joinProject(hub, choice.project())) return;
                }
                case WORKSHOP -> {
                    job.setCurrentTask(choice.task());
                    startWorkshopTask(choice.task());
                    return;
                }
            }
        }

        if (fetch == null) setName(hub.hasWork() ? "Waiting at hub" : "Idle at hub");
    }

    private boolean joinProject(EngineeringHub hub, BuildingProject project) {
        if (!project.addBuilder(colonist)) return false;
        job.addProject(project);
        if (project.getProgress() == Progress.RECRUITING) {
            hub.advanceProject(project, Progress.BUILDING);
        }
        setName("Joined " + project.getName());
        return true;
    }

    // -------------------------------------------------------------------------
    // Smelting and crafting at a workshop
    // -------------------------------------------------------------------------
    private void startWorkshopTask(WorkshopTask task) {
        workshopWork = new WorkshopTaskAction(colonistam, task);
        queueAction(new QueuedAction(workshopWork, 30, true, false));
        setName(workshopWork.getName());
    }

    // -------------------------------------------------------------------------
    // Building on site
    // -------------------------------------------------------------------------
    /** Walk to the site, then queue the construction work there. */
    private void build(BuildingProject project, EngineeringHub hub) {
        Coords site = project.getTargetTile().getCoords();
        if (!colonistam.getCurrentTile().same(site)) {
            moveTo(site);
            return;
        }
        // The work itself is a micro, like tending/harvesting for farmers
        queueAction(new QueuedAction(new ConstructAction(colonistam, project, hub), 50, true, true));
        showBuildProgress(project);
    }

    private void showBuildProgress(BuildingProject project) {
        setName("Building " + project.getName() + " (" + project.getWorkProgress() + "%)");
    }

    private void leaveProject(BuildingProject project) {
        job.removeProject(project);
        project.removeBuilder(colonist);
        setName("Completed " + project.getName());
    }

    // -------------------------------------------------------------------------
    // Hauling materials into a project's partition at the hub
    // -------------------------------------------------------------------------
    /** Claim a missing material for some project and queue a fetch for it. Returns true if one was queued. */
    private boolean startHauling(BuildingProject project) {
        EngineeringHub hub = getHub();
        if (project == null || hub == null) return false;

        ItemStack claimed = project.claimNextMaterial();
        if (claimed == null) return false;
        if (colonistam.getMemory().isClassOnCooldown(claimed.getItem().getClass(), now())) {
            // Recently failed to find this: wait out the cooldown instead of searching again
            project.releaseMaterial(claimed.getItem().getClass());
            setName("Recent search for " + claimed.getItem().getName() + " failed");
            return false;
        }

        fetchProject = project;
        fetchClass = claimed.getItem().getClass();
        Coords hubCoords = hub.getRealCoords();
        ClassSearch search = new ClassSearch(claimed.getQuantity(), hubCoords, hubCoords, fetchClass);
        fetch = new FetchAction(colonistam, search, hubCoords, project.getPartition());
        queueAction(new QueuedAction(fetch, 30, true, false));
        setName("Fetching " + claimed.getItem().getName() + " for " + project.getName());
        return true;
    }

    private void finishFetch() {
        fetchProject.releaseMaterial(fetchClass);
        EngineeringHub hub = getHub();
        if (hub != null && fetchProject.getProgress() == Progress.COLLECTING && fetchProject.isFullyStocked()) {
            hub.advanceProject(fetchProject, Progress.RECRUITING);
        }
        fetch = null;
        fetchProject = null;
        fetchClass = null;
    }

    // -------------------------------------------------------------------------
    // Shift handling
    // -------------------------------------------------------------------------
    /** Don't walk off mid-haul with a project's materials, or mid-way through a workshop order's step. */
    @Override
    public boolean canStopNow() {
        return (fetch == null || fetch.getComplete())
                && (workshopWork == null || workshopWork.getComplete() || workshopWork.canStopNow());
    }

    @Override
    public void setComplete(boolean complete) {
        // Leaving work (e.g. shift over) before a fetch got going: give the claim back
        if (complete && fetch != null) finishFetch();
        // Leaving mid-order: hand it back to the hub straight away, so it isn't held overnight
        WorkshopTask task = job.getCurrentTask();
        if (complete && task != null) {
            if (workshopWork == null || !workshopWork.getComplete()) task.getHub().releaseWorkshopTask(task, 0);
            job.setCurrentTask(null);
            workshopWork = null;
        }
        super.setComplete(complete);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private EngineeringHub getHub() {
        return colonist.getAssignedBuilding() instanceof EngineeringHub hub ? hub : null;
    }

    private long now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }

    private void moveTo(Coords coords) {
        if (!getMicroQueue().isQueued(MoveAction.class)) {
            queueAction(new QueuedAction(new MoveAction(colonistam, coords), 10, true, true));
        }
    }
}
