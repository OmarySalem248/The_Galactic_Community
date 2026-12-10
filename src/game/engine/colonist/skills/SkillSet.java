package game.engine.colonist.skills;

import game.engine.engineering.Discipline;

import java.util.EnumMap;

/**
 * How good a Utopian is at each engineering discipline. Engineers at the hub pick the task they're
 * best suited to ({@code EngineeringHub.chooseTask}).
 */
// shortcut: everyone starts at DEFAULT and nothing raises skills yet; the career feature will
public class SkillSet {

    public static final int DEFAULT = 1;

    private final EnumMap<Discipline, Integer> levels = new EnumMap<>(Discipline.class);

    public SkillSet() {
        for (Discipline d : Discipline.values()) levels.put(d, DEFAULT);
    }

    public synchronized int get(Discipline discipline) {
        return levels.get(discipline);
    }

    public synchronized void set(Discipline discipline, int level) {
        levels.put(discipline, Math.max(0, level));
    }
}
