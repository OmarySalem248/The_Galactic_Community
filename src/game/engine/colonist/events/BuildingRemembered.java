package game.engine.colonist.events;

import game.engine.buildings.BuildingType;

/** They now remember a building of a type they didn't know of before. */
public record BuildingRemembered(BuildingType type) implements ColonistEvent {}
