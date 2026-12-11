package game.engine.event.handlers;

import game.engine.Game;
import game.engine.event.GameEventBus;
import game.engine.event.events.EnviroDamageEvent;

/** Environment bus: damages trees and other map objects, and schedules regrowth. */
public class EnvironmentHandlers {
    public EnvironmentHandlers(Game game, GameEventBus bus) {
        bus.environment().subscribe(EnviroDamageEvent.class, hit -> {
            game.getMap().damageEnviro(hit);
            // Felled: the regrowth stage turns back into a tree after its tree class's growth time
            if (hit.result().sapling != null) {
                game.getClock().schedule(hit.result().sapling, hit.result().sapling.getGrowthTicks());
            }
        });
    }
}
