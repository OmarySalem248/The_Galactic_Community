package game.engine.colonist.career.profession;

import game.engine.actions.colonistActions.workAction.crafting.ArtisanAction;
import game.engine.colonist.career.job.JobType;
import game.engine.economy.Industry;

/**
 * Makes goods at a {@link game.engine.buildings.workplaces.Workshop} from the player's work orders.
 * Each kind of artisan works one kind of workshop; all are paid by Manufacturing.
 */
public abstract class Artisan extends Profession {

    protected Artisan(String name) {
        super(name, ArtisanAction.class, JobType.CRAFT);
    }

    @Override
    public Industry getIndustry() { return Industry.MANUFACTURING; }
}
