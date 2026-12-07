package game.engine.event;

import game.engine.inventory.Resources;

public record GameEvent<T>(GameEventType type, T data) {}
