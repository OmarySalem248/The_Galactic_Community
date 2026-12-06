package Game.Engine.Actions.ColonistActions.WorkAction.Farming.FarmMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Buildings.PlantIncubater;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Items.Plant.Plant;

public class TendAction extends MicroAction {
    private PlantIncubater inc;
    public TendAction(ActionManager colonist, PlantIncubater inc) {
        this.inc = inc;
        super("Tend", colonist);
    }

    @Override
    public boolean execute() {
        colonist.modEnergy(-1);
        inc.tendto(colonistam.getTime());
        return true;
    }
}
