package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.trade.TraderAction;
import game.engine.colonist.career.job.JobType;

/** Works a market: hauls goods the player has put up for sale there, and sells them (Exomarket) or serves Utopians who buy them (Internal Market). */
public class Trader extends Profession {
    public Trader() {
        super("Trader", TraderAction.class, JobType.TRADE);
    }
}
