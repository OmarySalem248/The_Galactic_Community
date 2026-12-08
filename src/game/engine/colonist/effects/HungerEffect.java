package game.engine.colonist.effects;

import game.engine.colonist.Colonist;

/** Over 50 hunger with no food to be found: mood drops. The starvation tiers build on it. */
public class HungerEffect extends Effect {

    private static final int MOOD_INTERVAL = 60; // ticks per -1 mood. TODO author: placeholder rate

    public HungerEffect() { this("Hunger"); }

    protected HungerEffect(String name) { super(name); }

    @Override
    public void tick(Colonist c, long tick) {
        if (tick % MOOD_INTERVAL == 0) c.modMood(-1);
    }
}
