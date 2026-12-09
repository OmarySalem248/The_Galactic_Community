package game.engine.colonist.career.profession;

import game.engine.economy.Industry;

import game.engine.actions.colonistActions.workAction.farming.FarmAction;
import game.engine.colonist.career.job.FarmJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;
import game.engine.colonist.career.WorkSchedule;

public class Farmer extends Profession {
    public Farmer() {
        super("Famer", FarmAction.class, JobType.FARM);
    }


    public String getName() { return "Farmer"; }

    /** Farmers may work 08:00–22:00, but only go in when a reminder says something is due. */
    @Override
    public WorkSchedule defaultSchedule() {
        return WorkSchedule.everyDay(8, 22);
    }

    @Override
    public Job createJob() {
        return new FarmJob();
    }

    @Override
    public Industry getIndustry() { return Industry.FARMING; }
}
