package game.engine.colonist.effects;

import game.engine.colonist.Colonist;

import java.util.ArrayList;
import java.util.List;

/** The effects currently on one Utopian. Synchronized: the UI may read it while the clock thread ticks it. */
public class EffectsManager {

    private final List<Effect> effects = new ArrayList<>();

    public synchronized void add(Effect effect) { effects.add(effect); }

    /** Removes every effect of this class (subclasses included). */
    public synchronized void remove(Class<? extends Effect> type) { effects.removeIf(type::isInstance); }

    /** Whether an effect of exactly this class is active. */
    public synchronized boolean has(Class<? extends Effect> type) {
        return effects.stream().anyMatch(e -> e.getClass() == type);
    }

    public synchronized List<Effect> getAll() { return new ArrayList<>(effects); }

    public synchronized void tick(Colonist c, long tick) {
        for (Effect e : new ArrayList<>(effects)) e.tick(c, tick);
    }
}
