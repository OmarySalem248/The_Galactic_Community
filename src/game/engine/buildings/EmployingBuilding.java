package game.engine.buildings;

import game.engine.colonist.Colonist;

import java.util.ArrayList;

/**
 * A building colonists can be assigned to work at. Each one decides who it accepts with
 * {@link #canAssign}. What kind of building it is (workplace, restaurant...) is its {@link BuildingType}.
 */
public abstract class EmployingBuilding extends Building {

    private final int colonlimit;
    private final ArrayList<Colonist> colonists = new ArrayList<>();

    public EmployingBuilding(String name, int limit, int storage, BuildingType type) {
        super(name, storage, type);
        this.colonlimit = limit;
    }

    /** Whether {@code c} may be assigned to work here (not counting vacancy; see {@link #hasVacancy}). */
    public abstract boolean canAssign(Colonist c);

    public int getColonlimit() { return colonlimit; }
    public ArrayList<Colonist> getColonists() { return colonists; }
    public boolean hasVacancy() { return colonists.size() < colonlimit; }
    public void addColonist(Colonist colonist) { colonists.add(colonist); }

    @Override
    public String getName() { return name + " " + colonists.size(); }
}
