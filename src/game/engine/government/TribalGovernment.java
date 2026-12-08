package game.engine.government;

import game.engine.buildings.Building;
import game.engine.buildings.EmployingBuilding;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.*;
import game.engine.Colony;

public class TribalGovernment extends Government {

    private Colonist successor;

    public TribalGovernment(Colony colony, Colonist leader) {

        super(colony, leader);
        leadership = (Leader) leader.getProfession();
    }


    @Override
    public GovernmentType getType() { return GovernmentType.TRIBAL; }

    @Override
    public boolean setLeader(Colony colony) {
        if(leadership.getSuccessor() != null) {
            leader = leadership.getSuccessor() ;
            leader.setProfession(new TribeLeader());
            return true;
        }
        return false;
    }

    @Override
    public void assignJobs() {
        int surplus = colony.getNetfoodprod() - colony.getFoodDemand();
        boolean needFarmers = surplus<0;


        for (Colonist c : colony.getColonists()) {
            if (c.getAge() < 16 || c == leader) continue;
            if (c.getAssignedBuilding() != null) continue;

            if (needFarmers) {
                EmployingBuilding vac = findVac("Farm");
                if(vac != null){
                    c.setProfession(new Farmer());
                    assignToBuilding(c,vac);
                }
            }
        }
    }

    private EmployingBuilding findVac(String buildingType){
        for (Building b : colony.getBuildings()) {
            if (b instanceof EmployingBuilding e && e.getName().contains(buildingType) && e.hasVacancy()) {
                return e;
            }
        }
        return null;
    }

    private void assignToBuilding(Colonist c, EmployingBuilding b) {
        c.assignBuilding(b);
        if(c.getEnergy()<5){
            c.feedExtra(5);
        }
    }
    public Colonist getSuccessor(){
        return leadership.getSuccessor();
    }


    public void setSuccessor(Colonist successor){
        this.successor = successor;
    }
}
