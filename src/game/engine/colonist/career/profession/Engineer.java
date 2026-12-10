package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.building.EngineerAction;
import game.engine.colonist.career.job.EngineerJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;
import game.engine.economy.Industry;

/**
 * Builds, smelts and crafts. Engineers are staffed at an Engineering Hub, wait there and take the
 * most suitable task from its queues: building projects, smelting and crafting orders.
 */
public class Engineer extends Profession {

    public Engineer() {
        super("Engineer", EngineerAction.class, JobType.ENGINEER);
    }

    @Override
    public Job createJob() {
        return new EngineerJob();
    }

    @Override
    public Industry getIndustry() { return Industry.ENGINEERING; }
}
