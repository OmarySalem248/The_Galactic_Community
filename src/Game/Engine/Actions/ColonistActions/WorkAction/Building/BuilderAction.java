package Game.Engine.Actions.ColonistActions.WorkAction.Building;

import Game.Engine.Actions.ColonistActions.GenericMacroActions.SearchAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.ColonistActions.WorkAction.WorkAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.EngineeringHub;
import Game.Engine.Buildings.Projects.BuildingProject;
import Game.Engine.Buildings.Projects.Progress;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Colonist.Career.Job.BuildJob;
import Game.Engine.Colonist.Memory.Search.ClassSearch;
import Game.Engine.Colonist.Memory.ToDo;
import Game.Engine.Colonist.Memory.TodoType;
import Game.Engine.Inventory.Items.Item;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.Tiles.Coords;
import Game.Engine.Time.GameTime;

/**
 * A builder's shift, as a macro action. Each tick it picks the next micro action:
 *
 *  1. Hauling trip running?            let it finish, then hand back its material claim
 *  2. Signed up to a project?          walk to the site and Construct until it's done
 *  3. Otherwise go to the hub, then:
 *     a. a stocked project needs builders  -> sign up (project moves to BUILDING)
 *     b. a project still needs materials   -> claim one load and fetch it from storage
 *                                             (SearchAction into the project's partition)
 *  4. Nothing to do                    -> leave and check back later (reminder)
 */
public class BuilderAction extends WorkAction {

    /** With no projects, check the hub again after this many ticks. */
    private static final int IDLE_CHECK_TICKS = 60;

    private final BuildJob job;

    // Current hauling trip
    private SearchAction haul;
    private BuildingProject haulProject;
    private Class<? extends Item> haulClass;
    private int haulClaimed;

    public BuilderAction(ActionManager colonist) {
        super("Building", colonist);
        this.job = (BuildJob) this.colonist.getJob();
    }

    @Override
    public void updateQueue() {
        EngineeringHub hub = getHub();
        if (hub == null) {
            setName("Building (no engineering hub)");
            return;
        }

        // 1. Hauling
        if (haul != null) {
            if (!haul.getComplete()) {
                setName("Fetching " + haulClass.getSimpleName() + " for " + haulProject.getName());
                return;
            }
            finishHaul(hub);
        }

        // 2. Assigned project
        BuildingProject project = job.getTopProj();
        while (project != null && project.isCompleted()) {
            leaveProject(project);
            project = job.getTopProj();
        }
        if (project != null) {
            if (project.getProgress() == Progress.RECRUITING) hub.advanceProject(project, Progress.BUILDING);
            if (project.getProgress() == Progress.BUILDING) {
                workOn(project, hub);
                return;
            }
        }

        // 3. Everything else starts at the hub
        if (!atHub(hub)) {
            moveTo(hub.getRealCoords());
            return;
        }
        if (!colonistam.status().getshouldWork()) return; // shift over: take on nothing new

        BuildingProject recruiting = hub.getProjectNeedingBuilders();
        if (recruiting != null && recruiting.addBuilder(colonist)) {
            job.addProject(recruiting);
            if (recruiting.getProgress() == Progress.RECRUITING) hub.advanceProject(recruiting, Progress.BUILDING);
            setName("Signed up to build " + recruiting.getName());
            return;
        }

        if (startHaul(hub)) return;
        setName("Waiting at the hub");
    }

    // -------------------------------------------------------------------------
    // Building
    // -------------------------------------------------------------------------
    private void workOn(BuildingProject project, EngineeringHub hub) {
        Coords site = project.getTargetTile().getCoords();
        if (!colonistam.getCurrentTile().same(site)) {
            setName("Heading to build " + project.getName());
            moveTo(site);
            return;
        }
        if (!getMicroQueue().isQueued(ConstructAction.class)) {
            queueAction(new QueuedAction(new ConstructAction(colonistam, project, hub), 50, true, true));
        }
        setName("Building " + project.getName() + " (" + project.getWorkProgress() + "%)");
    }

    private void leaveProject(BuildingProject project) {
        job.removeProject(project);
        project.removeBuilder(colonist);
    }

    // -------------------------------------------------------------------------
    // Hauling
    // -------------------------------------------------------------------------

    /** Claim one load of a still-needed material and go fetch it. Returns false if there's nothing to fetch. */
    private boolean startHaul(EngineeringHub hub) {
        BuildingProject project = hub.getProjectNeedingMaterials();
        if (project == null) return false;
        long now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;

        for (ItemStack needed : project.getStillNeeded()) {
            Item item = needed.getItem();
            Class<? extends Item> cls = item.getClass();
            // A recent failed search means storage doesn't have it — don't wander off again yet
            if (colonistam.getMemory().isClassOnCooldown(cls, now)) continue;

            int load = Math.max(1, (int) (colonistam.getHandfull() / item.getWeight()));
            int claimed = project.claimMaterial(cls, load);
            if (claimed <= 0) continue; // another builder got there first

            Coords hubCoords = hub.getRealCoords();
            haul = new SearchAction(colonistam, new ClassSearch(claimed, hubCoords, hubCoords, cls),
                    project.getPartition());
            haulProject = project;
            haulClass = cls;
            haulClaimed = claimed;
            queueAction(new QueuedAction(haul, 100, true, true));
            setName("Fetching " + cls.getSimpleName() + " for " + project.getName());
            return true;
        }
        return false;
    }

    /** Trip over: whatever arrived is in the partition; free the rest of the claim for others. */
    private void finishHaul(EngineeringHub hub) {
        haulProject.releaseClaim(haulClass, haulClaimed);
        if (haulProject.getProgress() == Progress.COLLECTING && haulProject.isFullyStocked()) {
            hub.advanceProject(haulProject, Progress.RECRUITING);
        }
        haul = null;
        haulProject = null;
        haulClass = null;
        haulClaimed = 0;
    }

    private boolean hasHaulableMaterial(EngineeringHub hub) {
        BuildingProject project = hub.getProjectNeedingMaterials();
        if (project == null) return false;
        long now = colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
        for (ItemStack needed : project.getStillNeeded()) {
            if (!colonistam.getMemory().isClassOnCooldown(needed.getItem().getClass(), now)) return true;
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private EngineeringHub getHub() {
        return colonist.getAssignedBuilding() instanceof EngineeringHub hub ? hub : null;
    }

    private boolean atHub(EngineeringHub hub) {
        return colonistam.getCurrentTile().getBuilding() == hub;
    }

    private void moveTo(Coords target) {
        if (!getMicroQueue().isQueued(MoveAction.class)) {
            queueAction(new QueuedAction(new MoveAction(colonistam, target), 10, true, true));
        }
    }

    // -------------------------------------------------------------------------
    // Shift management (called by ActionManager)
    // -------------------------------------------------------------------------

    /** Idle at the hub: no project to build, nothing left to fetch, nothing in progress. */
    @Override
    public boolean hasNothingLeftToDo() {
        EngineeringHub hub = getHub();
        if (hub == null) return true;
        if (haul != null || job.getTopProj() != null || !getMicroQueue().isEmpty()) return false;
        if (!atHub(hub)) return false;
        return hub.getProjectNeedingBuilders() == null && !hasHaulableMaterial(hub);
    }

    /** Never drop a hauling trip midway — the goods would be lost. */
    @Override
    public boolean canStopNow() {
        return haul == null;
    }

    /** Check back at the hub later in case new projects come in. */
    @Override
    public boolean setReminder(Building building) {
        if (building != null && !building.getCoords().isEmpty()) {
            GameTime present = colonistam.getTime();
            GameTime todoTime = colonistam.getMemory().setTime(present, IDLE_CHECK_TICKS);
            colonistam.getMemory().addToDo(new ToDo(building.getCoords().get(0), todoTime, TodoType.WORK));
        }
        setComplete(true);
        return true;
    }
}
