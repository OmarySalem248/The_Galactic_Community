package game.engine.colonist.events;

import game.engine.Game;
import game.engine.buildings.BuildingType;
import game.engine.colonist.ActionManager;
import game.engine.colonist.ColonistAvatar;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ColonistEventsTest {

    private static ActionManager anyone(Game game) {
        ColonistAvatar av = game.getMap().getAvatars().getFirst();
        return av.getActionManager();
    }

    @Test
    void walletChangesAreHandledOnTheColonistsNextTickNotWhenFired() throws InterruptedException {
        Game game = new Game();
        ActionManager am = anyone(game);
        List<Integer> seenBalances = new ArrayList<>();
        am.events().subscribe(WalletChanged.class, e -> seenBalances.add(am.getColonist().getWallet().getBalance()));

        Thread payer = new Thread(() -> am.getColonist().getWallet().add(50, "test"));
        payer.start();
        payer.join();
        assertTrue(seenBalances.isEmpty(), "handled before the colonist's tick");

        game.getClock().tickOnce();
        assertEquals(List.of(am.getColonist().getWallet().getBalance()), seenBalances);

        game.getClock().tickOnce();
        assertEquals(1, seenBalances.size(), "handled again on a later tick");
    }

    @Test
    void anyoneCanFireOnAColonistsBus() {
        Game game = new Game();
        ActionManager am = anyone(game);
        List<BuildingType> remembered = new ArrayList<>();
        am.events().subscribe(BuildingRemembered.class, e -> remembered.add(e.type()));

        am.events().fire(new BuildingRemembered(BuildingType.MARKET));
        assertTrue(remembered.isEmpty());
        game.getClock().tickOnce();
        // fired before the tick, so handled first; the tick's own vision may add real ones after it
        assertEquals(BuildingType.MARKET, remembered.getFirst());
    }
}
