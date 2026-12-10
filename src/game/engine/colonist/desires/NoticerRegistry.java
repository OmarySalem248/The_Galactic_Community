package game.engine.colonist.desires;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Every {@link Noticer}, by trigger. Add a noticer here to give every Utopian a new kind of want. */
public final class NoticerRegistry {

    private static final List<Noticer> ALL = List.of(
            new HomeFurnishingNoticer());

    private static final Map<NoticeTrigger, List<Noticer>> BY_TRIGGER = new EnumMap<>(NoticeTrigger.class);

    static {
        for (NoticeTrigger t : NoticeTrigger.values()) BY_TRIGGER.put(t, new ArrayList<>());
        for (Noticer n : ALL) for (NoticeTrigger t : n.triggers()) BY_TRIGGER.get(t).add(n);
        BY_TRIGGER.replaceAll((t, list) -> Collections.unmodifiableList(list));
    }

    private NoticerRegistry() {}

    /** The noticers that react to {@code trigger}. */
    public static List<Noticer> forTrigger(NoticeTrigger trigger) { return BY_TRIGGER.get(trigger); }
}
