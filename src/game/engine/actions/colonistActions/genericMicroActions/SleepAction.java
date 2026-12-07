package game.engine.actions.colonistActions.genericMicroActions;

import game.engine.colonist.ActionManager;
import game.engine.actions.colonistActions.genericMicroActions.MicroAction;

public class SleepAction  extends MicroAction {
    private int tick;
    public SleepAction(ActionManager colonist) {
        super("Sleep", colonist);
        tick = 0;

    }

    @Override
    public boolean execute() {

        colonistam.sleep();


        tick++;
        if(tick%60 ==0) {
            colonist.modEnergy(50);
        }
        colonist.setStatus("zzzzzzzzzz");

        if ((colonist.getEnergy() >= 900 && colonistam.status().getshouldWork() && !colonistam.getWorkDone())||(colonist.getEnergy() >= 1000)){
            colonistam.wake();
            return true;
        }
        return false;
    }
}
