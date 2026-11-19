package Game.Engine.Actions.ColonistActions.WorkAction.Farming.FarmMicros;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.MicroAction;
import Game.Engine.Buildings.Farm;
import Game.Engine.Buildings.PlantIncubater;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Inventory.Items.Plant.Plant;

import java.util.List;

public class HarvestAction extends MicroAction {
    private PlantIncubater inc;
    private Farm farm;
    public HarvestAction(ActionManager colonist, PlantIncubater inc, Farm farm) {
        this.inc = inc;
        this.farm =farm;
        super("Harvest", colonist);
    }

    @Override
    public boolean execute() {
        colonist.modEnergy(-1);
        Inventory inv = farm.getInv();
        List<ItemStack> yeild = inc.getPlant().getHarvestYield();
        for(ItemStack stack: yeild){
            inv.add(stack.getItem(),stack.getQuantity());
        }
        inc.clear();
        return true;
    }
}
