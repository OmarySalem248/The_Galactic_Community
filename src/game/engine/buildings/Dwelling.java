package game.engine.buildings;

import game.engine.colonist.Colonist;

import java.util.ArrayList;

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

    public void addResident(Colonist resident){
        if((residents.size()+1)<=resLimit){
            resident.setDwelling(this);
            residents.add(resident);
        }

    }
}
