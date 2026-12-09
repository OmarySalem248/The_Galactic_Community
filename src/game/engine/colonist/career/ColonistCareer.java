package game.engine.colonist.career;

import game.engine.colonist.career.job.Job;
import game.engine.colonist.career.job.JobType;
import game.engine.colonist.career.profession.Profession;
import game.engine.colonist.career.profession.ProfessionRegistry;

import java.util.HashMap;


public class ColonistCareer {
    private Profession currentProf;

    private Job activeJob;

    private HashMap<JobType, Job> career = new HashMap<>();

    public ColonistCareer(){
        for(Profession prof: ProfessionRegistry.getAllProfessions()){
            career.put(prof.getJobType(),prof.createJob());
        }
    }
    public void setCurrentProf(Profession prof){
        currentProf = prof;
        activeJob = career.get(prof.getJobType());

    }

    public Profession getCurrentProf() {
        return currentProf;
    }

    public Job getActiveJob() {
        return activeJob;
    }

    /**
     * Raise for proficiency in their career: hourly pay = profession's base wage x this. 1.0 for now.
     * A multiplier, so a cut to the base wage cuts experienced workers' pay too.
     */
    public double getPayMultiplier() {
        return 1.0;
    }
}
