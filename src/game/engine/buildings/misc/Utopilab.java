package game.engine.buildings.misc;

import game.engine.Game;
import game.engine.buildings.Building;
import game.engine.buildings.BuildingType;
import game.engine.inventory.items.resources.Stone;
import game.engine.inventory.items.resources.Wood;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.UtopilabPanel;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the player designs and grows new utopians for credits. Each {@link GrowthTube} grows one at a
 * time. The tube count and the point cap are fields so building upgrades can raise them later.
 */
public class Utopilab extends Building {

    public static final int START_TUBES = 1;
    public static final int START_POINT_CAP = 200;

    private final List<GrowthTube> tubes = new ArrayList<>();
    private int pointCap = START_POINT_CAP;
    private boolean requireHome = true;
    private UtopilabPanel panel;

    public Utopilab() {
        super("Utopilab", 20, BuildingType.LAB);
        for (int i = 0; i < START_TUBES; i++) tubes.add(new GrowthTube(this));
    }

    @Override
    public void setNeededRes() {
        addNeededRes(new Wood(), 80);
        addNeededRes(new Stone(), 80);
    }

    public synchronized List<GrowthTube> getTubes() { return List.copyOf(tubes); }

    public synchronized int getTubeCount() { return tubes.size(); }

    /** An empty tube, or null if every tube is in use. */
    public synchronized GrowthTube getFreeTube() {
        return tubes.stream().filter(GrowthTube::isEmpty).findFirst().orElse(null);
    }

    /** Most creator points one utopian can use. */
    public synchronized int getPointCap() { return pointCap; }

    /** Whether new utopians need a free home to come out. */
    public synchronized boolean isRequireHome() { return requireHome; }

    public synchronized void setRequireHome(boolean requireHome) { this.requireHome = requireHome; }

    /** The designer panel. Needs the game for credits, the clock and homes, so not {@link #buildPanel()}. */
    public BuildingStatPanel getPanel(Game game) {
        if (panel == null) panel = new UtopilabPanel(this, game);
        return panel;
    }
}
