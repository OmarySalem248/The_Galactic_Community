package game.engine.actions.colonistActions.workAction.farming.farmMicros;

import game.engine.actions.colonistActions.genericMicroActions.MicroAction;
import game.engine.buildings.workplaces.Farm;
import game.engine.buildings.workplaces.PlantIncubater;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.inventory.items.plant.Plant;
import game.engine.inventory.items.seed.Seed;

public class PlantAction extends MicroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private Farm farm;
    private  PlantIncubater inc;
    private Seed seed;
    public PlantAction(ActionManager colonist, PlantIncubater inc, Seed seed) {
        super("planting", colonist);
        this.inc = inc;
        this.seed = seed;
    }

    @Override
    public String timelineText() { return "planted " + seed.getName(); }

    @Override
    public boolean execute() {
        inc.plantSeed(seed, colonistam.getEventBus(), colonistam.getTime());
        return true;
    }
}
