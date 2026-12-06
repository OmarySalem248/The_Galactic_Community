package Game.Engine.Colonist;

import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.Dwelling;
import Game.Engine.Colonist.Career.ColonistCareer;
import Game.Engine.Colonist.Career.Job.Job;
import Game.Engine.Colonist.Personality.Personality;
import Game.Engine.Colonist.Personality.PersonalityFactory;
import Game.Engine.Colonist.Career.Profession.Profession;
import Game.Engine.Colonist.Career.Profession.ProfessionRegistry;
import Game.Engine.Colony;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Relationships.Relationship;
import Game.Engine.Relationships.RelationshipSet;
import Game.Engine.Relationships.RelationshipType;



import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public class Colonist {
    private String name;


    private ColonistCareer career = new ColonistCareer();
    private int id;
    private int energy;
    private int baseProductivity;
    private Building assignedBuilding;
    private int age;
    private int ageMonths;
    private int hp;
    private Colonist bioFather;
    private Colonist bioMother;
    private ArrayList<Colonist> children;
    private String status;
    private volatile long interactingUntil = Long.MIN_VALUE; // game tick an ongoing interaction ends

    public boolean isInteractingAt(long tick)   { return tick < interactingUntil; }
    public void setInteractingUntil(long tick)  { this.interactingUntil = tick; }
    private RelationshipSet relationships;

    private PersonalityFactory personalityFactory;

    private int favourability;

    private int tendcount = 0;

    private char sex;

    private Personality personality;
    private boolean isMarried;

    private char sexuality;

    private boolean taken;
    private Colony colony;
    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(0);

    private Pregnancy pregnancy;
    private Dwelling dwelling = null;
    protected int postpartumTimer = 0;

    // ----- Composition: profession object -----

    private Colonist partner;

    private int hunger =0;

    private Inventory inv = new Inventory(100);





    public Colonist(Colony colony, String name, Profession profession, int age, int energy, int baseProductivity, char sex, Personality personality) {
        this.name = name;
        setProfession(profession);
        this.age = age;
        this.ageMonths = 0;
        this.energy = energy;
        this.baseProductivity = baseProductivity;
        this.hp = 100;
        this.children = new ArrayList<>();
        this.relationships = new RelationshipSet(this);
        this.status = "Where am I?";
        this.sex = sex;
        this.sexuality ='S';
        this.personality = personality;
        this.favourability = 0;
        this.taken = false;
        this.colony = colony;
        this.isMarried = false;
        Random id = new Random();
        this.id = ID_GENERATOR.incrementAndGet();
    }
    public Colonist(Colony colony,String name,char sex) {
        this.name = name;
        setProfession(ProfessionRegistry.get("Unemployed"));
        this.age = 0;
        this.ageMonths = 0;
        this.energy = 1;
        this.baseProductivity = 1;
        this.hp = 100;
        this.children = new ArrayList<>();
        this.relationships = new RelationshipSet(this);
        this.status = " ";
        this.sex = sex;
        personalityFactory = new PersonalityFactory();
        this.personality = personalityFactory.randomPersonality();
        this.taken = false;
        this.colony = colony;
        this.isMarried = false;
        Random id = new Random();
        this.id = ID_GENERATOR.incrementAndGet();
    }

    // ----- Basic getters and setters -----
    public String getName() { return name; }

    public int getHunger(){return hunger;}

    public int getEnergy() { return energy; }

    public void addtendcount(){
        tendcount++;
    }

    public int getTendcount(){
        return tendcount;
    }
    public void setEnergy(int energy) { this.energy = Math.max(0, Math.min(energy, 100)); }
    public int getAge() { return age; }

    public int getAgeMonths() { return ageMonths; }
    public int getHealth() { return hp; }
    public Personality getPersonality(){return personality;}
    public Profession getProfession;
    public int getFavourability(){return favourability;}
    public void modFavourability(int change){ favourability += change;}

    public boolean getTaken(){return taken;}

    public void setTaken(Boolean taken){this.taken = taken;}
    public void togglesexuality(char sexuality){
        this.sexuality = sexuality;
    }
    public char getSex(){
        return sex;
    }
    public char  getSexuality(){
        return sexuality;
    }
    public RelationshipSet getRelationships() { return relationships; }

    public void setDwelling(Dwelling dwelling){
        this.dwelling = dwelling;
    }

    public void setParents(Colonist mom, Colonist dad) {
        this.bioMother = mom;
        this.bioFather = dad;
        Relationship maternal = new Relationship(this,bioMother,"Mother");
        maternal.adjustValue(RelationshipType.FAMILIAL,10);
        Relationship paternal = new Relationship(this,bioFather,"Father");
        paternal.adjustValue(RelationshipType.FAMILIAL,10);
        this.relationships.addRelationship(maternal);
        this.relationships.addRelationship(paternal);
        Relationship child1 = new Relationship(bioFather,this,"Child");
        Relationship child2 = new Relationship(bioMother,this,"Child");
        bioFather.getRelationships().addRelationship(child1);
        bioMother.getRelationships().addRelationship(child2);
        bioMother.children.add(this);
        bioFather.children.add(this);

    }

    public boolean isAlive() { return hp >= 0; }

    public void takeDamage(int dmg) {
        hp -= dmg;
        if (hp < 0) hp = 0;
    }
    public int getPostpartumTimer(){
        return postpartumTimer;
    }



    public int getFoodConsumption() {
        return energy; // or you can tweak this later
    }

    public void feedExtra(int extraFood) {
        int energyGain = extraFood;
        setEnergy(energy + energyGain);
    }

    public Building getAssignedBuilding() { return assignedBuilding; }




    public void assignBuilding(Building building) {
        if (building.getColonists().size() < building.getColonlimit()) {
            building.addColonist(this);
            this.assignedBuilding = building;
        }
    }

    public void unassignBuilding() {
        if (assignedBuilding != null) {
            assignedBuilding.getColonists().remove(this);
            assignedBuilding = null;
        }
    }
    public Dwelling getDwelling() { return dwelling; }

    public void age() {
        ageMonths += 1;
        if (ageMonths == 12) {
            ageMonths = 0;
            age += 1;
        }
        if(age > 80){
            hp -= 1;
        }

        if (postpartumTimer > 0) {
            postpartumTimer--;
        }
    }
    public void setPregnancy(Pregnancy pregnancy){
        this.pregnancy = pregnancy;
    }




    public String getOccupation() {
        return getProfession() != null ? getProfession() .getName() : "Unassigned";
    }



    // ----- Children and family -----
    public ArrayList<Colonist> getChildren() { return children; }
    public Colonist getBioFather() { return bioFather; }
    public Colonist getBioMother() { return bioMother; }

    // ----- Status -----
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return name + " (" + getOccupation() + ")";
    }

    public Profession getProfession() {
        return  career.getCurrentProf();
    }

    public Job getJob() {
        return  career.getActiveJob();
    }

    public void setProfession(Profession profession) {

        career.setCurrentProf(profession);

        if (this.getAssignedBuilding() != null &&
                !this.getAssignedBuilding().isJobCompatible(this)) {
           this.unassignBuilding();
        }
    }

    public Colonist getBiofather() {
        return bioFather;
    }
    public Colonist getBiomother() {
        return bioMother;
    }

    public boolean isAttractedTo(Colonist c2) {
        switch (this.getSexuality()) {
            case 'S':
                return this.getSex() != c2.getSex();
            case 'G':
                return this.getSex() == c2.getSex();
            case 'B':
                return true;
            default:
                return false;
        }
    }


    public Colony getColony() {
        return colony;
    }

    public Pregnancy getPregnancy() {
        return pregnancy;
    }

    public boolean isMarried() {

        return isMarried;
    }
    public boolean isSibling(Colonist other) {
        if (other == null || other == this) return false;


        if (this.bioMother != null && this.bioMother == other.bioMother)
            return true;


        if (this.bioFather != null && this.bioFather == other.bioFather)
            return true;


        return false;
    }
    public boolean isRelated(Colonist other) {
        if (other == null || other == this) return false;


        boolean sharedMother = this.bioMother != null && this.bioMother == other.bioMother;
        boolean sharedFather = this.bioFather != null && this.bioFather == other.bioFather;

        if (sharedMother || sharedFather) return true;


        if (this.children.contains(other) || other.children.contains(this)) return true;


        return false;
    }


    public boolean isEngagedTo(Colonist c2) {
        return (this.partner == c2);
    }

    public void setEngagedTo(Colonist c2) {
        this.partner = c2;
    }

    public int getId() {
        return id;
    }

    public String getProfessionName() {
        return getProfession.getName();
    }

    public String getAssignedBuildingName() {
        if(assignedBuilding != null){
            return assignedBuilding.getName();
        }
        return "None";
    }


    /**
     * How many items a miner takes off a mine tile with each MineAction.
     * Basic miners take 1; skills and tools will raise this later.
     */
    public int getMiningAbility() {
        return 1;
    }

    public int getProductivity() {
        return baseProductivity + energy/200;
    }

    public void modEnergy(int num) {
        int newen = energy + num;
        if(newen<1000){
            energy = newen;
        }
        else{
            energy = 1000;
        }
    }

    public void modHunger(int num){
        hunger += num;
    }

    public int getEffort() {
        return 15*baseProductivity + (age/20) - (energy/100);
    }

    public Inventory getInventory() {
        return inv;
    }



}

