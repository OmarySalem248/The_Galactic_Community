package game.engine.event;

import game.engine.time.Tickable;

public record ScheduleRequest(Tickable target, long delay) {}