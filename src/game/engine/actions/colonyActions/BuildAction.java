package game.engine.actions.colonyActions;

import game.engine.buildings.Building;
import game.engine.Colony;
import game.engine.map.tiles.Tile;

public class BuildAction extends ColonyAction {
    private Building building;
    private Tile tile;

    public BuildAction(Building building, Tile tile) {
        super("Build " + building.getName());
        this.building = building;
        this.tile = tile;
    }

    @Override
    public boolean execute(Colony colony) {
            colony.addBuilding(building);
            tile.placeBuilding(building);
            building.setcoords(tile);
            return true;


    }

    public Building getBuilding() { return building; }
}
