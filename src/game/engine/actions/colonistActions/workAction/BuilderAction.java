package game.engine.actions.colonistActions.workAction;

import game.engine.colonist.ActionManager;

public class BuilderAction extends WorkAction{
    public BuilderAction(ActionManager colonist) {
        super("Building", colonist);
    }

    @Override
    public boolean execute() {
        return false;
    }

    @Override
    public void updateQueue() {

    }
}
