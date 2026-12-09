package game.engine.actions.colonistActions.workAction.farming.farmMicros;

import game.engine.actions.colonistActions.genericMicroActions.MicroAction;
import game.engine.buildings.workplaces.PlantIncubater;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.event.timeline.Importance;
import game.engine.inventory.items.plant.Plant;

public class TendAction extends MicroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private PlantIncubater inc;
    public TendAction(ActionManager colonist, PlantIncubater inc) {
        this.inc = inc;
        super("Tend", colonist);
    }

    @Override
    public String timelineText() { return "tended a plant"; }

    @Override
    public Importance timelineImportance() { return Importance.MINUTE; }

    @Override
    public boolean execute() {
        colonist.modEnergy(-1);
        inc.tendto(colonistam.getTime());
        return true;
    }
}
