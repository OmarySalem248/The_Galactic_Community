package game.engine;

import game.engine.buildings.dwelling.House;
import game.engine.colonist.ActionManager;
import game.engine.colonist.Colonist;
import game.engine.colonist.ColonistAvatar;
import game.engine.economy.Payroll;
import game.engine.event.EventManager;
import game.engine.event.GameEventBus;
import game.engine.event.timeline.Timeline;
import game.engine.inventory.Resources;
import game.engine.map.tiles.Tile;
import game.engine.map.GameMap;
import game.engine.time.GameClock;
import game.engine.modes.AssignMode;
import game.engine.modes.BuildMode;

public class Game {

    private final EventManager eman;
    private int turn;

    private GameMap map;
    private Colony colony;

    private final GameEventBus eventBus = new GameEventBus();

    private GameClock clock;
    private final Timeline timeline;

    private BuildMode buildMode = new BuildMode();
    private final AssignMode assignMode = new AssignMode();
    private String status;

    public Game() {
        this.turn = 1;

        this.map = GameMap.getBasicMap();
        this.colony = new Colony( new Resources(20, 15, 10),map);
        int x = 10;
        int y= 12;
        for(Colonist c: this.colony.getColonists()){

            House house = new House();
            house.addResident(c);
            Tile startingTile = map.getTile(x,y);
            ColonistAvatar avatar = new ColonistAvatar(c,map.getTile(x,y));
            avatar.setActionManager(new ActionManager(avatar, startingTile, eventBus));
            this.map.placeBuilding(house,x,y);
            map.addAvatar(avatar);
            x++;
            y++;
        }
        this.eman = new EventManager(this, eventBus);
        this.status = this.colony.getStatus();

        this.clock = new GameClock(this);
        clock.schedule(new Payroll(colony, eventBus), Payroll.INTERVAL); // wages, every hour on the hour
        this.timeline = new Timeline(eventBus, clock);

    }

    public int getTurn() {
        return turn;
    }

    public GameClock getClock() {
        return clock;
    }

    public GameMap getMap() {
        return map;
    }


    public String getStatus(){
        return this.colony.getStatus();
    }
    public GameEventBus getEventBus() {
        return eventBus;
    }

    public Timeline getTimeline() {
        return timeline;
    }


    public Colony getColony() {
        return colony;
    }

    public void addColonist(Colonist c, Tile starting){
        colony.addColonist(c);
        map.addAvatar(new ColonistAvatar(c,starting));
    }


    public BuildMode getBuildMode() {
        return buildMode;
    }

    public AssignMode getAssignMode() {
        return assignMode;
    }
}
