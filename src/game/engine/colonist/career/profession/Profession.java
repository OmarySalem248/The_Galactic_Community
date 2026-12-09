package game.engine.colonist.career.profession;


import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.colonist.ActionManager;
import game.engine.colonist.career.WorkSchedule;
import game.engine.colonist.career.job.GenericJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;
import game.engine.economy.Industry;


public abstract class Profession {
    private String name;
    private Class<? extends WorkAction> workAction;

    private JobType jobType;
    public  Profession(String name, Class<? extends WorkAction> workAction, JobType jobType){
        this.name = name;
        this.workAction = workAction;
        this.jobType = jobType;
    }

    public Class<? extends WorkAction> getWorkAction(){
        return workAction;
    }
    public void work(ActionManager am) {
        try {
            WorkAction action = workAction.getDeclaredConstructor(ActionManager.class).newInstance(am);
            action.execute();
        } catch (Exception e) {
            throw new RuntimeException("Failed to execute work action for " + name, e);
        }
    }
    public String getName() {
        return name;
    }

    public JobType getJobType(){
        return jobType;
    }


    /** The timetable a colonist gets on taking up this profession (each colonist can then change theirs). */
    public WorkSchedule defaultSchedule() {
        return WorkSchedule.weekdays(8, 18);
    }

    /** The industry whose budget pays this profession's wages first, or null (paid from the player pool). */
    public Industry getIndustry() {
        return null;
    }

    public  Job createJob(){
        return new GenericJob();
    }
}



