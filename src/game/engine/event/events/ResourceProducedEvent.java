package game.engine.event.events;

import game.engine.inventory.Resources;

public record ResourceProducedEvent(Resources produced, String sourceName) {}
