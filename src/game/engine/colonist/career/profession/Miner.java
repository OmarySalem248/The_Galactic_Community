package game.engine.colonist.career.profession;

import game.engine.economy.Industry;

import game.engine.actions.colonistActions.workAction.mining.MiningAction;
import game.engine.colonist.career.job.JobType;

public class Miner extends Profession {
    public Miner() {
        super("Miner", MiningAction.class, JobType.MINE);
    }


    public String getName() { return "Miner"; }

    @Override
    public Industry getIndustry() { return Industry.MINING; }
}
