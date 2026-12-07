package game.engine.colonist.career.profession;


import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.colonist.ActionManager;
import game.engine.colonist.career.job.GenericJob;
import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;
import game.engine.time.GameTime;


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


    public boolean isItWorkHours(GameTime time) {
        return (time.hour()) >= 8 && time.hour() <= 17 && time.weekday() >= 1 && time.weekday() <= 5;
    }

    public  Job createJob(){
        return new GenericJob();
    }
}



