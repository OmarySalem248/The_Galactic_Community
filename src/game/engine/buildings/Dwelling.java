package game.engine.buildings;

import game.engine.colonist.Colonist;

import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.DwellingPanel;

import java.util.ArrayList;
import java.util.List;

public abstract class Dwelling extends Building{
    private int resLimit;

    private ArrayList<Colonist> residents;


    public Dwelling(String name, int woodCost, int stoneCost, int resLimit, int storage) {
        super(name, storage, BuildingType.DWELLING);
        this.resLimit = resLimit;
        this.residents = new ArrayList<>();
    }

    /** Whether one more resident fits. */
    public boolean hasRoom() {
        return residents.size() < resLimit;
    }

    public int getResidentCount() {
        return residents.size();
    }

    /** A copy of the residents, safe to read from the Swing thread. */
    public List<Colonist> getResidents() {
        return new ArrayList<>(residents);
    }

    @Override
    public BuildingStatPanel buildPanel() {
        return new DwellingPanel(this);
    }

    public void addResident(Colonist resident){
        if((residents.size()+1)<=resLimit){
            resident.setDwelling(this);
            residents.add(resident);
        }

    }
}
