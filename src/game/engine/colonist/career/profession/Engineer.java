package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.colonist.career.job.JobType;

public class Engineer extends Profession{

    public Engineer(String name, Class<? extends WorkAction> workAction) {
        super(name, workAction, JobType.ENGINEER);
    }

    @Override
    public String getName() {
        return null;
    }
}
