package Game.Engine.Actions.ColonistActions.WorkAction.Farming.FarmMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Buildings.Farm;
import Game.Engine.Buildings.PlantIncubater;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemStack;

import java.util.List;

public class HarvestAction extends MicroAction {
    private final PlantIncubater inc;
    private final Farm farm;

    public HarvestAction(ActionManager colonist, PlantIncubater inc, Farm farm) {
        super("Harvest", colonist);
        this.inc = inc;
        this.farm = farm;
    }

    /** True if the whole yield fits in the farm inventory right now. */
    public static boolean fits(PlantIncubater inc, Farm farm) {
        float total = 0;
        for (ItemStack s : inc.getPlant().getHarvestYield()) {
            total += s.getItem().getWeight() * s.getQuantity();
        }
        Inventory inv = farm.getInv();
        return total <= inv.getMaxWeight() - inv.getCurrentWeight();
    }

    @Override
    public boolean execute() {
        if (inc.getPlant() == null) { inc.setHarvSched(false); return true; }
        if (!fits(inc, farm)) return true; // farm full: give up, FarmAction re-queues later
        colonist.modEnergy(-1);
        for (ItemStack stack : inc.getPlant().getHarvestYield()) {
            farm.getInv().add(stack.getItem(), stack.getQuantity());
        }
        inc.clear();
        inc.setHarvSched(false);
        return true;
    }
}