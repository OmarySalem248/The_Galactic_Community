package game.engine.colonist.events;

/** Their wallet's balance changed. Handlers read the balance when they run: it may have moved again. */
public record WalletChanged() implements ColonistEvent {}
