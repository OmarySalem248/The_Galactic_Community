package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.farming.FarmAction;
import game.engine.colonist.career.job.FarmJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;
import game.engine.time.GameTime;

public class Farmer extends Profession {
    public Farmer() {
        super("Famer", FarmAction.class, JobType.FARM);
    }


    public String getName() { return "Farmer"; }

    /** Farmers may work 08:00–22:00, but only go in when a reminder says something is due. */
    @Override
    public boolean isItWorkHours(GameTime time){
        return time.hour() >= 8 && time.hour() < 22;
    }

    @Override
    public Job createJob() {
        return new FarmJob();
    }


}