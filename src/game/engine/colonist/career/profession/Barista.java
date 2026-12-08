package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.cafe.BaristaAction;
import game.engine.colonist.career.WorkSchedule;
import game.engine.colonist.career.job.BaristaJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;

public class Barista extends Profession {
    public Barista() {
        super("Barista", BaristaAction.class, JobType.SERVE);
    }

    @Override
    public Job createJob() {
        return new BaristaJob();
    }

    @Override
    public WorkSchedule defaultSchedule() {
        return WorkSchedule.everyDay(14, 22);
    }
}
