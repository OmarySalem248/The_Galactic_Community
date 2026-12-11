package game.engine.colonist.events;

/**
 * Events on one Utopian's own bus ({@code ActionManager.events()}): things about them that their
 * desires and noticers react to. Anyone may fire, on any thread; they're handled at the start of that
 * Utopian's next tick, on their own thread.
 */
public interface ColonistEvent {}
