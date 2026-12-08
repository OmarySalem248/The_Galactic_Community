package game.engine.buildings.workplaces;

import game.engine.buildings.BuildingType;
import game.engine.buildings.EmployingBuilding;

import game.engine.colonist.career.job.FarmJob;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Farmer;
import game.engine.event.GameEventBus;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;
import game.engine.inventory.items.seed.Seed;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.FarmPanel;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Farm extends EmployingBuilding {

    private final ArrayList<PlantIncubater> incubaters      = new ArrayList<>(200);
    private final ArrayList<PlantIncubater> freeIncubaters  = new ArrayList<>(200);
    private final ArrayList<PlantIncubater> activeIncubaters = new ArrayList<>();

    public Farm() {
        super("Farm", 2, 500, BuildingType.WORKPLACE);
        for (int i = 0; i < 10; i++) {
            PlantIncubater inc = new PlantIncubater();
            incubaters.add(inc);
            freeIncubaters.add(inc);
        }
    }

    @Override
    public boolean canAssign(Colonist c) { return c.getProfession() instanceof Farmer; }
    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(),5);
        addNeededRes(new Stone(),2);

    }

    public ArrayList<PlantIncubater> getActiveInc() { return activeIncubaters; }
    public ArrayList<PlantIncubater> getAllInc()     { return incubaters; }
    public ArrayList<PlantIncubater> getFreeInc()   { return freeIncubaters; }

    public boolean hasAvailableIncubator(FarmJob jab) {
        return !freeIncubaters.isEmpty();
    }

    public void plant(Seed seed, GameEventBus bus, Colonist farmer) {
        if (!freeIncubaters.isEmpty()) {
            PlantIncubater inc = freeIncubaters.get(0);
            freeIncubaters.remove(inc);
            activeIncubaters.add(inc);
        }
    }

    public void clearInc(PlantIncubater inc) {
        activeIncubaters.remove(inc);
        freeIncubaters.add(inc);
        inc.clear();
    }

    /** Called when a farmer is unassigned — redistributes their incubators to remaining farmers. */
    public void unassignFarmer(Colonist farmer) {
        // Collect remaining assigned farmers
        List<Colonist> remaining = new ArrayList<>();
        for (Colonist c : getColonists()) {
            if (c != null && c!= farmer) {
                remaining.add(c);
            }
        }

        // Redistribute orphaned incubators round-robin, or leave unassigned if none remain
        int i = 0;
        for (PlantIncubater inc : activeIncubaters) {
            if (inc.isAssignedTo(farmer)) {
                inc.assign(remaining.isEmpty() ? null : remaining.get(i++ % remaining.size()));
            }
        }
    }
    public ArrayList<PlantIncubater> getMatInc() {
        return activeIncubaters.stream()
                .filter(PlantIncubater::canHarvest)
                .collect(Collectors.toCollection(ArrayList::new));
    }
    @Override
    public BuildingStatPanel buildPanel() {
        return new FarmPanel(this);
    }
}