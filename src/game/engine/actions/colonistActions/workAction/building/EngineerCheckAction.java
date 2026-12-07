package game.engine.actions.colonistActions.workAction.building;

import game.engine.actions.colonistActions.genericMacroActions.FetchAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.colonistActions.workAction.building.buildMicros.ConstructAction;
import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.projects.BuildingProject;
import game.engine.buildings.projects.Progress;
import game.engine.colonist.ActionManager;
import game.engine.colonist.career.job.BuildJob;
import game.engine.colonist.memory.search.ClassSearch;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.map.tiles.Coords;

/**
 * A builder's shift. Each tick it picks one step and queues it as a micro/macro action:
 * <ul>
 *   <li>assigned project BUILDING: walk to the site and queue a ConstructAction there</li>
 *   <li>otherwise, at the hub: haul a missing material for a COLLECTING project (FetchAction),
 *       or join a project that needs builders</li>
 * </ul>
 */
public class EngineerCheckAction extends WorkAction {

    private final BuildJob job;

    // The fetch in progress, and what it was for, so its material claim can be released afterwards
    private FetchAction fetch;
    private BuildingProject fetchProject;
    private Class<? extends Item> fetchClass;

    public EngineerCheckAction(ActionManager colonist) {
        super("Building", colonist);
        this.job = (BuildJob) this.colonist.getJob();
    }

    @Override
    public void updateQueue() {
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

        // At the hub: haul first, then join a project that needs hands
        if (startHauling(hub)) return;

        BuildingProject needsBuilders = hub.getProjectNeedingBuilders();
        if (needsBuilders != null && top == null && needsBuilders.addBuilder(colonist)) {
            job.addProject(needsBuilders);
            if (needsBuilders.getProgress() == Progress.RECRUITING) {
                hub.advanceProject(needsBuilders, Progress.BUILDING);
            }
            setName("Joined " + needsBuilders.getName());
            return;
        }

        setName(hub.hasProjects() ? "Waiting at hub" : "Idle at hub");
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
    private boolean startHauling(EngineeringHub hub) {
        BuildingProject project = hub.getProjectToHaulFor();
        if (project == null) return false;

        ItemStack claimed = project.claimNextMaterial();
        if (claimed == null) return false;
        long now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
        if (colonistam.getMemory().isClassOnCooldown(claimed.getItem().getClass(), now)) {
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
    /** Don't walk off mid-haul with a project's materials. */
    @Override
    public boolean canStopNow() {
        return fetch == null || fetch.getComplete();
    }

    @Override
    public void setComplete(boolean complete) {
        // Leaving work (e.g. shift over) before a fetch got going: give the claim back
        if (complete && fetch != null) finishFetch();
        super.setComplete(complete);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private EngineeringHub getHub() {
        return colonist.getAssignedBuilding() instanceof EngineeringHub hub ? hub : null;
    }

    private void moveTo(Coords coords) {
        if (!getMicroQueue().isQueued(MoveAction.class)) {
            queueAction(new QueuedAction(new MoveAction(colonistam, coords), 10, true, true));
        }
    }
}
