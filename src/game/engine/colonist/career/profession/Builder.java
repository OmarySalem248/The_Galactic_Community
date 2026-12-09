package game.engine.colonist.career.profession;

import game.engine.economy.Industry;

import game.engine.actions.colonistActions.workAction.building.EngineerCheckAction;
import game.engine.colonist.career.job.BuildJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;

public class Builder extends Profession {


    public Builder() {
        super("Builder", EngineerCheckAction.class, JobType.BUILD);
    }

    @Override
    public String getName() {
        return "Builder";
    }

    @Override
    public Job createJob() {
        return new BuildJob();
    }

    @Override
    public Industry getIndustry() { return Industry.BUILDING; }
}
