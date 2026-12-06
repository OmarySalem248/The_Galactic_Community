package Game.Engine.Actions.ColonistActions.GenericMacroActions;

public enum SearchStage {
    COLLECTING,
    DELIVERING,
    RETURNING   // destination couldn't take everything: bring the rest back to where it came from
}
