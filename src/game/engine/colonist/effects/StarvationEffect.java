package game.engine.colonist.effects;

import game.engine.colonist.Colonist;

/** Over 75 hunger with no food: hunger's mood loss plus 1 health every 60 ticks. */
public class StarvationEffect extends HungerEffect {

    public StarvationEffect() { super("Starvation"); }

    @Override
    public void tick(Colonist c, long tick) {
        super.tick(c, tick);
        if (tick % 60 == 0) c.takeDamage(1);
    }
}
