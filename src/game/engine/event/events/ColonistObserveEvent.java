package game.engine.event.events;

import game.engine.event.domain.MapEvent;

import game.engine.colonist.ActionManager;
import game.engine.map.tiles.Tile;

/**
 * Fired when a colonist wants to observe their immediate 3x3 surroundings.
 * GameMap populates the result and calls back via ActionManager.receiveImmediate().
 */
public record ColonistObserveEvent(ActionManager actionManager, Tile origin) implements MapEvent {}