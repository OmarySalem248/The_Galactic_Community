package game.engine.colonist.career.profession;

import game.engine.colonist.Colonist;
import game.engine.inventory.Resources;
import game.engine.time.GameTime;

public class Unemployed extends Profession{
    public Unemployed() {
        super("Unemployed", null,null);
    }

    public Resources work(Colonist colonist, int usedEnergy) {
        return new Resources(0, 0, 0);
    }
    public String getName() { return "Unemployed"; }
    @Override
    public boolean isItWorkHours(GameTime time){
        return false;
    }
}
