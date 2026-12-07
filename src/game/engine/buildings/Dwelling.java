package game.engine.buildings;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Profession;

import java.util.ArrayList;

public abstract class Dwelling extends Building{
    private int resLimit;

    private ArrayList<Colonist> residents;


    public Dwelling(String name, int woodCost, int stoneCost, int limit, Class<? extends Profession> compatible,int resLimit,int storage) {
        super(name, limit, null,storage,BuildingType.DWELLING);
        this.resLimit = resLimit;
        this.residents = new ArrayList<>();
    }
    @Override
    public BuildCategory getCategory() { return BuildCategory.DWELLINGS; }

    public void addResident(Colonist resident){
        if((residents.size()+1)<=resLimit){
            resident.setDwelling(this);
            residents.add(resident);
        }

    }
}
