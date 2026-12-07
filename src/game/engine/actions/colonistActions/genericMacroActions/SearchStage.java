package game.engine.actions.colonistActions.genericMacroActions;

public enum SearchStage {
    COLLECTING,
    DELIVERING,
    RETURNING   // destination couldn't take everything: bring the rest back to where it came from
}
