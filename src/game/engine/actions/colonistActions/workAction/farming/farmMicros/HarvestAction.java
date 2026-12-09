package game.engine.actions.colonistActions.workAction.farming.farmMicros;

import game.engine.actions.colonistActions.genericMicroActions.MicroAction;
import game.engine.buildings.workplaces.Farm;
import game.engine.buildings.workplaces.PlantIncubater;
import game.engine.colonist.ActionManager;
import game.engine.event.timeline.Category;
import game.engine.inventory.Inventory;
import game.engine.inventory.items.ItemStack;

import java.util.List;

public class HarvestAction extends MicroAction {

    @Override
    public Category timelineCategory() { return Category.JOB; }

    private final PlantIncubater inc;
    private final Farm farm;

    public HarvestAction(ActionManager colonist, PlantIncubater inc, Farm farm) {
        super("Harvest", colonist);
        this.inc = inc;
        this.farm = farm;
    }

    /** Total weight of the incubator's harvest yield. */
    public static float yieldWeight(PlantIncubater inc) {
        float total = 0;
        for (ItemStack s : inc.getPlant().getHarvestYield()) {
            total += s.getItem().getWeight() * s.getQuantity();
        }
        return total;
    }

    /** True if the whole yield fits in the farm inventory right now. */
    public static boolean fits(PlantIncubater inc, Farm farm) {
        Inventory inv = farm.getInv();
        return yieldWeight(inc) <= inv.getMaxWeight() - inv.getCurrentWeight();
    }

    private String harvested; // set once a harvest goes through

    @Override
    public String timelineText() { return harvested == null ? null : "harvested " + harvested; }

    @Override
    public boolean execute() {
        if (inc.getPlant() == null) { inc.setHarvSched(false); return true; }
        // No room any more (another harvest filled the farm first): un-schedule so FarmAction
        // queues it again once there is space. Leaving harvSched set would strand the plant forever.
        if (!fits(inc, farm)) { inc.setHarvSched(false); return true; }
        colonist.modEnergy(-1);
        for (ItemStack stack : inc.getPlant().getHarvestYield()) {
            farm.getInv().add(stack.getItem(), stack.getQuantity());
        }
        harvested = inc.getPlant().getName();
        inc.clear();
        inc.setHarvSched(false);
        return true;
    }
}
