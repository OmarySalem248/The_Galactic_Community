package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.actions.colonistActions.ColonistAction;
import game.engine.colonist.ActionManager;

public abstract class MicroAction extends ColonistAction {
    public MicroAction(String name, ActionManager colonist) {
        super(name, colonist);
    }


}
