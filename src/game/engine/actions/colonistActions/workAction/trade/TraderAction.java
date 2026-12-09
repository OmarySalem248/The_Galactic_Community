package game.engine.actions.colonistActions.workAction.trade;

import game.engine.actions.colonistActions.genericMacroActions.FetchAction;
import game.engine.actions.colonistActions.genericMicroActions.MoveAction;
import game.engine.actions.colonistActions.workAction.WorkAction;
import game.engine.actions.queue.QueuedAction;
import game.engine.buildings.SellOrder;
import game.engine.buildings.workplaces.Exomarket;
import game.engine.colonist.ActionManager;
import game.engine.colonist.memory.search.ClassSearch;
import game.engine.event.GameEvent;
import game.engine.event.GameEventType;
import game.engine.event.events.SaleEvent;
import game.engine.map.tiles.Coords;

/**
 * Trader's work:
 * 1. report to the assigned Exomarket;
 * 2. sell whatever the market already holds towards the oldest open sell orders;
 * 3. for the oldest order still short (and whose item search isn't on cooldown), fetch the rest
 *    from storage into the market, then sell it;
 * 4. otherwise wait for sell orders.
 * Each sale goes through the SALE event and is divided by the market's split (the trader gets the seller's share).
 */
public class TraderAction extends WorkAction {

    private boolean reported = false;
    private FetchAction fetch = null;

    public TraderAction(ActionManager colonist) {
        super("Going to the Exomarket", colonist);
    }

    private Exomarket market() {
        return colonist.getAssignedBuilding() instanceof Exomarket m ? m : null;
    }

    @Override
    public void updateQueue() {
        Exomarket market = market();
        if (market == null) {
            setComplete(true);
            return;
        }
        if (fetch != null) {
            if (!fetch.getComplete()) return;
            fetch = null;
        }
        if (getMicroQueue().isQueued(MoveAction.class)) return;

        // Sell what has arrived, even past the end of the shift: nothing is left lying in the market
        for (SellOrder order : market.getOrders()) sell(market, order);
        if (!colonistam.status().getshouldWork()) return;

        Coords coords = market.getRealCoords();
        if (!reported) {
            if (!colonistam.getCurrentTile().same(coords)) {
                setName("Going to the Exomarket");
                queueAction(new QueuedAction(new MoveAction(colonistam, coords, false), 10, true, true));
                return;
            }
            reported = true;
        }

        for (SellOrder order : market.getOrders()) {
            if (colonistam.getMemory().isClassOnCooldown(order.getItemClass(), now())) continue;
            setName("Fetching " + order.getItemClass().getSimpleName() + " to sell");
            fetch = new FetchAction(colonistam, new ClassSearch(order.remaining(), coords, coords, order.getItemClass()),
                    coords, market.getInv());
            queueAction(new QueuedAction(fetch, 30, true, false));
            return;
        }

        if (!colonistam.getCurrentTile().same(coords)) {
            queueAction(new QueuedAction(new MoveAction(colonistam, coords, false), 10, true, true));
            return;
        }
        setName("Waiting for sell orders");
    }

    private void sell(Exomarket market, SellOrder order) {
        int credits = market.sell(order);
        if (credits <= 0) return;
        String what = order.getItemClass().getSimpleName() + " at the Exomarket";
        colonistam.getEventBus().fire(new GameEvent<>(GameEventType.SALE,
                new SaleEvent(credits, market.getSplit(), colonist, what)));
        colonistam.record(timelineImportance(), timelineCategory(), colonist, "sold " + order.getItemClass().getSimpleName()
                + " for " + credits + " credits");
    }

    private int now() {
        return colonistam.getTime() != null ? colonistam.getTime().tick() : 0;
    }

    /** Not while carrying goods to the market (they'd be lost). */
    @Override
    public boolean canStopNow() {
        return fetch == null || !fetch.isCarrying();
    }
}
