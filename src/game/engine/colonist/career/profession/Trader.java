package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.trade.TraderAction;
import game.engine.colonist.career.job.JobType;

/** Hauls goods the player has put up for sale to the Exomarket and sells them to outside buyers. */
public class Trader extends Profession {
    public Trader() {
        super("Trader", TraderAction.class, JobType.TRADE);
    }
}
