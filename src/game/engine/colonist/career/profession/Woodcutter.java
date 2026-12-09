package game.engine.colonist.career.profession;

import game.engine.economy.Industry;

import game.engine.actions.colonistActions.workAction.woodCutting.WoodCutAction;
import game.engine.colonist.career.job.JobType;

public class Woodcutter extends Profession{
    public Woodcutter() {
        super("WoodCutter", WoodCutAction.class, JobType.CUT);
    }

    @Override
    public Industry getIndustry() { return Industry.WOODCUTTING; }
}
