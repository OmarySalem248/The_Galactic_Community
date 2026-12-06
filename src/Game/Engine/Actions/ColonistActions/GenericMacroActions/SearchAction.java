package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.CheckAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.CollectDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.DepositDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Buildings.BuildingType;
import Game.Engine.Colonist.ActionManager;


import Game.Engine.Colonist.Memory.Search.ClassSearch;
import Game.Engine.Colonist.Memory.Search.Search;
import Game.Engine.Colonist.Memory.Search.SearchResult;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.Item;
import Game.Engine.Inventory.Items.ItemStack;
import Game.Engine.Map.MemoryMap;
import Game.Engine.Map.Tiles.BuildingSnapshot;
import Game.Engine.Map.Tiles.Coords;
import Game.Engine.Map.Tiles.MemoryTile;
import Game.Engine.Map.Tiles.Tile;
import Game.Engine.Colonist.Memory.FOVCalculator;

import javax.print.attribute.standard.Destination;
import java.util.*;

import static Game.Engine.Actions.ColonistActions.GenericMacroActions.SearchStage.DELIVERING;
import static Game.Engine.Buildings.BuildingType.STORAGE;


public class SearchAction extends MacroAction {

    private Delivery delivery;

    private final Search search;
    private Tile foundTile = null;
    private int tilesExplored = 0;
    private SearchStage stage = SearchStage.COLLECTING;


    private BuildingSnapshot target;
    private static final int MAX_TILES = 20 * 20 * 4;

    /** Where found goods are deposited at the search's destination; null = that building's own inventory. */
    private final Inventory depositInto;

    public SearchAction(ActionManager colonist, Search search) {
        this(colonist, search, null);
    }

    /**
     * Search for goods and deposit them into a specific inventory at the search's destination
     * (e.g. a building project's partition at the engineering hub).
     */
    public SearchAction(ActionManager colonist, Search search, Inventory depositInto) {
        super("Search", colonist);
        this.search = search;
        this.depositInto = depositInto;
        this.delivery = new Delivery();
        carries(delivery);
    }

    /** How many items this search has picked up and is still holding. */
    public int getCarried() { return collectedSoFar(); }

    public Tile getFoundTile() { return foundTile; }
    public boolean wasSuccessful() { return foundTile != null; }
    public Search getSearch() { return search; }

    public void setStage(SearchStage stage){
        this.stage = stage;
    }

    @Override
    public void updateQueue() {
        switch (stage) {
            case COLLECTING:
                Tile current = colonistam.getCurrentTile();
                MemoryMap memoryMap = colonistam.getMemoryMap();
                updateTargetMemory(memoryMap);
                if (notAtTarget(current)) {

                    if (memoryMap.getSnaps().containsKey(STORAGE)) {
                        Collection<BuildingSnapshot> potentialStor = memoryMap.getSnaps().get(STORAGE).values();
                        if (!potentialStor.isEmpty()) {
                            for (BuildingSnapshot snap : potentialStor) {
                                if (target == null) {
                                    target = snap;
                                } else {
                                    if (snap.hasInventoryData()) {
                                        if (betterResources(snap.getInventory())) {
                                            target = snap;
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (target != null && !getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, target.coords()), 10, true, true));
                    } else if (target == null) {
                        MemoryTile next = colonistam.getMemory().wanderUnexplored((MemoryTile) memoryMap.getTileByCoords(current.getCoords()));
                        if (next != null && !getMicroQueue().isQueued(MoveAction.class)) {
                            queueAction(new QueuedAction(new MoveAction(colonistam, next.getCoords()), 30, false, true));
                            // Not found — count the tile toward giving up
                            tilesExplored++;
                        }
                    }
                } else {
                    if (current.same(target.coords())) {
                        if (current.hasBuilding()) {
                            if (current.getBuilding().getBType() == STORAGE) {
                                var inv = current.getBuilding().getInv();
                                // Single collection path: one handful per collect, never more than still needed.
                                if (getMicroQueue().isQueued(CollectDeliveryAction.class)) break;
                                int remaining = search.getQuantity() - collectedSoFar();
                                if (remaining > 0 && search.invMatches(inv)) {
                                    foundTile = current;
                                    queueAction(new QueuedAction(
                                            new CollectDeliveryAction(colonistam, delivery, inv, search, remaining), 30, true, false));
                                } else if (collectedSoFar() > 0) {
                                    // Got everything asked for, or all this storage had
                                    recordSuccess();
                                    setStage(DELIVERING);
                                } else {
                                    // Storage doesn't have it — give up instead of waiting here
                                    recordFailure();
                                    setComplete(true);
                                }

                            }
                        }
                    }
                }


                if (tilesExplored >= MAX_TILES) {
                    recordFailure();
                    setComplete(true);
                }
                break;
            case DELIVERING:
                if(delivery.isEmpty()){
                    System.out.println("done!");
                    setComplete(true);
                    return;
                }
                if (!colonistam.getCurrentTile().getCoords().equals(search.getDest()) ) {
                    System.out.println("goin");
                    if(!getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, search.getDest()), 30, false, true));
                    }
                }else{
                    Building build = colonistam.getCurrentTile().getBuilding();
                    System.out.println(build);
                    Inventory into = depositInto != null ? depositInto : (build != null ? build.getInv() : null);
                    if(into != null && !getMicroQueue().isQueued(DepositDeliveryAction.class)) {
                        queueAction(new QueuedAction(new DepositDeliveryAction(colonistam, delivery, into),30,true,false));
                    }
                }


        }


    }






    /** Refresh the target snapshot from memory, or drop it if the colonist no longer remembers it. */
    private void updateTargetMemory(MemoryMap memoryMap) {
        if (target == null) return;
        var ofType = memoryMap.getSnaps().get(target.type());
        target = (ofType == null) ? null : ofType.get(target.id());
    }

    /** Total items currently held in this search's delivery. */
    private int collectedSoFar() {
        int total = 0;
        for (ItemStack s : delivery.getItems()) total += s.getQuantity();
        return total;
    }

    private boolean notAtTarget(Tile current) {
        if(target == null){
            return true;
        }
        return !target.coords().equals(current.getCoords());

    }

    private boolean betterResources(Inventory inventory) {
        if(target == null){
            return true;
        }
        if(!target.hasInventoryData()){
            return true;
        }
        Inventory targetinv = target.getInventory();

        float currentsuit = search.getSuitability(targetinv);
        float newsuit = search.getSuitability(inventory);
        return newsuit > currentsuit;
    }

    private void recordSuccess() {
        long tick = colonistam.getTime().tick();
        if (search instanceof ClassSearch cs) {
            colonistam.getMemory().recordClassSearch(cs.getItemClass(), SearchResult.SUCCESS, tick, foundTile);
        } else if (search instanceof Game.Engine.Colonist.Memory.Search.TypeSearch ts) {
            colonistam.getMemory().recordTypeSearch(ts.getType(), SearchResult.SUCCESS, tick, foundTile);
        }
    }

    private void recordFailure() {
        long tick = colonistam.getTime().tick();
        if (search instanceof ClassSearch cs) {
            colonistam.getMemory().recordClassSearch(cs.getItemClass(), SearchResult.FAILED, tick, null);
        } else if (search instanceof Game.Engine.Colonist.Memory.Search.TypeSearch ts) {
            colonistam.getMemory().recordTypeSearch(ts.getType(), SearchResult.FAILED, tick, null);
        }
    }
}