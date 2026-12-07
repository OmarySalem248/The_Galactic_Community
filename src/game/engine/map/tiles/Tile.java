package game.engine.map.tiles;


import game.engine.buildings.Building;
import game.engine.buildings.projects.BuildingProject;
import game.engine.colonist.ColonistAvatar;
import game.engine.environment.EnviroObject;
import game.engine.event.GameEvent;
import game.engine.event.GameEventBus;
import game.engine.event.GameEventType;
import game.engine.event.events.TileGetNeighboursEvent;
import game.engine.map.GameMap;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tile.java
 * Represents a single cell on the map.
 */
public class Tile {
    private BuildingProject buildProject = null;

    private Coords coords;
    public final int col, row;
    public Building building;
    private final List<ColonistAvatar> colonists = new CopyOnWriteArrayList<>();

    public Tile(int col, int row) {
        this.col      = col;
        this.row      = row;
        this.building = null;
        this.coords = new Coords(col, row);


    }


    public Coords getCoords() {
        return coords;
    }

    public boolean sameCoords(Tile other){
        return coords.equals(other.getCoords());
    }
    public boolean same(Coords other){
        return coords.equals(other);
    }

    public boolean hasBuilding() {
        return building != null;
    }

    public void colonistEnter(ColonistAvatar c){
        colonists.add(c);
    }

    public void colonistExit(ColonistAvatar c){
        colonists.remove(c);
    }


    public void placeBuilding(Building building){
        building.setTileCoords(this);
        building.setCoords(this.coords);
        this.building = building;
    }

    @Override
    public String toString() {
        return "Tile[" + col + "," + row + (hasBuilding() ? " " + building : "") + "]";
    }

    public List<ColonistAvatar>getColonists() {
        return colonists;
    }

    public boolean isEmpty() {
        return (!hasBuilding() && !hasEnviro() && getColonists().isEmpty());
    }
    public boolean blocksVision() {
        // Buildings and environmental objects (trees, rocks) block vision
        return hasBuilding() || hasEnviro();
    }

    /** Environmental objects can't be walked through; buildings can (colonists go inside them). */
    public boolean blocksMovement() {
        return hasEnviro();
    }

    // Swapped from colonist threads (tree felled) while others read it for FOV/pathing
    private volatile EnviroObject enviro = null;

    public EnviroObject getEnviro()  { return enviro; }
    public boolean hasEnviro()       { return enviro != null; }

    public void placeEnviro(EnviroObject obj) {
        if (obj != null) obj.setCoords(this.coords);
        this.enviro = obj;
    }
    public BuildingProject getBuildProject() { return buildProject; }
    public void setBuildProject(BuildingProject p) { this.buildProject = p; }

    public List<Tile> getNeighbours(GameEventBus eventBus) {

        List<Tile> neighbours = new ArrayList<>();
        eventBus.fire(new GameEvent<>(GameEventType.TILE_NEIGHBOURS,new TileGetNeighboursEvent(this, neighbours)));
        return neighbours;
    }

    public Building getBuilding() {
        return building;
    }


}
