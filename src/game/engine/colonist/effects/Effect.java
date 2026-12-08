package game.engine.colonist.effects;

import game.engine.colonist.Colonist;

/** Something affecting a Utopian over time (hunger, ...). Held and ticked by their {@link EffectsManager}. */
public abstract class Effect {

    private final String name;

    protected Effect(String name) { this.name = name; }

    public String getName() { return name; }

    /** Called every tick while the effect is active. */
    public void tick(Colonist c, long tick) {}

    @Override
    public String toString() { return name; }
}
