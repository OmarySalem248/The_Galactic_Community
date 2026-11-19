package Game.Engine.Actions.ColonistActions.GenericMacroActions;

import Game.Engine.Actions.ColonistActions.GenericMicroActions.CollectDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.DepositDeliveryAction;
import Game.Engine.Actions.ColonistActions.GenericMicroActions.MoveAction;
import Game.Engine.Actions.Queue.QueuedAction;
import Game.Engine.Buildings.Building;
import Game.Engine.Colonist.ActionManager;
import Game.Engine.Inventory.Delivery;
import Game.Engine.Inventory.Inventory;
import Game.Engine.Inventory.Items.ItemType;

public class StoreAction extends MacroAction{
    private Delivery delivery;

    private Building dest;
    private Inventory origin;
    private ItemType type;
    private SearchStage stage = SearchStage.COLLECTING;
    public StoreAction(ActionManager colonist, Building dest, Inventory origin, ItemType type) {
        super("Store", colonist);
        this.delivery = new Delivery();
        this.dest = dest;
        this.origin = origin;
        this.type = type;
    }

    @Override
    public void updateQueue() {
        switch (stage) {
            case SearchStage.COLLECTING:
                if(!colonist.getInventory().isFull() && origin.hasType(type)){
                    if(!getMicroQueue().isQueued(CollectDeliveryAction.class)) {
                        queueAction(new QueuedAction(new CollectDeliveryAction(colonistam, delivery, origin,type),30,true,false));
                    }
                }else{
                    setStage(SearchStage.DELIVERING);
                }
            case DELIVERING:
                if(delivery.isEmpty()){
                    System.out.println("done!");
                    setComplete(true);
                    return;
                }
                if (!colonistam.getCurrentTile().getCoords().equals(dest) ) {
                    System.out.println("goin");
                    if(!getMicroQueue().isQueued(MoveAction.class)) {
                        queueAction(new QueuedAction(new MoveAction(colonistam, dest.getRealCoords()), 30, false, true));
                    }
                }else{
                    Building build = colonistam.getCurrentTile().getBuilding();
                    System.out.println(build);
                    if(build != null && !getMicroQueue().isQueued(DepositDeliveryAction.class)) {
                        queueAction(new QueuedAction(new DepositDeliveryAction(colonistam, delivery, build.getInv()),30,true,false));
                    }
                }
        }


    }
    private void setStage(SearchStage stage){
        this.stage = stage;
    }
}
