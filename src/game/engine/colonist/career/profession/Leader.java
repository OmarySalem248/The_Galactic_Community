package game.engine.colonist.career.profession;


import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.colonist.career.job.JobType;
import game.engine.colonist.Colonist;

public abstract class Leader extends Profession{

    Colonist successor;

    public Leader(String name, Class<? extends WorkAction> workAction) {
        super(name, workAction, JobType.LEAD);
    }

    public Colonist getSuccessor(){
        return successor;
    }


    public void setSuccessor(Colonist successor){
        this.successor = successor;
    }
}
