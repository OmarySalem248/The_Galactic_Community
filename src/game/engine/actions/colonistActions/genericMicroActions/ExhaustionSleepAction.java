package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.colonist.ActionManager;

/** A collapsed Utopian sleeps where they stand, just long enough to get home. */
public class ExhaustionSleepAction extends SleepAction {
    public ExhaustionSleepAction(ActionManager colonist) {
        super("Exhausted sleep", colonist);
    }

    @Override
    protected boolean rested() {
        return colonist.getEnergy() >= 150 + colonist.getAge() * 2;
    }
}
